package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.form.OrderForm;
import com.se.project.resaleplatform.dto.query.OrderQuery;
import com.se.project.resaleplatform.entity.CartItem;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Payment;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.ProductImage;
import com.se.project.resaleplatform.entity.RefundRequest;
import com.se.project.resaleplatform.entity.Reservation;
import com.se.project.resaleplatform.entity.Ticket;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.entity.UserAddress;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.CartItemMapper;
import com.se.project.resaleplatform.mapper.OrderInfoMapper;
import com.se.project.resaleplatform.mapper.PaymentMapper;
import com.se.project.resaleplatform.mapper.ProductImageMapper;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.mapper.RefundRequestMapper;
import com.se.project.resaleplatform.mapper.ReservationMapper;
import com.se.project.resaleplatform.mapper.TicketMapper;
import com.se.project.resaleplatform.mapper.UserAddressMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IOrderService;
import com.se.project.resaleplatform.utils.OrderStatus;
import com.se.project.resaleplatform.utils.PageConstants;
import com.se.project.resaleplatform.utils.ProductStatus;
import com.se.project.resaleplatform.utils.RefundStage;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.TicketStatus;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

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

    private final ProductMapper productMapper;
    private final ProductImageMapper imageMapper;
    private final PaymentMapper paymentMapper;
    private final ReservationMapper reservationMapper;
    private final RefundRequestMapper refundMapper;
    private final TicketMapper ticketMapper;
    private final CartItemMapper cartItemMapper;
    private final UserMapper userMapper;
    private final UserAddressMapper userAddressMapper;

    public OrderService(ProductMapper productMapper,
                        ProductImageMapper imageMapper, PaymentMapper paymentMapper,
                        ReservationMapper reservationMapper, RefundRequestMapper refundMapper,
                        TicketMapper ticketMapper, CartItemMapper cartItemMapper,
                        UserMapper userMapper, UserAddressMapper userAddressMapper) {
        this.productMapper = productMapper;
        this.imageMapper = imageMapper;
        this.paymentMapper = paymentMapper;
        this.reservationMapper = reservationMapper;
        this.refundMapper = refundMapper;
        this.ticketMapper = ticketMapper;
        this.cartItemMapper = cartItemMapper;
        this.userMapper = userMapper;
        this.userAddressMapper = userAddressMapper;
    }

    // ==================== 创建订单 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createUnpaidOrder(Reservation reservation) {
        Product product = productMapper.selectById(reservation.getProductId());
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        if (!ProductStatus.PUBLISHED.equals(product.getStatus())) {
            throw new BusinessException("商品当前状态不允许生成订单");
        }
        User buyer = userMapper.selectById(reservation.getBuyerId());
        String receiverName = buyer == null ? "待补充" : buyer.getNickname();
        String receiverPhone = buyer == null ? "待补充" : buyer.getPhone();

        OrderInfo order = buildUnpaidOrder(product, reservation.getBuyerId(),
                receiverName, receiverPhone, "待买家补充");
        save(order);

        // 二手单件：下单即锁定商品
        product.setStatus(ProductStatus.SOLD_OUT);
        productMapper.updateById(product);

        reservation.setOrderId(order.getId());
        reservationMapper.updateById(reservation);

        return orderView(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(OrderForm form) {
        Long buyerId = UserHolder.requireUserId();
        if (form == null) {
            throw new BusinessException("请选择要购买的商品");
        }

        List<OrderForm.Item> items = form.getItems();
        if (items == null || items.isEmpty()) {
            throw new BusinessException("请选择要购买的商品");
        }

        UserAddress address = userAddressMapper.selectById(form.getAddressId());
        String receiverName = address.getName();
        String receiverPhone = address.getPhone();
        String receiverAddress = address.getAddress();
        if (address.getAddress() == null
                || !StringUtils.hasText(receiverName)
                || !StringUtils.hasText(receiverPhone)
                || !StringUtils.hasText(receiverAddress)) {
            throw new BusinessException("收货地址不完整");
        }

        List<Product> products = new ArrayList<>();
        Long sellerId = null;
        for (OrderForm.Item it : items) {
            Product p = productMapper.selectById(it.getProductId());
            if (p == null || Boolean.TRUE.equals(p.getDeleted())) {
                throw new BusinessException("商品不存在");
            }
            if (!ProductStatus.PUBLISHED.equals(p.getStatus())) {
                throw new BusinessException("商品【" + p.getTitle() + "】当前不可购买");
            }
            if (p.getSellerId().equals(buyerId)) {
                throw new BusinessException("不能购买自己发布的商品");
            }
            if (sellerId == null) {
                sellerId = p.getSellerId();
            } else if (!sellerId.equals(p.getSellerId())) {
                throw new BusinessException("一次只能结算同一卖家的商品");
            }
            products.add(p);
        }

        // 一商品一订单：每件商品单独成单，快照直接写入订单主表
        List<String> orderNos = new ArrayList<>();
        for (Product p : products) {
            OrderInfo order = buildUnpaidOrder(p, buyerId, receiverName, receiverPhone, receiverAddress);
            save(order);

            p.setStatus(ProductStatus.SOLD_OUT);
            productMapper.updateById(p);

            cartItemMapper.delete(new LambdaQueryWrapper<CartItem>()
                    .eq(CartItem::getBuyerId, buyerId)
                    .eq(CartItem::getProductId, p.getId()));

            orderNos.add(order.getOrderNo());
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderNos", orderNos);
        data.put("count", orderNos.size());
        return data;
    }

    // ==================== 查询 ====================

    @Override
    public IPage<Map<String, Object>> pageOrders(OrderQuery query) {
        String view = query.getView();
        String status = query.getStatus();
        Long userId = UserHolder.requireUserId();
        int page = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1
                ? PageConstants.DEFAULT_PAGE_SIZE
                : Math.min(query.getSize(), PageConstants.MAX_PAGE_SIZE);

        LambdaQueryWrapper<OrderInfo> qw = new LambdaQueryWrapper<>();
        if ("seller".equals(view)) {
            qw.eq(OrderInfo::getSellerId, userId)
                    .eq(OrderInfo::getSellerDeleted, false);
        } else {
            qw.eq(OrderInfo::getBuyerId, userId)
                    .eq(OrderInfo::getBuyerDeleted, false);
        }
        qw.eq(StringUtils.hasText(status), OrderInfo::getStatus, status)
                .orderByDesc(OrderInfo::getCreateTime);

        return page(new Page<>(page, size), qw).convert(o -> {
            Map<String, Object> m = orderView(o);
            m.put("time", o.getCreateTime());
            return m;
        });
    }

    @Override
    public Map<String, Object> detail(String orderNo) {
        OrderInfo order = requireOrder(orderNo);
        Long userId = UserHolder.requireUserId();
        String role = UserHolder.getRole();
        boolean party = order.getBuyerId().equals(userId) || order.getSellerId().equals(userId);
        if (!party && !Role.ADMIN.equals(role) && !Role.CUSTOMER_SERVICE.equals(role)) {
            throw new BusinessException("无权查看该订单");
        }

        boolean buyerDeleted = Boolean.TRUE.equals(order.getBuyerDeleted())
                && userId.equals(order.getBuyerId());
        boolean sellerDeleted = Boolean.TRUE.equals(order.getSellerDeleted())
                && userId.equals(order.getSellerId());
        if (buyerDeleted || sellerDeleted) {
            throw new BusinessException("该订单已删除");
        }

        Map<String, Object> data = orderView(order);
        data.put("receiverName", order.getReceiverName());
        data.put("receiverPhone", order.getReceiverPhone());
        data.put("receiverAddress", order.getReceiverAddress());
        data.put("payTime", order.getPayTime());
        data.put("shipTime", order.getShipTime());
        data.put("finishTime", order.getFinishTime());
        data.put("cancelReason", order.getCancelReason());
        data.put("items", buildItemViews(order));

        List<Map<String, Object>> refunds = new ArrayList<>();
        for (RefundRequest refund : refundMapper.selectList(new LambdaQueryWrapper<RefundRequest>()
                .eq(RefundRequest::getOrderId, order.getId()))) {
            refunds.add(buildRefundView(refund));
        }
        data.put("refunds", refunds);
        return data;
    }

    // ==================== 状态流转 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> pay(String orderNo, String mockResult, String requestId) {
        OrderInfo order = requireOrder(orderNo);
        if (!order.getBuyerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能支付自己的订单");
        }
        if (OrderStatus.PAID.equals(order.getStatus()) || OrderStatus.SHIPPED.equals(order.getStatus())) {
            return statusOf(order);
        }
        if (!OrderStatus.UNPAID.equals(order.getStatus())) {
            throw new BusinessException("订单当前状态不允许支付");
        }
        if (StringUtils.hasText(requestId) && requestId.equals(order.getRequestId())) {
            return statusOf(order);
        }

        paymentMapper.insert(buildPayment(order, mockResult));
        if ("FAIL".equals(mockResult)) {
            throw new BusinessException("支付失败，订单未生成");
        }

        order.setStatus(OrderStatus.PAID);
        order.setPayTime(LocalDateTime.now());
        order.setRequestId(requestId);
        updateById(order);
        return statusOf(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> cancel(String orderNo, String reason) {
        OrderInfo order = requireOrder(orderNo);
        if (!order.getBuyerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能取消自己的订单");
        }
        if (!OrderStatus.UNPAID.equals(order.getStatus())) {
            throw new BusinessException("只有待付款订单可以取消");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason);
        order.setCancelTime(LocalDateTime.now());
        updateById(order);
        releaseProducts(order);
        return statusOf(order);
    }

    @Override
    public Map<String, Object> ship(String orderNo) {
        OrderInfo order = requireOrder(orderNo);
        if (!order.getSellerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能操作自己的订单");
        }
        if (!OrderStatus.PAID.equals(order.getStatus())) {
            throw new BusinessException("只有已付款订单可以发货");
        }
        order.setStatus(OrderStatus.SHIPPED);
        order.setShipTime(LocalDateTime.now());
        updateById(order);
        return statusOf(order);
    }

    @Override
    public Map<String, Object> receive(String orderNo) {
        OrderInfo order = requireOrder(orderNo);
        if (!order.getBuyerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能操作自己的订单");
        }
        if (!OrderStatus.SHIPPED.equals(order.getStatus())) {
            throw new BusinessException("只有已发货订单可以确认收货");
        }
        order.setStatus(OrderStatus.FINISHED);
        order.setFinishTime(LocalDateTime.now());
        updateById(order);
        return statusOf(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> refund(String orderNo, String reason) {
        OrderInfo order = requireOrder(orderNo);
        if (!order.getBuyerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能对自己的订单申请退款");
        }
        if (!OrderStatus.PAID.equals(order.getStatus()) && !OrderStatus.SHIPPED.equals(order.getStatus())
                && !OrderStatus.FINISHED.equals(order.getStatus())) {
            throw new BusinessException("订单当前状态不允许申请退款");
        }
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("请填写退款理由");
        }

        RefundRequest refund = new RefundRequest();
        refund.setOrderId(order.getId());
        refund.setBuyerId(order.getBuyerId());
        refund.setReason(reason);
        refund.setStage(RefundStage.SELLER);
        refundMapper.insert(refund);

        order.setStatus(OrderStatus.REFUNDING);
        updateById(order);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("refundId", refund.getId());
        data.put("status", order.getStatus());
        return data;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> agreeRefund(Long refundId) {
        RefundRequest refund = requireRefund(refundId);
        OrderInfo order = requireOrder(refund.getOrderId());
        if (!order.getSellerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能处理自己订单的退款");
        }
        refund.setSellerAgree(true);
        refund.setHandlerId(UserHolder.getUserId());
        refund.setHandleResult("卖家同意退款");
        refund.setHandleTime(LocalDateTime.now());
        refundMapper.updateById(refund);

        order.setStatus(OrderStatus.REFUNDED);
        updateById(order);
        releaseProducts(order);
        return statusOf(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> rejectRefund(Long refundId) {
        RefundRequest refund = requireRefund(refundId);
        OrderInfo order = requireOrder(refund.getOrderId());
        if (!order.getSellerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能处理自己订单的退款");
        }
        refund.setSellerAgree(false);
        refund.setStage(RefundStage.SERVICE);
        refund.setHandleTime(LocalDateTime.now());
        refundMapper.updateById(refund);

        Ticket ticket = buildRefundTicket(order, refund);
        ticketMapper.insert(ticket);

        refund.setTicketId(ticket.getId());
        refundMapper.updateById(refund);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("ticketId", ticket.getId());
        return data;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> judgeRefund(Long refundId, Boolean agree, String remark) {
        RefundRequest refund = requireRefund(refundId);
        OrderInfo order = requireOrder(refund.getOrderId());
        boolean pass = Boolean.TRUE.equals(agree);
        refund.setHandlerId(UserHolder.requireUserId());
        refund.setHandleResult(remark);
        refund.setHandleTime(LocalDateTime.now());
        refund.setStage(RefundStage.ADMIN);
        refundMapper.updateById(refund);

        order.setStatus(pass ? OrderStatus.REFUNDED : OrderStatus.PAID);
        updateById(order);
        if (pass) {
            releaseProducts(order);
        }
        return statusOf(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeOrder(String orderNo) {
        Long userId = UserHolder.requireUserId();
        List<OrderInfo> orders = list(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getOrderNo, orderNo));
        for (OrderInfo order : orders) {
            if (userId.equals(order.getBuyerId())) {
                order.setBuyerDeleted(true);
            } else {
                order.setSellerDeleted(true);
            }
            updateById(order);
        }
    }

    // ==================== 私有方法 ====================

    private OrderInfo requireOrder(String orderNo) {
        OrderInfo order = byNo(orderNo);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    private OrderInfo requireOrder(Long id) {
        OrderInfo order = getById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    private RefundRequest requireRefund(Long refundId) {
        RefundRequest refund = refundMapper.selectById(refundId);
        if (refund == null) {
            throw new BusinessException("退款申请不存在");
        }
        return refund;
    }

    /** 按订单号查订单，不存在返回 null。 */
    private OrderInfo byNo(String orderNo) {
        return lambdaQuery().eq(OrderInfo::getOrderNo, orderNo).one();
    }

    private Map<String, Object> statusOf(OrderInfo order) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", order.getStatus());
        return data;
    }

    /** 订单摘要视图（列表与创建订单返回使用）。 */
    private Map<String, Object> orderView(OrderInfo o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderNo", o.getOrderNo());
        m.put("status", o.getStatus());
        m.put("totalAmount", o.getTotalAmount());
        m.put("cover", o.getCoverUrl());
        m.put("title", o.getTitleSnapshot());
        m.put("createTime", o.getCreateTime());
        return m;
    }

    /** 一单一商品，由订单主表快照拼出单元素列表。 */
    private List<Map<String, Object>> buildItemViews(OrderInfo o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("productId", o.getProductId());
        m.put("title", o.getTitleSnapshot());
        m.put("cover", o.getCoverUrl());
        m.put("price", o.getTotalAmount());
        m.put("quantity", 1);
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(m);
        return list;
    }

    private Map<String, Object> buildRefundView(RefundRequest refund) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("refundId", refund.getId());
        m.put("reason", refund.getReason());
        m.put("stage", refund.getStage());
        m.put("sellerAgree", refund.getSellerAgree());
        m.put("handleResult", refund.getHandleResult());
        return m;
    }

    private OrderInfo buildUnpaidOrder(Product product, Long buyerId,
                                       String receiverName, String receiverPhone, String receiverAddress) {
        OrderInfo order = new OrderInfo();
        order.setOrderNo(nextOrderNo());
        order.setBuyerId(buyerId);
        order.setSellerId(product.getSellerId());
        order.setProductId(product.getId());
        order.setTitleSnapshot(product.getTitle());
        order.setCoverUrl(firstImage(product.getId()));
        order.setTotalAmount(product.getPrice());
        order.setStatus(OrderStatus.UNPAID);
        order.setReceiverName(receiverName);
        order.setReceiverPhone(receiverPhone);
        order.setReceiverAddress(receiverAddress);
        order.setBuyerDeleted(false);
        order.setSellerDeleted(false);
        return order;
    }

    private Payment buildPayment(OrderInfo order, String mockResult) {
        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setPayNo("P" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000));
        payment.setAmount(order.getTotalAmount());
        payment.setResult("FAIL".equals(mockResult) ? "FAIL" : "SUCCESS");
        payment.setFailReason("FAIL".equals(mockResult) ? "模拟支付失败" : null);
        payment.setPayTime(LocalDateTime.now());
        return payment;
    }

    private Ticket buildRefundTicket(OrderInfo order, RefundRequest refund) {
        Ticket ticket = new Ticket();
        ticket.setUserId(refund.getBuyerId());
        ticket.setSource("REFUND");
        ticket.setOrderNo(order.getOrderNo());
        ticket.setTitle("退款争议：" + order.getOrderNo());
        ticket.setStatus(TicketStatus.PENDING);
        ticket.setForwardToAdmin(false);
        return ticket;
    }

    /** 释放订单商品：由售罄恢复为已发布。 */
    private void releaseProducts(OrderInfo order) {
        Product product = productMapper.selectById(order.getProductId());
        if (product != null && ProductStatus.SOLD_OUT.equals(product.getStatus())) {
            product.setStatus(ProductStatus.PUBLISHED);
            productMapper.updateById(product);
        }
    }

    /** 取商品第一张图片（封面）。 */
    private String firstImage(Long productId) {
        List<ProductImage> images = imageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                .eq(ProductImage::getProductId, productId)
                .orderByAsc(ProductImage::getSortNo));
        return images.isEmpty() ? null : images.get(0).getUrl();
    }

    /** 生成订单号：O + 时间戳 + 4 位随机数。 */
    private String nextOrderNo() {
        return "O" + LocalDateTime.now().format(NO_FMT)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
