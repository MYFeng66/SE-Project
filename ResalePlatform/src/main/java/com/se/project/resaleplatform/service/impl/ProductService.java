package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.form.ProductForm;
import com.se.project.resaleplatform.dto.query.ProductQuery;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.*;
import com.se.project.resaleplatform.mapper.*;
import com.se.project.resaleplatform.service.IProductService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductService extends ServiceImpl<ProductMapper, Product> implements IProductService {

    private final ProductImageMapper imageMapper;
    private final ProductStatusChangeMapper changeMapper;
    private final AuditRecordMapper auditMapper;
    private final ReservationMapper reservationMapper;
    private final OrderInfoMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final UserMapper userMapper;
    private final FavoriteMapper favoriteMapper;

    private final StringRedisTemplate stringRedisTemplate;

    public ProductService(ProductImageMapper imageMapper, ProductStatusChangeMapper changeMapper,
                          AuditRecordMapper auditMapper, ReservationMapper reservationMapper,
                          OrderInfoMapper orderMapper, OrderItemMapper orderItemMapper,
                          UserMapper userMapper, FavoriteMapper favoriteMapper, StringRedisTemplate stringRedisTemplate) {
        this.imageMapper = imageMapper;
        this.changeMapper = changeMapper;
        this.auditMapper = auditMapper;
        this.reservationMapper = reservationMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.userMapper = userMapper;
        this.favoriteMapper = favoriteMapper;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    // ==================== 查询 ====================

    @Override
    public Result list(ProductQuery query) {
        String keyword = query.getKeyword();
        String category = query.getCategory();
        BigDecimal minPrice = query.getMinPrice();
        BigDecimal maxPrice = query.getMaxPrice();
        String sort = query.getSort();
        int p = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int s = query.getSize() == null || query.getSize() < 1 ? 20 : Math.min(query.getSize(), 50);

        LambdaQueryWrapper<Product> qw = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, "PUBLISHED")
                .eq(Product::getDeleted, false)
                .like(StringUtils.hasText(keyword), Product::getTitle, keyword)
                .eq(StringUtils.hasText(category), Product::getCategory, category)
                .ge(minPrice != null, Product::getPrice, minPrice)
                .le(maxPrice != null, Product::getPrice, maxPrice);

        if ("HOT".equals(sort)) {
            qw.orderByDesc(Product::getViewCount);
        } else if ("PRICE_ASC".equals(sort)) {
            qw.orderByAsc(Product::getPrice);
        } else if ("PRICE_DESC".equals(sort)) {
            qw.orderByDesc(Product::getPrice);
        } else {
            qw.orderByDesc(Product::getCreateTime);
        }

        Page<Product> result = page(new Page<>(p, s), qw);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Product it : result.getRecords()) {
            list.add(card(it));
        }
        return Result.success(list, result.getTotal());
    }

    @Override
    public Result detail(Long id) {
        Product product = getById(id);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            return Result.fail("商品不存在或已下架");
        }
        product.setViewCount(product.getViewCount() == null ? 1 : product.getViewCount() + 1);
        updateById(product);

        User seller = userMapper.selectById(product.getSellerId());
        if (seller == null) {
            return Result.fail("卖家不存在");
        }
        product.setSellerNickname(seller.getNickname());
        product.setSellerAvatarUrl(seller.getAvatarUrl());

        product.setCover(firstImage(id));
        product.setImages(imageUrls(id));
        product.setCanBeReserved("PUBLISHED".equals(product.getStatus()));

        return Result.success(product);
    }

    @Override
    public Result myProducts(String status) {
        Long userId = UserHolder.requireUserId();
        List<Product> products = lambdaQuery()
                .eq(Product::getSellerId, userId)
                .eq(StringUtils.hasText(status), Product::getStatus, status)
                .eq(Product::getDeleted, false)
                .orderByDesc(Product::getUpdateTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Product it : products) {
            Map<String, Object> m = card(it);
            m.put("status", it.getStatus());
            m.put("rejectReason", it.getRejectReason());
            list.add(m);
        }
        return Result.success(list);
    }

    @Override
    public Result myFavoriteProducts() {
        Long userId = UserHolder.requireUserId();
        List<Favorite> favorites = favoriteMapper
                .selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .orderByDesc(Favorite::getUpdateTime));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Favorite f : favorites) {
            Product p = getById(f.getProductId());
            if (p == null || Boolean.TRUE.equals(p.getDeleted())) {
                continue;
            }
            list.add(card(p));
        }
        return Result.success(list);
    }

    @Override
    public Result updateFavorite(Long productId) {
        //todo: redis
        Long userId = UserHolder.requireUserId();
        //1. 先查询数据库有没有点过赞
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getProductId, productId));
        Favorite favorite = new Favorite();
        favorite.setProductId(productId);
        favorite.setUserId(userId);

        if (favorites.isEmpty()){
            favoriteMapper.insert(favorite);
        } else {
            favoriteMapper.delete(new LambdaQueryWrapper<Favorite>()
                    .eq(Favorite::getUserId, userId)
                    .eq(Favorite::getProductId, productId));
        }
        return Result.success();
    }

    // ==================== 卖家：增删改 ====================

    @Override
    public Result create(ProductForm form) {
        Result check = validate(form);
        if (check != null) {
            return check;
        }
        Long userId = UserHolder.requireUserId();

        Product product = new Product();
        product.setSellerId(userId);
        product.setTitle(form.getTitle());
        product.setDescription(form.getDescription());
        product.setPrice(form.getPrice());
        product.setCategory(form.getCategory());
        product.setStatus("DRAFT");
        product.setViewCount(0);
        product.setDeleted(false);
        save(product);

        saveImages(product.getId(), form.getImages());
        change(product.getId(), null, "DRAFT", "创建商品");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productId", product.getId());
        data.put("status", product.getStatus());
        return Result.success(data);
    }

    @Override
    public Result update(Long id, ProductForm form) {
        Result check = validate(form);
        if (check != null) {
            return check;
        }
        Product product = getById(id);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            return Result.fail("商品不存在");
        }
        Long userId = UserHolder.requireUserId();
        if (!"ADMIN".equals(UserHolder.getRole()) && !product.getSellerId().equals(userId)) {
            return Result.fail("只能操作自己发布的内容");
        }

        String before = product.getStatus();
        product.setTitle(form.getTitle());
        product.setDescription(form.getDescription());
        product.setPrice(form.getPrice());
        product.setCategory(form.getCategory());
        // 已发布商品改内容后回到待审核（REQ-009）
        if ("PUBLISHED".equals(before)) {
            product.setStatus("PENDING");
            product.setSubmitTime(LocalDateTime.now());
            change(id, before, "PENDING", "修改后重新审核");
        }
        updateById(product);

        imageMapper.delete(new LambdaQueryWrapper<ProductImage>().eq(ProductImage::getProductId, id));
        saveImages(id, form.getImages());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", product.getStatus());
        return Result.success(data);
    }

    @Override
    public Result delete(Long id) {
        Product product = getById(id);
        if (product == null) {
            return Result.fail("商品不存在");
        }
        Long userId = UserHolder.requireUserId();
        boolean admin = "ADMIN".equals(UserHolder.getRole());
        if (!admin && !product.getSellerId().equals(userId)) {
            return Result.fail("只能操作自己发布的内容");
        }
        product.setDeleted(true);
        product.setStatus("DELETED");
        updateById(product);
        change(id, null, "DELETED", admin ? "管理员删除" : "卖家删除");
        return Result.success();
    }

    // ==================== 卖家：状态流转 ====================

    @Override
    public Result submit(Long id) {
        Product product = getById(id);
        if (product == null) {
            return Result.fail("商品不存在");
        }
        if (!product.getSellerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能操作自己发布的内容");
        }
        if (!"DRAFT".equals(product.getStatus())) {
            return Result.fail("只有草稿可以提交审核");
        }
        product.setStatus("PENDING");
        product.setSubmitTime(LocalDateTime.now());
        product.setRejectReason(null);
        updateById(product);
        change(id, "DRAFT", "PENDING", "提交审核");
        return Result.success(status(id));
    }

    @Override
    public Result soldOut(Long id) {
        Product product = getById(id);
        if (product == null) {
            return Result.fail("商品不存在");
        }
        if (!product.getSellerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能操作自己发布的内容");
        }
        if (!"PUBLISHED".equals(product.getStatus())) {
            return Result.fail("只有已发布的商品可以标记售罄");
        }
        product.setStatus("SOLD_OUT");
        updateById(product);
        change(id, "PUBLISHED", "SOLD_OUT", "卖家标记售罄");
        closeReservations(id, "卖家标记售罄");
        return Result.success(status(id));
    }

    @Override
    public Result offline(Long id) {
        Product product = getById(id);
        if (product == null) {
            return Result.fail("商品不存在");
        }
        String role = UserHolder.requireRole();
        if (!"ADMIN".equals(role) && !product.getSellerId().equals(UserHolder.getUserId())) {
            return Result.fail("只能操作自己发布的内容");
        }
        String before = product.getStatus();
        product.setStatus("OFFLINE");
        updateById(product);
        change(id, before, "OFFLINE", "下架");

        int closedReservations = closeReservations(id, "商品已下架");
        int cancelledOrders = cancelUnpaidOrders(id);
        Map<String, Object> data = status(id);
        data.put("cancelledReservations", closedReservations);
        data.put("cancelledOrders", cancelledOrders);
        return Result.success(data);
    }

    @Override
    public Result reOnline(Long id) {
        Product product = getById(id);
        if (product == null) {
            return Result.fail("商品不存在");
        }
        if (!product.getSellerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能操作自己发布的内容");
        }
        if (!"OFFLINE".equals(product.getStatus()) && !"SOLD_OUT".equals(product.getStatus())) {
            return Result.fail("只有已下架或已售罄的商品可以重新上架");
        }
        String before = product.getStatus();
        product.setStatus("PENDING");
        product.setSubmitTime(LocalDateTime.now());
        updateById(product);
        change(id, before, "PENDING", "重新上架待审核");
        return Result.success(status(id));
    }

    // ==================== 管理员：审核 ====================

    @Override
    public Result adminList(String status) {
        List<Product> products = lambdaQuery()
                .eq(StringUtils.hasText(status), Product::getStatus, status)
                .eq(Product::getDeleted, false)
                .orderByAsc(Product::getSubmitTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Product it : products) {
            Map<String, Object> m = card(it);
            m.put("status", it.getStatus());
            m.put("submitTime", it.getSubmitTime());
            m.put("images", imageUrls(it.getId()));
            list.add(m);
        }
        return Result.success(list);
    }

    @Override
    public Result approve(Long id) {
        Product product = getById(id);
        if (product == null) {
            return Result.fail("商品不存在");
        }
        if (!"PENDING".equals(product.getStatus())) {
            return Result.fail("只有待审核的商品可以审核通过");
        }
        product.setStatus("PUBLISHED");
        product.setPublishTime(LocalDateTime.now());
        product.setRejectReason(null);
        updateById(product);
        change(id, "PENDING", "PUBLISHED", "审核通过");
        record(id, "APPROVED", null);
        return Result.success(status(id));
    }

    @Override
    public Result reject(Long id, String reason) {
        if (!StringUtils.hasText(reason)) {
            return Result.fail("驳回必须填写原因");
        }
        Product product = getById(id);
        if (product == null) {
            return Result.fail("商品不存在");
        }
        if (!"PENDING".equals(product.getStatus())) {
            return Result.fail("只有待审核的商品可以驳回");
        }
        product.setStatus("DRAFT");
        product.setRejectReason(reason);
        updateById(product);
        change(id, "PENDING", "DRAFT", "驳回：" + reason);
        record(id, "REJECTED", reason);
        return Result.success(status(id));
    }

    @Override
    public Result sellerProducts(Long sellerId) {
        List<Product> products = lambdaQuery()
                .eq(Product::getSellerId, sellerId)
                .eq(Product::getDeleted, false)
                .eq(Product::getStatus, "PUBLISHED")
                .orderByDesc(Product::getCreateTime)
                .list();
        products.forEach(product -> {
            product.setCover(firstImage(product.getId()));
            product.setImages(imageUrls(product.getId()));
        });
        return Result.success(products);
    }


    // ==================== 私有方法 ====================

    /**
     * 校验商品表单：标题、价格、分类必填，图片最多 9 张。
     *
     * @param form 商品表单
     * @return 校验失败返回 fail 响应，通过返回 null
     */
    private Result validate(ProductForm form) {
        if (form == null || !StringUtils.hasText(form.getTitle())) {
            return Result.fail("商品标题不能为空");
        }
        if (form.getPrice() == null || form.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            return Result.fail("价格必须大于 0");
        }
        if (!StringUtils.hasText(form.getCategory())) {
            return Result.fail("请选择商品分类");
        }
        if (form.getImages() != null && form.getImages().size() > 9) {
            return Result.fail("商品图片最多 9 张");
        }
        return null;
    }

    /**
     * 构造商品卡片视图（列表页使用的精简字段，封面取第一张图）。
     *
     * @param p 商品实体
     * @return 商品卡片数据
     */
    private Map<String, Object> card(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("productId", p.getId());
        m.put("title", p.getTitle());
        m.put("price", p.getPrice());
        m.put("category", p.getCategory());
        m.put("cover", firstImage(p.getId()));
        m.put("viewCount", p.getViewCount());
        m.put("createTime", p.getCreateTime());
        return m;
    }

    /**
     * 查询商品的最新状态，封装为 {status} 结构。
     *
     * @param id 商品 id
     * @return 含 status 的数据（商品不存在时 status 为 null）
     */
    private Map<String, Object> status(Long id) {
        Product product = getById(id);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", product == null ? null : product.getStatus());
        return data;
    }

    /**
     * 查询商品的全部图片 URL，按排序号升序。
     *
     * @param productId 商品 id
     * @return 图片 URL 列表
     */
    private List<String> imageUrls(Long productId) {
        List<ProductImage> images = imageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                .eq(ProductImage::getProductId, productId)
                .orderByAsc(ProductImage::getSortNo));
        List<String> urls = new ArrayList<>();
        for (ProductImage img : images) {
            urls.add(img.getUrl());
        }
        return urls;
    }

    /**
     * 取商品第一张图片（封面）。
     *
     * @param productId 商品 id
     * @return 封面 URL；无图片时返回 null
     */
    private String firstImage(Long productId) {
        List<String> urls = imageUrls(productId);
        return urls.isEmpty() ? null : urls.get(0);
    }

    /**
     * 保存商品图片，按传入顺序写入排序号，空 URL 会被跳过。
     *
     * @param productId 商品 id
     * @param urls      图片 URL 列表，可为 null
     */
    private void saveImages(Long productId, List<String> urls) {
        if (urls == null) {
            return;
        }
        int sort = 0;
        for (String url : urls) {
            if (!StringUtils.hasText(url)) {
                continue;
            }
            ProductImage img = new ProductImage();
            img.setProductId(productId);
            img.setUrl(url);
            img.setSortNo(sort++);
            imageMapper.insert(img);
        }
    }

    /**
     * 记录一条商品状态变更日志。
     *
     * @param productId 商品 id
     * @param from      变更前状态，可为 null（如创建）
     * @param to        变更后状态
     * @param remark    变更备注
     */
    private void change(Long productId, String from, String to, String remark) {
        ProductStatusChange c = new ProductStatusChange();
        c.setProductId(productId);
        c.setFromStatus(from);
        c.setToStatus(to);
        c.setOperatorId(UserHolder.getUserId());
        c.setOperatorRole(UserHolder.getRole());
        c.setRemark(remark);
        changeMapper.insert(c);
    }

    /**
     * 记录一条管理员审核日志。
     *
     * @param productId 商品 id
     * @param result    审核结果（APPROVED / REJECTED）
     * @param reason    审核原因，可为 null
     */
    private void record(Long productId, String result, String reason) {
        AuditRecord r = new AuditRecord();
        r.setProductId(productId);
        r.setAdminId(UserHolder.requireUserId());
        r.setResult(result);
        r.setReason(reason);
        auditMapper.insert(r);
    }

    /**
     * 关闭商品在途（等待中/已确认）的预约。
     *
     * @param productId 商品 id
     * @param reason    关闭原因
     * @return 关闭的预约数量
     */
    private int closeReservations(Long productId, String reason) {
        List<Reservation> list = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getProductId, productId)
                .in(Reservation::getStatus, "WAITING", "CONFIRMED"));
        for (Reservation r : list) {
            r.setStatus("CLOSED");
            r.setCloseReason(reason);
            r.setActiveFlag(null);
            reservationMapper.updateById(r);
        }
        return list.size();
    }

    /**
     * 取消商品关联的待付款订单。
     *
     * @param productId 商品 id
     * @return 取消的订单数量
     */
    private int cancelUnpaidOrders(Long productId) {
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getProductId, productId));
        int count = 0;
        for (OrderItem item : items) {
            OrderInfo order = orderMapper.selectById(item.getOrderId());
            if (order == null || !"UNPAID".equals(order.getStatus())) {
                continue;
            }
            order.setStatus("CANCELLED");
            order.setCancelReason("商品已下架");
            order.setCancelTime(LocalDateTime.now());
            orderMapper.updateById(order);
            count++;
        }
        return count;
    }
}
