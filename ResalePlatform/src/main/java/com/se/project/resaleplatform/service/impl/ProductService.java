package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.form.ProductForm;
import com.se.project.resaleplatform.dto.query.ProductQuery;
import com.se.project.resaleplatform.entity.AuditRecord;
import com.se.project.resaleplatform.entity.Favorite;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.ProductImage;
import com.se.project.resaleplatform.entity.ProductStatusChange;
import com.se.project.resaleplatform.entity.Reservation;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.AuditRecordMapper;
import com.se.project.resaleplatform.mapper.FavoriteMapper;
import com.se.project.resaleplatform.mapper.OrderInfoMapper;
import com.se.project.resaleplatform.mapper.ProductImageMapper;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.mapper.ProductStatusChangeMapper;
import com.se.project.resaleplatform.mapper.ReservationMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IProductService;
import com.se.project.resaleplatform.utils.OrderStatus;
import com.se.project.resaleplatform.utils.PageConstants;
import com.se.project.resaleplatform.utils.ProductStatus;
import com.se.project.resaleplatform.utils.ReservationStatus;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品实现。
 */
@Service
public class ProductService extends ServiceImpl<ProductMapper, Product> implements IProductService {

    private final ProductImageMapper imageMapper;
    private final ProductStatusChangeMapper changeMapper;
    private final AuditRecordMapper auditMapper;
    private final ReservationMapper reservationMapper;
    private final OrderInfoMapper orderMapper;
    private final UserMapper userMapper;
    private final FavoriteMapper favoriteMapper;

    public ProductService(ProductImageMapper imageMapper,
                          ProductStatusChangeMapper changeMapper,
                          AuditRecordMapper auditMapper,
                          ReservationMapper reservationMapper,
                          OrderInfoMapper orderMapper,
                          UserMapper userMapper,
                          FavoriteMapper favoriteMapper) {
        this.imageMapper = imageMapper;
        this.changeMapper = changeMapper;
        this.auditMapper = auditMapper;
        this.reservationMapper = reservationMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.favoriteMapper = favoriteMapper;
    }

    // ==================== 查询 ====================

    @Override
    public IPage<Map<String, Object>> pageProducts(ProductQuery query) {
        String keyword = query.getKeyword();
        String category = query.getCategory();
        BigDecimal minPrice = query.getMinPrice();
        BigDecimal maxPrice = query.getMaxPrice();
        String sort = query.getSort();
        int page = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1
                ? PageConstants.DEFAULT_PAGE_SIZE
                : Math.min(query.getSize(), PageConstants.MAX_PAGE_SIZE);

        LambdaQueryWrapper<Product> qw = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, ProductStatus.PUBLISHED)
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

        return page(new Page<>(page, size), qw).convert(this::buildProductCard);
    }

    @Override
    public Map<String, Object> getProductDetail(Long id) {
        Product product = getById(id);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            throw new BusinessException("商品不存在或已下架");
        }
        product.setViewCount(product.getViewCount() == null ? 1 : product.getViewCount() + 1);
        updateById(product);

        User seller = userMapper.selectById(product.getSellerId());
        if (seller == null) {
            throw new BusinessException("卖家不存在");
        }
        product.setSellerNickname(seller.getNickname());
        product.setSellerAvatarUrl(seller.getAvatarUrl());
        product.setCover(firstImage(id));
        product.setImages(imageUrls(id));
        product.setCanBeReserved(ProductStatus.PUBLISHED.equals(product.getStatus()));

        return buildProductView(product);
    }

    @Override
    public List<Map<String, Object>> listMyProducts(String status) {
        Long userId = UserHolder.requireUserId();
        List<Product> products = lambdaQuery()
                .eq(Product::getSellerId, userId)
                .eq(StringUtils.hasText(status), Product::getStatus, status)
                .eq(Product::getDeleted, false)
                .orderByDesc(Product::getUpdateTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Product product : products) {
            Map<String, Object> m = buildProductCard(product);
            m.put("status", product.getStatus());
            m.put("rejectReason", product.getRejectReason());
            list.add(m);
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> listFavoriteProducts() {
        Long userId = UserHolder.requireUserId();
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .orderByDesc(Favorite::getUpdateTime));

        List<Long> productIds = new ArrayList<>();
        for (Favorite favorite : favorites) {
            productIds.add(favorite.getProductId());
        }
        Map<Long, Product> productById = new LinkedHashMap<>();
        if (!productIds.isEmpty()) {
            for (Product product : listByIds(productIds)) {
                productById.put(product.getId(), product);
            }
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (Favorite favorite : favorites) {
            Product product = productById.get(favorite.getProductId());
            if (product == null) {
                continue;
            }
            list.add(buildProductCard(product));
        }
        return list;
    }

    @Override
    public void toggleFavorite(Long productId) {
        Long userId = UserHolder.requireUserId();
        Product product = getById(productId);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            throw new BusinessException("商品不存在或已下架");
        }
        Favorite favorite = byUserAndProduct(userId, productId);
        if (favorite == null) {
            Favorite newFavorite = new Favorite();
            newFavorite.setProductId(productId);
            newFavorite.setUserId(userId);
            favoriteMapper.insert(newFavorite);
        } else {
            favoriteMapper.delete(new LambdaQueryWrapper<Favorite>()
                    .eq(Favorite::getUserId, userId)
                    .eq(Favorite::getProductId, productId));
        }
    }

    // ==================== 卖家：增删改 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createProduct(ProductForm form) {
        validateForm(form);
        Product product = buildDraftProduct(form, UserHolder.requireUserId());
        save(product);
        saveImages(product.getId(), form.getImages());
        recordChange(product.getId(), null, ProductStatus.DRAFT, "创建商品");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productId", product.getId());
        data.put("status", product.getStatus());
        return data;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateProduct(Long id, ProductForm form) {
        validateForm(form);
        Product product = requireProduct(id);
        Long userId = UserHolder.requireUserId();
        if (!Role.ADMIN.equals(UserHolder.getRole()) && !product.getSellerId().equals(userId)) {
            throw new BusinessException("只能操作自己发布的内容");
        }

        String before = product.getStatus();
        product.setTitle(form.getTitle());
        product.setDescription(form.getDescription());
        product.setPrice(form.getPrice());
        product.setCategory(form.getCategory());
        // 已发布商品改内容后回到待审核（REQ-009）
        if (ProductStatus.PUBLISHED.equals(before)) {
            product.setStatus(ProductStatus.PENDING);
            product.setSubmitTime(LocalDateTime.now());
            recordChange(id, before, ProductStatus.PENDING, "修改后重新审核");
        }
        updateById(product);

        imageMapper.delete(new LambdaQueryWrapper<ProductImage>().eq(ProductImage::getProductId, id));
        saveImages(id, form.getImages());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", product.getStatus());
        return data;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeProduct(Long id) {
        Product product = requireProduct(id);
        boolean admin = Role.ADMIN.equals(UserHolder.getRole());
        if (!admin && !product.getSellerId().equals(UserHolder.getUserId())) {
            throw new BusinessException("只能操作自己发布的内容");
        }
        product.setDeleted(true);
        product.setStatus(ProductStatus.DELETED);
        updateById(product);
        recordChange(id, null, ProductStatus.DELETED, admin ? "管理员删除" : "卖家删除");
        closeReservations(id, "商品已删除");
        cancelUnpaidOrders(id, "商品已删除");
    }

    // ==================== 卖家：状态流转 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submit(Long id) {
        Product product = requireProduct(id);
        if (!product.getSellerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能操作自己发布的内容");
        }
        if (!ProductStatus.DRAFT.equals(product.getStatus())) {
            throw new BusinessException("只有草稿可以提交审核");
        }
        product.setStatus(ProductStatus.PENDING);
        product.setSubmitTime(LocalDateTime.now());
        product.setRejectReason(null);
        updateById(product);
        recordChange(id, ProductStatus.DRAFT, ProductStatus.PENDING, "提交审核");
        return statusOf(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> soldOut(Long id) {
        Product product = requireProduct(id);
        if (!product.getSellerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能操作自己发布的内容");
        }
        if (!ProductStatus.PUBLISHED.equals(product.getStatus())) {
            throw new BusinessException("只有已发布的商品可以标记售罄");
        }
        product.setStatus(ProductStatus.SOLD_OUT);
        updateById(product);
        recordChange(id, ProductStatus.PUBLISHED, ProductStatus.SOLD_OUT, "卖家标记售罄");
        closeReservations(id, "卖家标记售罄");
        return statusOf(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> offline(Long id) {
        Product product = requireProduct(id);
        String role = UserHolder.requireRole();
        if (!Role.ADMIN.equals(role) && !product.getSellerId().equals(UserHolder.getUserId())) {
            throw new BusinessException("只能操作自己发布的内容");
        }
        String before = product.getStatus();
        if (!ProductStatus.PUBLISHED.equals(before) && !ProductStatus.SOLD_OUT.equals(before)) {
            throw new BusinessException("只有已发布或已售罄的商品可以下架");
        }
        product.setStatus(ProductStatus.OFFLINE);
        updateById(product);
        recordChange(id, before, ProductStatus.OFFLINE, "下架");

        int cancelledReservations = closeReservations(id, "商品已下架");
        int cancelledOrders = cancelUnpaidOrders(id, "商品已下架");
        Map<String, Object> data = statusOf(id);
        data.put("cancelledReservations", cancelledReservations);
        data.put("cancelledOrders", cancelledOrders);
        return data;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> reOnline(Long id) {
        Product product = requireProduct(id);
        if (!product.getSellerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能操作自己发布的内容");
        }
        if (!ProductStatus.OFFLINE.equals(product.getStatus())
                && !ProductStatus.SOLD_OUT.equals(product.getStatus())) {
            throw new BusinessException("只有已下架或已售罄的商品可以重新上架");
        }
        String before = product.getStatus();
        product.setStatus(ProductStatus.PENDING);
        product.setSubmitTime(LocalDateTime.now());
        updateById(product);
        recordChange(id, before, ProductStatus.PENDING, "重新上架待审核");
        return statusOf(id);
    }

    // ==================== 管理员：审核 ====================

    @Override
    public List<Map<String, Object>> listProductsForAudit(String status) {
        List<Product> products = lambdaQuery()
                .eq(StringUtils.hasText(status), Product::getStatus, status)
                .eq(Product::getDeleted, false)
                .orderByAsc(Product::getSubmitTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Product product : products) {
            Map<String, Object> m = buildProductCard(product);
            m.put("status", product.getStatus());
            m.put("submitTime", product.getSubmitTime());
            m.put("images", imageUrls(product.getId()));
            list.add(m);
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> approve(Long id) {
        Product product = requireProduct(id);
        if (!ProductStatus.PENDING.equals(product.getStatus())) {
            throw new BusinessException("只有待审核的商品可以审核通过");
        }
        product.setStatus(ProductStatus.PUBLISHED);
        product.setPublishTime(LocalDateTime.now());
        product.setRejectReason(null);
        updateById(product);
        recordChange(id, ProductStatus.PENDING, ProductStatus.PUBLISHED, "审核通过");
        recordAudit(id, "APPROVED", null);
        return statusOf(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> reject(Long id, String reason) {
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("驳回必须填写原因");
        }
        Product product = requireProduct(id);
        if (!ProductStatus.PENDING.equals(product.getStatus())) {
            throw new BusinessException("只有待审核的商品可以驳回");
        }
        product.setStatus(ProductStatus.DRAFT);
        product.setRejectReason(reason);
        updateById(product);
        recordChange(id, ProductStatus.PENDING, ProductStatus.DRAFT, "驳回：" + reason);
        recordAudit(id, "REJECTED", reason);
        return statusOf(id);
    }

    @Override
    public List<Map<String, Object>> listSellerProducts(Long sellerId) {
        List<Product> products = lambdaQuery()
                .eq(Product::getSellerId, sellerId)
                .eq(Product::getDeleted, false)
                .eq(Product::getStatus, ProductStatus.PUBLISHED)
                .orderByDesc(Product::getCreateTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Product product : products) {
            product.setCover(firstImage(product.getId()));
            product.setImages(imageUrls(product.getId()));
            list.add(buildProductView(product));
        }
        return list;
    }

    // ==================== 私有方法 ====================

    /** 校验商品表单：标题、价格、分类必填，图片最多 9 张。 */
    private void validateForm(ProductForm form) {
        if (form == null || !StringUtils.hasText(form.getTitle())) {
            throw new BusinessException("商品标题不能为空");
        }
        if (form.getPrice() == null || form.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("价格必须大于 0");
        }
        if (!StringUtils.hasText(form.getCategory())) {
            throw new BusinessException("请选择商品分类");
        }
        if (form.getImages() != null && form.getImages().size() > 9) {
            throw new BusinessException("商品图片最多 9 张");
        }
    }

    private Product requireProduct(Long id) {
        Product product = getById(id);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        return product;
    }

    private Favorite byUserAndProduct(Long userId, Long productId) {
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getProductId, productId));
        return favorites.isEmpty() ? null : favorites.get(0);
    }

    /** 构造商品卡片视图（列表页使用的精简字段，封面取第一张图）。 */
    private Map<String, Object> buildProductCard(Product product) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("productId", product.getId());
        m.put("title", product.getTitle());
        m.put("price", product.getPrice());
        m.put("category", product.getCategory());
        m.put("cover", firstImage(product.getId()));
        m.put("viewCount", product.getViewCount());
        m.put("createTime", product.getCreateTime());
        return m;
    }

    /** 构造商品完整视图（详情页、卖家主页使用）。 */
    private Map<String, Object> buildProductView(Product product) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", product.getId());
        m.put("sellerId", product.getSellerId());
        m.put("sellerNickname", product.getSellerNickname());
        m.put("sellerAvatarUrl", product.getSellerAvatarUrl());
        m.put("title", product.getTitle());
        m.put("cover", product.getCover());
        m.put("images", product.getImages());
        m.put("canBeReserved", product.getCanBeReserved());
        m.put("description", product.getDescription());
        m.put("price", product.getPrice());
        m.put("category", product.getCategory());
        m.put("status", product.getStatus());
        m.put("rejectReason", product.getRejectReason());
        m.put("viewCount", product.getViewCount());
        m.put("submitTime", product.getSubmitTime());
        m.put("publishTime", product.getPublishTime());
        m.put("deleted", product.getDeleted());
        m.put("createTime", product.getCreateTime());
        m.put("updateTime", product.getUpdateTime());
        return m;
    }

    /** 查询商品的最新状态，封装为 {status} 结构。 */
    private Map<String, Object> statusOf(Long id) {
        Product product = getById(id);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", product == null ? null : product.getStatus());
        return data;
    }

    private Product buildDraftProduct(ProductForm form, Long sellerId) {
        Product product = new Product();
        product.setSellerId(sellerId);
        product.setTitle(form.getTitle());
        product.setDescription(form.getDescription());
        product.setPrice(form.getPrice());
        product.setCategory(form.getCategory());
        product.setStatus(ProductStatus.DRAFT);
        product.setViewCount(0);
        product.setDeleted(false);
        return product;
    }

    /** 查询商品的全部图片 URL，按排序号升序。 */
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

    /** 取商品第一张图片（封面）。 */
    private String firstImage(Long productId) {
        List<String> urls = imageUrls(productId);
        return urls.isEmpty() ? null : urls.get(0);
    }

    /** 保存商品图片，按传入顺序写入排序号，空 URL 会被跳过。 */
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

    /** 记录一条商品状态变更日志。 */
    private void recordChange(Long productId, String fromStatus, String toStatus, String remark) {
        ProductStatusChange c = new ProductStatusChange();
        c.setProductId(productId);
        c.setFromStatus(fromStatus);
        c.setToStatus(toStatus);
        c.setOperatorId(UserHolder.getUserId());
        c.setOperatorRole(UserHolder.getRole());
        c.setRemark(remark);
        changeMapper.insert(c);
    }

    /** 记录一条管理员审核日志。 */
    private void recordAudit(Long productId, String result, String reason) {
        AuditRecord r = new AuditRecord();
        r.setProductId(productId);
        r.setAdminId(UserHolder.requireUserId());
        r.setResult(result);
        r.setReason(reason);
        auditMapper.insert(r);
    }

    /** 关闭商品在途（等待中/已确认）的预约，返回关闭数量。 */
    private int closeReservations(Long productId, String reason) {
        List<Reservation> list = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getProductId, productId)
                .in(Reservation::getStatus, ReservationStatus.WAITING, ReservationStatus.CONFIRMED));
        for (Reservation reservation : list) {
            reservation.setStatus(ReservationStatus.CLOSED);
            reservation.setCloseReason(reason);
            reservation.setActiveFlag(null);
            reservationMapper.updateById(reservation);
        }
        return list.size();
    }

    /** 取消商品关联的待付款订单，返回取消数量。 */
    private int cancelUnpaidOrders(Long productId, String reason) {
        List<OrderInfo> orders = orderMapper.selectList(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getProductId, productId)
                .eq(OrderInfo::getStatus, OrderStatus.UNPAID));
        for (OrderInfo order : orders) {
            order.setStatus(OrderStatus.CANCELLED);
            order.setCancelReason(reason);
            order.setCancelTime(LocalDateTime.now());
            orderMapper.updateById(order);
        }
        return orders.size();
    }
}
