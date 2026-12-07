package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.Reservation;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.mapper.ReservationMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IOrderService;
import com.se.project.resaleplatform.service.IReservationService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReservationService extends ServiceImpl<ReservationMapper, Reservation>
        implements IReservationService {

    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final IOrderService orderService;

    public ReservationService(ProductMapper productMapper, UserMapper userMapper,
                              IOrderService orderService) {
        this.productMapper = productMapper;
        this.userMapper = userMapper;
        this.orderService = orderService;
    }

    @Override
    public Result create(Long productId) {
        Long buyerId = UserHolder.requireUserId();
        Product product = productMapper.selectById(productId);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            return Result.fail("商品不存在或已下架");
        }
        if (!"PUBLISHED".equals(product.getStatus())) {
            return Result.fail("该商品当前不可预约");
        }
        if (product.getSellerId().equals(buyerId)) {
            return Result.fail("不能预约自己发布的商品");
        }
        long active = lambdaQuery()
                .eq(Reservation::getProductId, productId)
                .eq(Reservation::getBuyerId, buyerId)
                .isNotNull(Reservation::getActiveFlag)
                .count();
        if (active > 0) {
            return Result.fail("该商品你已预约，请勿重复提交");
        }

        Reservation r = new Reservation();
        r.setProductId(productId);
        r.setBuyerId(buyerId);
        r.setStatus("WAITING");
        r.setActiveFlag((byte) 1);
        save(r);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reservationId", r.getId());
        data.put("status", r.getStatus());
        return Result.success(data);
    }

    @Override
    public Result cancel(Long id) {
        Reservation r = getById(id);
        if (r == null) {
            return Result.fail("预约不存在");
        }
        Long userId = UserHolder.requireUserId();
        if (!r.getBuyerId().equals(userId)) {
            return Result.fail("只能取消自己的预约");
        }
        if (!"WAITING".equals(r.getStatus())) {
            return Result.fail("预约当前状态不允许取消");
        }
        r.setStatus("CANCELLED");
        r.setActiveFlag(null);
        r.setCancelBy(userId);
        r.setCancelTime(LocalDateTime.now());
        updateById(r);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", r.getStatus());
        return Result.success(data);
    }

    @Override
    public Result mine(String status) {
        Long userId = UserHolder.requireUserId();
        List<Reservation> list = lambdaQuery()
                .eq(Reservation::getBuyerId, userId)
                .eq(StringUtils.hasText(status), Reservation::getStatus, status)
                .orderByDesc(Reservation::getCreateTime)
                .list();
        return Result.success(views(list, false));
    }

    @Override
    public Result received(String status) {
        Long userId = UserHolder.requireUserId();
        List<Product> mine = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, userId));
        if (mine.isEmpty()) {
            return Result.success(new ArrayList<>());
        }
        List<Long> productIds = new ArrayList<>();
        for (Product p : mine) {
            productIds.add(p.getId());
        }
        List<Reservation> list = lambdaQuery()
                .in(Reservation::getProductId, productIds)
                .eq(StringUtils.hasText(status), Reservation::getStatus, status)
                .orderByDesc(Reservation::getCreateTime)
                .list();
        return Result.success(views(list, true));
    }

    @Override
    public Result confirm(Long id) {
        Reservation r = getById(id);
        if (r == null) {
            return Result.fail("预约不存在");
        }
        Product product = productMapper.selectById(r.getProductId());
        if (product == null || !product.getSellerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能确认自己商品的预约");
        }
        if (!"WAITING".equals(r.getStatus())) {
            return Result.fail("预约当前状态不允许确认");
        }

        Result orderResult = orderService.createUnpaidOrder(r);
        if (orderResult.getData() == null || Boolean.FALSE.equals(orderResult.getSuccess())) {
            return orderResult;
        }

        r.setStatus("CONFIRMED");
        updateById(r);

        @SuppressWarnings("unchecked")
        Map<String, Object> orderData = (Map<String, Object>) orderResult.getData();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reservationStatus", r.getStatus());
        data.put("orderNo", orderData.get("orderNo"));
        return Result.success(data);
    }

    @Override
    public Result reject(Long id, String reason) {
        Reservation r = getById(id);
        if (r == null) {
            return Result.fail("预约不存在");
        }
        Product product = productMapper.selectById(r.getProductId());
        if (product == null || !product.getSellerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能拒绝自己商品的预约");
        }
        if (!"WAITING".equals(r.getStatus())) {
            return Result.fail("预约当前状态不允许拒绝");
        }
        r.setStatus("CLOSED");
        r.setActiveFlag(null);
        r.setCloseReason(StringUtils.hasText(reason) ? reason : "卖家拒绝");
        updateById(r);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", r.getStatus());
        return Result.success(data);
    }

    /**
     * 把预约实体转换成前端展示结构。
     *
     * @param list      预约列表
     * @param withBuyer 是否附带买家信息（卖家视角需要）
     * @return 预约展示数据列表
     */
    private List<Map<String, Object>> views(List<Reservation> list, boolean withBuyer) {
        List<Map<String, Object>> views = new ArrayList<>();
        for (Reservation r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reservationId", r.getId());
            m.put("productId", r.getProductId());
            m.put("status", r.getStatus());
            m.put("createTime", r.getCreateTime());
            m.put("closeReason", r.getCloseReason());
            m.put("orderId", r.getOrderId());
            Product p = productMapper.selectById(r.getProductId());
            if (p != null) {
                m.put("title", p.getTitle());
                m.put("price", p.getPrice());
            }
            if (withBuyer) {
                User buyer = userMapper.selectById(r.getBuyerId());
                m.put("buyerId", r.getBuyerId());
                m.put("buyerNickname", buyer == null ? null : buyer.getNickname());
            }
            views.add(m);
        }
        return views;
    }
}
