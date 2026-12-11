package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.Reservation;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.mapper.ReservationMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IOrderService;
import com.se.project.resaleplatform.service.IReservationService;
import com.se.project.resaleplatform.utils.ProductStatus;
import com.se.project.resaleplatform.utils.ReservationStatus;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 预约实现。
 */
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
    public Map<String, Object> createReservation(Long productId) {
        Long buyerId = UserHolder.requireUserId();
        Product product = productMapper.selectById(productId);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            throw new BusinessException("商品不存在或已下架");
        }
        if (!ProductStatus.PUBLISHED.equals(product.getStatus())) {
            throw new BusinessException("该商品当前不可预约");
        }
        if (product.getSellerId().equals(buyerId)) {
            throw new BusinessException("不能预约自己发布的商品");
        }
        long active = lambdaQuery()
                .eq(Reservation::getProductId, productId)
                .eq(Reservation::getBuyerId, buyerId)
                .isNotNull(Reservation::getActiveFlag)
                .count();
        if (active > 0) {
            throw new BusinessException("该商品你已预约，请勿重复提交");
        }

        Reservation reservation = new Reservation();
        reservation.setProductId(productId);
        reservation.setBuyerId(buyerId);
        reservation.setStatus(ReservationStatus.WAITING);
        reservation.setActiveFlag((byte) 1);
        save(reservation);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reservationId", reservation.getId());
        data.put("status", reservation.getStatus());
        return data;
    }

    @Override
    public Map<String, Object> cancel(Long id) {
        Reservation reservation = requireReservation(id);
        Long userId = UserHolder.requireUserId();
        if (!reservation.getBuyerId().equals(userId)) {
            throw new BusinessException("只能取消自己的预约");
        }
        if (!ReservationStatus.WAITING.equals(reservation.getStatus())) {
            throw new BusinessException("预约当前状态不允许取消");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setActiveFlag(null);
        reservation.setCancelBy(userId);
        reservation.setCancelTime(LocalDateTime.now());
        updateById(reservation);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", reservation.getStatus());
        return data;
    }

    @Override
    public List<Map<String, Object>> listMyReservations(String status) {
        Long userId = UserHolder.requireUserId();
        List<Reservation> list = lambdaQuery()
                .eq(Reservation::getBuyerId, userId)
                .eq(StringUtils.hasText(status), Reservation::getStatus, status)
                .orderByDesc(Reservation::getCreateTime)
                .list();
        return buildReservationViews(list, false);
    }

    @Override
    public List<Map<String, Object>> listReceivedReservations(String status) {
        Long userId = UserHolder.requireUserId();
        List<Product> mine = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, userId));
        if (mine.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> productIds = new ArrayList<>();
        for (Product product : mine) {
            productIds.add(product.getId());
        }
        List<Reservation> list = lambdaQuery()
                .in(Reservation::getProductId, productIds)
                .eq(StringUtils.hasText(status), Reservation::getStatus, status)
                .orderByDesc(Reservation::getCreateTime)
                .list();
        return buildReservationViews(list, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> confirm(Long id) {
        Reservation reservation = requireReservation(id);
        Product product = productMapper.selectById(reservation.getProductId());
        if (product == null || !product.getSellerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能确认自己商品的预约");
        }
        if (!ReservationStatus.WAITING.equals(reservation.getStatus())) {
            throw new BusinessException("预约当前状态不允许确认");
        }

        Map<String, Object> order = orderService.createUnpaidOrder(reservation);

        reservation.setStatus(ReservationStatus.CONFIRMED);
        updateById(reservation);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reservationStatus", reservation.getStatus());
        data.put("orderNo", order.get("orderNo"));
        return data;
    }

    @Override
    public Map<String, Object> reject(Long id, String reason) {
        Reservation reservation = requireReservation(id);
        Product product = productMapper.selectById(reservation.getProductId());
        if (product == null || !product.getSellerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能拒绝自己商品的预约");
        }
        if (!ReservationStatus.WAITING.equals(reservation.getStatus())) {
            throw new BusinessException("预约当前状态不允许拒绝");
        }
        reservation.setStatus(ReservationStatus.CLOSED);
        reservation.setActiveFlag(null);
        reservation.setCloseReason(StringUtils.hasText(reason) ? reason : "卖家拒绝");
        updateById(reservation);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", reservation.getStatus());
        return data;
    }

    // ==================== 私有方法 ====================

    private Reservation requireReservation(Long id) {
        Reservation reservation = getById(id);
        if (reservation == null) {
            throw new BusinessException("预约不存在");
        }
        return reservation;
    }

    /** 把预约实体转换成前端展示结构，买家/商品信息批量查询。 */
    private List<Map<String, Object>> buildReservationViews(List<Reservation> list, boolean withBuyer) {
        Set<Long> productIds = new LinkedHashSet<>();
        Set<Long> buyerIds = new LinkedHashSet<>();
        for (Reservation reservation : list) {
            productIds.add(reservation.getProductId());
            if (withBuyer) {
                buyerIds.add(reservation.getBuyerId());
            }
        }

        Map<Long, Product> productById = new LinkedHashMap<>();
        if (!productIds.isEmpty()) {
            for (Product product : productMapper.selectByIds(productIds)) {
                productById.put(product.getId(), product);
            }
        }
        Map<Long, User> buyerById = new LinkedHashMap<>();
        if (!buyerIds.isEmpty()) {
            for (User buyer : userMapper.selectByIds(buyerIds)) {
                buyerById.put(buyer.getId(), buyer);
            }
        }

        List<Map<String, Object>> views = new ArrayList<>();
        for (Reservation reservation : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reservationId", reservation.getId());
            m.put("productId", reservation.getProductId());
            m.put("status", reservation.getStatus());
            m.put("createTime", reservation.getCreateTime());
            m.put("closeReason", reservation.getCloseReason());
            m.put("orderId", reservation.getOrderId());
            Product product = productById.get(reservation.getProductId());
            if (product != null) {
                m.put("title", product.getTitle());
                m.put("price", product.getPrice());
            }
            if (withBuyer) {
                User buyer = buyerById.get(reservation.getBuyerId());
                m.put("buyerId", reservation.getBuyerId());
                m.put("buyerNickname", buyer == null ? null : buyer.getNickname());
            }
            views.add(m);
        }
        return views;
    }
}
