package com.se.project.resaleplatform.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.dto.form.OrderForm;
import com.se.project.resaleplatform.dto.form.PayForm;
import com.se.project.resaleplatform.dto.form.ReasonForm;
import com.se.project.resaleplatform.dto.query.OrderQuery;
import com.se.project.resaleplatform.service.IOrderService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 交易（M4）：下单、支付、发货、收货、退款 */
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final IOrderService orderService;

    public OrderController(IOrderService orderService) {
        this.orderService = orderService;
    }

    /** 下单 */
    @PostMapping
    public Result create(@RequestBody OrderForm form) {
        return Result.success(orderService.create(form));
    }

    /** 订单列表：view=buyer / seller */
    @GetMapping
    public Result list(OrderQuery query) {
        IPage<Map<String, Object>> pageResult = orderService.pageOrders(query);
        return Result.success(pageResult.getRecords(), pageResult.getTotal());
    }

    /** 订单详情 */
    @GetMapping("/{orderNo}")
    public Result detail(@PathVariable String orderNo) {
        return Result.success(orderService.detail(orderNo));
    }

    /** 模拟支付，可带 X-Request-Id 做幂等 */
    @PostMapping("/{orderNo}/pay")
    public Result pay(@PathVariable String orderNo,
                      @RequestBody(required = false) PayForm form,
                      @RequestHeader(value = "X-Request-Id", required = false) String requestId) {
        String mockResult = form == null || form.getMockResult() == null ? "SUCCESS" : form.getMockResult();
        return Result.success(orderService.pay(orderNo, mockResult, requestId));
    }

    /** 取消待付款订单 */
    @PostMapping("/{orderNo}/cancel")
    public Result cancel(@PathVariable String orderNo, @RequestBody(required = false) ReasonForm form) {
        return Result.success(orderService.cancel(orderNo, form == null ? null : form.getReason()));
    }

    /** 卖家发货 */
    @PostMapping("/{orderNo}/ship")
    public Result ship(@PathVariable String orderNo) {
        return Result.success(orderService.ship(orderNo));
    }

    /** 买家确认收货 */
    @PostMapping("/{orderNo}/receive")
    public Result receive(@PathVariable String orderNo) {
        return Result.success(orderService.receive(orderNo));
    }

    /** 申请退款 */
    @PostMapping("/{orderNo}/refund")
    public Result refund(@PathVariable String orderNo, @RequestBody ReasonForm form) {
        return Result.success(orderService.refund(orderNo, form.getReason()));
    }

    /** 删除订单 */
    @DeleteMapping("/{orderNo}")
    public Result delete(@PathVariable String orderNo) {
        orderService.removeOrder(orderNo);
        return Result.success();
    }
}
