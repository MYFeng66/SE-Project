package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.OrderForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IOrderService;
import org.springframework.web.bind.annotation.*;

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
        return orderService.create(form);
    }

    /** 订单列表：view=buyer / seller */
    @GetMapping
    public Result list(@RequestParam(required = false) String view,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        return orderService.list(view, status, page, size);
    }

    /** 订单详情 */
    @GetMapping("/{orderNo}")
    public Result detail(@PathVariable String orderNo) {
        return orderService.detail(orderNo);
    }

    /** 模拟支付，可带 X-Request-Id 做幂等 */
    @PostMapping("/{orderNo}/pay")
    public Result pay(@PathVariable String orderNo,
                      @RequestBody(required = false) Map<String, String> body,
                      @RequestHeader(value = "X-Request-Id", required = false) String requestId) {
        String mockResult = body == null ? "SUCCESS" : body.getOrDefault("mockResult", "SUCCESS");
        return orderService.pay(orderNo, mockResult, requestId);
    }

    /** 取消待付款订单 */
    @PostMapping("/{orderNo}/cancel")
    public Result cancel(@PathVariable String orderNo, @RequestBody(required = false) Map<String, String> body) {
        return orderService.cancel(orderNo, body == null ? null : body.get("reason"));
    }

    /** 卖家发货 */
    @PostMapping("/{orderNo}/ship")
    public Result ship(@PathVariable String orderNo) {
        return orderService.ship(orderNo);
    }

    /** 买家确认收货 */
    @PostMapping("/{orderNo}/receive")
    public Result receive(@PathVariable String orderNo) {
        return orderService.receive(orderNo);
    }

    /** 申请退款 */
    @PostMapping("/{orderNo}/refund")
    public Result refund(@PathVariable String orderNo, @RequestBody Map<String, String> body) {
        return orderService.refund(orderNo, body.get("reason"));
    }
}
