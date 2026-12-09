package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.form.OrderForm;
import com.se.project.resaleplatform.dto.query.OrderQuery;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.CartItem;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.OrderItem;
import com.se.project.resaleplatform.entity.Payment;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.ProductImage;
import com.se.project.resaleplatform.entity.RefundRequest;
import com.se.project.resaleplatform.entity.Reservation;
import com.se.project.resaleplatform.entity.Ticket;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.mapper.CartItemMapper;
import com.se.project.resaleplatform.mapper.OrderInfoMapper;
import com.se.project.resaleplatform.mapper.OrderItemMapper;
import com.se.project.resaleplatform.mapper.PaymentMapper;
import com.se.project.resaleplatform.mapper.ProductImageMapper;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.mapper.RefundRequestMapper;
import com.se.project.resaleplatform.mapper.ReservationMapper;
import com.se.project.resaleplatform.mapper.TicketMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IOrderService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService extends ServiceImpl<OrderInfoMapper, OrderInfo> implements IOrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final ProductImageMapper imageMapper;
    private final PaymentMapper paymentMapper;
    private final ReservationMapper reservationMapper;
    private final RefundRequestMapper refundMapper;
    private final TicketMapper ticketMapper;
    private final CartItemMapper cartItemMapper;
    private final UserMapper userMapper;

    public OrderService(OrderItemMapper orderItemMapper, ProductMapper productMapper,
                        ProductImageMapper imageMapper, PaymentMapper paymentMapper,
                        ReservationMapper reservationMapper, RefundRequestMapper refundMapper,
                        TicketMapper ticketMapper, CartItemMapper cartItemMapper,
                        UserMapper userMapper) {
        this.orderItemMapper = orderItemMapper;
        this.productMapper = productMapper;
        this.imageMapper = imageMapper;
        this.paymentMapper = paymentMapper;
        this.reservationMapper = reservationMapper;
        this.refundMapper = refundMapper;
        this.ticketMapper = ticketMapper;
        this.cartItemMapper = cartItemMapper;
        this.userMapper = userMapper;
    }

    // ==================== 创建订单 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result createUnpaidOrder(Reservation reservation) {
        Product product = productMapper.selectById(reservation.getProductId());
        if (product == null) {
            return Result.fail("商品不存在");
        }
        if (!"PUBLISHED".equals(product.getStatus())) {
            return Result.fail("商品当前状态不允许生成订单");
        }
        User buyer = userMapper.selectById(reservation.getBuyerId());

        OrderInfo order = new OrderInfo();
        order.setOrderNo(nextOrderNo());
        order.setBuyerId(reservation.getBuyerId());
        order.setSellerId(product.getSellerId());
        order.setTotalAmount(product.getPrice());
        order.setStatus("UNPAID");
        order.setReceiverName(buyer == null ? "待补充" : buyer.getNickname());
        order.setReceiverPhone(buyer == null ? "待补充" : buyer.getPhone());
        order.setReceiverAddress("待买家补充");
        save(order);

        OrderItem item = new OrderItem();
        item.setOrderId(order.getId());
        item.setProductId(product.getId());
        item.setTitleSnapshot(product.getTitle());
        item.setCoverUrl(firstImage(product.getId()));
        item.setPrice(product.getPrice());
        item.setQuantity(1);
        orderItemMapper.insert(item);

        // 二手单件：下单即锁定商品
        product.setStatus("SOLD_OUT");
        productMapper.updateById(product);

        reservation.setOrderId(order.getId());
        reservationMapper.updateById(reservation);

        return Result.success(orderView(order));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result create(OrderForm form) {
        Long buyerId = UserHolder.requireUserId();
        if (form == null || form.getItems() == null || form.getItems().isEmpty()) {
            return Result.fail("请选择要购买的商品");
        }
        if (form.getReceiver() == null || !StringUtils.hasText(form.getReceiver().getName())
                || !StringUtils.hasText(form.getReceiver().getPhone())
                || !StringUtils.hasText(form.getReceiver().getAddress())) {
            return Result.fail("收货信息不完整");
        }

        List<Product> products = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        Long sellerId = null;
        for (OrderForm.Item it : form.getItems()) {
            Product p = productMapper.selectById(it.getProductId());
            if (p == null || Boolean.TRUE.equals(p.getDeleted())) {
                return Result.fail("商品不存在");
            }
            if (!"PUBLISHED".equals(p.getStatus())) {
                return Result.fail("商品【" + p.getTitle() + "】当前不可购买");
            }
            if (p.getSellerId().equals(buyerId)) {
                return Result.fail("不能购买自己发布的商品");
            }
            if (sellerId == null) {
                sellerId = p.getSellerId();
            } else if (!sellerId.equals(p.getSellerId())) {
                return Result.fail("一次只能结算同一卖家的商品");
            }
            products.add(p);
            total = total.add(p.getPrice());
        }

        OrderInfo order = new OrderInfo();
        order.setOrderNo(nextOrderNo());
        order.setBuyerId(buyerId);
        order.setSellerId(sellerId);
        order.setTotalAmount(total);
        order.setStatus("UNPAID");
        order.setReceiverName(form.getReceiver().getName());
        order.setReceiverPhone(form.getReceiver().getPhone());
        order.setReceiverAddress(form.getReceiver().getAddress());
        save(order);

        for (Product p : products) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setProductId(p.getId());
            item.setTitleSnapshot(p.getTitle());
            item.setCoverUrl(firstImage(p.getId()));
            item.setPrice(p.getPrice());
            item.setQuantity(1);
            orderItemMapper.insert(item);

            p.setStatus("SOLD_OUT");
            productMapper.updateById(p);

            cartItemMapper.delete(new LambdaQueryWrapper<CartItem>()
                    .eq(CartItem::getBuyerId, buyerId)
                    .eq(CartItem::getProductId, p.getId()));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderNo", order.getOrderNo());
        data.put("status", order.getStatus());
        data.put("totalAmount", order.getTotalAmount());
        return Result.success(data);
    }

    // ==================== 查询 ====================

    @Override
    public Result list(OrderQuery query) {
        String view = query.getView();
        String status = query.getStatus();
        Long userId = UserHolder.requireUserId();
        int p = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int s = query.getSize() == null || query.getSize() < 1 ? 20 : Math.min(query.getSize(), 50);

        LambdaQueryWrapper<OrderInfo> qw = new LambdaQueryWrapper<>();
        if ("seller".equals(view)) {
            qw.eq(OrderInfo::getSellerId, userId);
        } else {
            qw.eq(OrderInfo::getBuyerId, userId);
        }
        qw.eq(StringUtils.hasText(status), OrderInfo::getStatus, status)
                .orderByDesc(OrderInfo::getCreateTime);

        Page<OrderInfo> result = page(new Page<>(p, s), qw);
        List<Map<String, Object>> list = new ArrayList<>();
        for (OrderInfo o : result.getRecords()) {
            Map<String, Object> m = orderView(o);
            m.put("time", o.getCreateTime());
            list.add(m);
        }
        return Result.success(list, result.getTotal());
    }

    @Override
    public Result detail(String orderNo) {
        OrderInfo order = byNo(orderNo);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        Long userId = UserHolder.getUserId();
        String role = UserHolder.getRole();
        boolean party = order.getBuyerId().equals(userId) || order.getSellerId().equals(userId);
        if (!party && !"ADMIN".equals(role) && !"CUSTOMER_SERVICE".equals(role)) {
            return Result.fail("无权查看该订单");
        }

        Map<String, Object> data = orderView(order);
        data.put("receiverName", order.getReceiverName());
        data.put("receiverPhone", order.getReceiverPhone());
        data.put("receiverAddress", order.getReceiverAddress());
        data.put("payTime", order.getPayTime());
        data.put("shipTime", order.getShipTime());
        data.put("finishTime", order.getFinishTime());
        data.put("cancelReason", order.getCancelReason());
        data.put("items", items(order.getId()));
        List<Map<String, Object>> refunds = new ArrayList<>();
        for (RefundRequest r : refundMapper.selectList(new LambdaQueryWrapper<RefundRequest>()
                .eq(RefundRequest::getOrderId, order.getId()))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("refundId", r.getId());
            m.put("reason", r.getReason());
            m.put("stage", r.getStage());
            m.put("sellerAgree", r.getSellerAgree());
            m.put("handleResult", r.getHandleResult());
            refunds.add(m);
        }
        data.put("refunds", refunds);
        return Result.success(data);
    }

    // ==================== 状态流转 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result pay(String orderNo, String mockResult, String requestId) {
        OrderInfo order = byNo(orderNo);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (!order.getBuyerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能支付自己的订单");
        }
        if ("PAID".equals(order.getStatus()) || "SHIPPED".equals(order.getStatus())) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("status", order.getStatus());
            return Result.success(data);
        }
        if (!"UNPAID".equals(order.getStatus())) {
            return Result.fail("订单当前状态不允许支付");
        }
        if (StringUtils.hasText(requestId) && requestId.equals(order.getRequestId())) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("status", order.getStatus());
            return Result.success(data);
        }

        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setPayNo("P" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000));
        payment.setAmount(order.getTotalAmount());
        payment.setResult("FAIL".equals(mockResult) ? "FAIL" : "SUCCESS");
        payment.setFailReason("FAIL".equals(mockResult) ? "模拟支付失败" : null);
        payment.setPayTime(LocalDateTime.now());
        paymentMapper.insert(payment);

        if ("FAIL".equals(mockResult)) {
            return Result.fail("支付失败，订单未生成");
        }

        order.setStatus("PAID");
        order.setPayTime(LocalDateTime.now());
        order.setRequestId(requestId);
        updateById(order);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", order.getStatus());
        return Result.success(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result cancel(String orderNo, String reason) {
        OrderInfo order = byNo(orderNo);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (!order.getBuyerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能取消自己的订单");
        }
        if (!"UNPAID".equals(order.getStatus())) {
            return Result.fail("只有待付款订单可以取消");
        }
        order.setStatus("CANCELLED");
        order.setCancelReason(reason);
        order.setCancelTime(LocalDateTime.now());
        updateById(order);
        releaseProducts(order.getId());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", order.getStatus());
        return Result.success(data);
    }

    @Override
    public Result ship(String orderNo) {
        OrderInfo order = byNo(orderNo);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (!order.getSellerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能操作自己的订单");
        }
        if (!"PAID".equals(order.getStatus())) {
            return Result.fail("只有已付款订单可以发货");
        }
        order.setStatus("SHIPPED");
        order.setShipTime(LocalDateTime.now());
        updateById(order);
        return Result.success(statusOf(order));
    }

    @Override
    public Result receive(String orderNo) {
        OrderInfo order = byNo(orderNo);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (!order.getBuyerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能操作自己的订单");
        }
        if (!"SHIPPED".equals(order.getStatus())) {
            return Result.fail("只有已发货订单可以确认收货");
        }
        order.setStatus("FINISHED");
        order.setFinishTime(LocalDateTime.now());
        updateById(order);
        return Result.success(statusOf(order));
    }

    @Override
    public Result refund(String orderNo, String reason) {
        OrderInfo order = byNo(orderNo);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (!order.getBuyerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能对自己的订单申请退款");
        }
        if (!"PAID".equals(order.getStatus()) && !"SHIPPED".equals(order.getStatus())
                && !"FINISHED".equals(order.getStatus())) {
            return Result.fail("订单当前状态不允许申请退款");
        }
        if (!StringUtils.hasText(reason)) {
            return Result.fail("请填写退款理由");
        }

        RefundRequest r = new RefundRequest();
        r.setOrderId(order.getId());
        r.setBuyerId(order.getBuyerId());
        r.setReason(reason);
        r.setStage("SELLER");
        refundMapper.insert(r);

        order.setStatus("REFUNDING");
        updateById(order);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("refundId", r.getId());
        data.put("status", order.getStatus());
        return Result.success(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result agreeRefund(Long refundId) {
        RefundRequest r = refundMapper.selectById(refundId);
        if (r == null) {
            return Result.fail("退款申请不存在");
        }
        OrderInfo order = getById(r.getOrderId());
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (!order.getSellerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能处理自己订单的退款");
        }
        r.setSellerAgree(true);
        r.setHandlerId(UserHolder.getUserId());
        r.setHandleResult("卖家同意退款");
        r.setHandleTime(LocalDateTime.now());
        refundMapper.updateById(r);

        order.setStatus("REFUNDED");
        updateById(order);
        releaseProducts(order.getId());
        return Result.success(statusOf(order));
    }

    @Override
    public Result rejectRefund(Long refundId) {
        RefundRequest r = refundMapper.selectById(refundId);
        if (r == null) {
            return Result.fail("退款申请不存在");
        }
        OrderInfo order = getById(r.getOrderId());
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (!order.getSellerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能处理自己订单的退款");
        }
        r.setSellerAgree(false);
        r.setStage("SERVICE");
        r.setHandleTime(LocalDateTime.now());
        refundMapper.updateById(r);

        Ticket ticket = new Ticket();
        ticket.setUserId(r.getBuyerId());
        ticket.setSource("REFUND");
        ticket.setOrderNo(order.getOrderNo());
        ticket.setTitle("退款争议：" + order.getOrderNo());
        ticket.setStatus("PENDING");
        ticket.setForwardToAdmin(false);
        ticketMapper.insert(ticket);

        r.setTicketId(ticket.getId());
        refundMapper.updateById(r);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("ticketId", ticket.getId());
        return Result.success(data);
    }

    @Override
    public Result judgeRefund(Long refundId, Boolean agree, String remark) {
        RefundRequest r = refundMapper.selectById(refundId);
        if (r == null) {
            return Result.fail("退款申请不存在");
        }
        OrderInfo order = getById(r.getOrderId());
        if (order == null) {
            return Result.fail("订单不存在");
        }
        boolean pass = Boolean.TRUE.equals(agree);
        r.setHandlerId(UserHolder.requireUserId());
        r.setHandleResult(remark);
        r.setHandleTime(LocalDateTime.now());
        r.setStage("ADMIN");
        refundMapper.updateById(r);

        order.setStatus(pass ? "REFUNDED" : "PAID");
        updateById(order);
        if (pass) {
            releaseProducts(order.getId());
        }
        return Result.success(statusOf(order));
    }

    // ==================== 私有方法 ====================

    /**
     * 按订单号查询订单。
     *
     * @param orderNo 订单号
     * @return 订单实体，不存在返回 null
     */
    private OrderInfo byNo(String orderNo) {
        return lambdaQuery().eq(OrderInfo::getOrderNo, orderNo).one();
    }

    /**
     * 把订单状态封装为 {status} 结构。
     *
     * @param order 订单实体
     * @return 含 status 的数据
     */
    private Map<String, Object> statusOf(OrderInfo order) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", order.getStatus());
        return data;
    }

    /**
     * 构造订单摘要视图（列表与创建订单返回使用）。
     *
     * @param o 订单实体
     * @return 含 orderNo/status/totalAmount/cover/title/createTime 的数据
     */
    private Map<String, Object> orderView(OrderInfo o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderNo", o.getOrderNo());
        m.put("status", o.getStatus());
        m.put("totalAmount", o.getTotalAmount());
        m.put("cover", items(o.getId()).isEmpty() ? null
                : items(o.getId()).get(0).get("cover"));
        m.put("title", items(o.getId()).isEmpty() ? null
                : items(o.getId()).get(0).get("title"));
        m.put("createTime", o.getCreateTime());
        return m;
    }

    /**
     * 查询订单项并转换为视图列表。
     *
     * @param orderId 订单 id
     * @return 订单项视图列表（productId/title/cover/price/quantity）
     */
    private List<Map<String, Object>> items(Long orderId) {
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (OrderItem it : items) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("productId", it.getProductId());
            m.put("title", it.getTitleSnapshot());
            m.put("cover", it.getCoverUrl());
            m.put("price", it.getPrice());
            m.put("quantity", it.getQuantity());
            list.add(m);
        }
        return list;
    }

    /**
     * 释放订单涉及的商品：由售罄恢复为已发布。
     *
     * @param orderId 订单 id
     */
    private void releaseProducts(Long orderId) {
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId));
        for (OrderItem it : items) {
            Product p = productMapper.selectById(it.getProductId());
            if (p != null && "SOLD_OUT".equals(p.getStatus())) {
                p.setStatus("PUBLISHED");
                productMapper.updateById(p);
            }
        }
    }

    /**
     * 取商品第一张图片（封面）。
     *
     * @param productId 商品 id
     * @return 封面 URL；无图片时返回 null
     */
    private String firstImage(Long productId) {
        List<ProductImage> images = imageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                .eq(ProductImage::getProductId, productId)
                .orderByAsc(ProductImage::getSortNo));
        return images.isEmpty() ? null : images.get(0).getUrl();
    }

    /**
     * 生成订单号：O + 时间戳 + 4 位随机数。
     *
     * @return 新订单号
     */
    private String nextOrderNo() {
        return "O" + LocalDateTime.now().format(NO_FMT)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
