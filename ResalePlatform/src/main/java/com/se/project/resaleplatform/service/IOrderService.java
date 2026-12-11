package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.form.OrderForm;
import com.se.project.resaleplatform.dto.query.OrderQuery;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Reservation;

import java.util.Map;

/** 交易（M4）：下单、支付、发货、退款 */
public interface IOrderService extends IService<OrderInfo> {

    /** 卖家确认预约时生成待付款订单 */
    Map<String, Object> createUnpaidOrder(Reservation reservation);

    /** 买家下单，一次只能结算同一卖家的商品 */
    Map<String, Object> create(OrderForm form);

    /** 订单列表：view=buyer/seller，可按状态筛选，分页返回 */
    IPage<Map<String, Object>> pageOrders(OrderQuery query);

    /** 订单详情（仅买卖双方、管理员、客服可见） */
    Map<String, Object> detail(String orderNo);

    /** 模拟支付，requestId 用于幂等 */
    Map<String, Object> pay(String orderNo, String mockResult, String requestId);

    /** 买家取消待付款订单 */
    Map<String, Object> cancel(String orderNo, String reason);

    /** 卖家发货 */
    Map<String, Object> ship(String orderNo);

    /** 买家确认收货 */
    Map<String, Object> receive(String orderNo);

    /** 买家申请退款 */
    Map<String, Object> refund(String orderNo, String reason);

    /** 卖家同意退款 */
    Map<String, Object> agreeRefund(Long refundId);

    /** 卖家拒绝退款，自动转客服工单 */
    Map<String, Object> rejectRefund(Long refundId);

    /** 管理员裁决退款 */
    Map<String, Object> judgeRefund(Long refundId, Boolean agree, String remark);

    /** 删除订单（按当前身份置买家/卖家软删标记） */
    void removeOrder(String orderNo);
}
