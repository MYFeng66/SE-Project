package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.form.OrderForm;
import com.se.project.resaleplatform.dto.query.OrderQuery;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Reservation;

/** 交易（M4）：下单、支付、发货、退款 */
public interface IOrderService extends IService<OrderInfo> {

    /** 卖家确认预约时生成待付款订单 */
    Result createUnpaidOrder(Reservation reservation);

    /** 买家下单，一次只能结算同一卖家的商品 */
    Result create(OrderForm form);

    /** 订单列表：view=buyer/seller，可按状态筛选，分页返回 */
    Result list(OrderQuery query);

    /** 订单详情（仅买卖双方、管理员、客服可见） */
    Result detail(String orderNo);

    /** 模拟支付，requestId 用于幂等 */
    Result pay(String orderNo, String mockResult, String requestId);

    /** 买家取消待付款订单 */
    Result cancel(String orderNo, String reason);

    /** 卖家发货 */
    Result ship(String orderNo);

    /** 买家确认收货 */
    Result receive(String orderNo);

    /** 买家申请退款 */
    Result refund(String orderNo, String reason);

    /** 卖家同意退款 */
    Result agreeRefund(Long refundId);

    /** 卖家拒绝退款，自动转客服工单 */
    Result rejectRefund(Long refundId);

    /** 管理员裁决退款 */
    Result judgeRefund(Long refundId, Boolean agree, String remark);
}
