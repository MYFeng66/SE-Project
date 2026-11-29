package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.OrderForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Reservation;

/** 交易（M4）：下单、支付、发货、退款 */
public interface IOrderService extends IService<OrderInfo> {

    /** 卖家确认预约时生成待付款订单 */
    Result createUnpaidOrder(Reservation reservation);

    Result create(OrderForm form);

    Result list(String view, String status, Integer page, Integer size);

    Result detail(String orderNo);

    Result pay(String orderNo, String mockResult, String requestId);

    Result cancel(String orderNo, String reason);

    Result ship(String orderNo);

    Result receive(String orderNo);

    Result refund(String orderNo, String reason);

    Result agreeRefund(Long refundId);

    Result rejectRefund(Long refundId);

    Result judgeRefund(Long refundId, Boolean agree, String remark);
}
