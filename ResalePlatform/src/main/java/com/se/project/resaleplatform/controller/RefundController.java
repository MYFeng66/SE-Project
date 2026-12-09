package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.AgreeRemarkForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IOrderService;
import org.springframework.web.bind.annotation.*;

/** 退款处理（买家申请入口在 OrderController，这里只放卖家与管理员动作） */
@RestController
@RequestMapping("/refunds")
public class RefundController {

    private final IOrderService orderService;

    public RefundController(IOrderService orderService) {
        this.orderService = orderService;
    }

    /** 卖家同意退款 */
    @PostMapping("/{id}/agree")
    public Result agree(@PathVariable Long id) {
        return orderService.agreeRefund(id);
    }

    /** 卖家拒绝退款，自动转客服工单 */
    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id) {
        return orderService.rejectRefund(id);
    }

    /** 管理员裁决退款 */
    @PostMapping("/{id}/judge")
    public Result judge(@PathVariable Long id, @RequestBody AgreeRemarkForm form) {
        Boolean agree = Boolean.TRUE.equals(form.getAgree());
        return orderService.judgeRefund(id, agree, form.getRemark());
    }
}
