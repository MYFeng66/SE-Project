package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.ReasonForm;
import com.se.project.resaleplatform.dto.form.ReservationForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IReservationService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 预约（M3） */
@RestController
@RequestMapping("/reservations")
public class ReservationController {

    private final IReservationService reservationService;

    public ReservationController(IReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** 买家发起预约 */
    @PostMapping
    public Result create(@RequestBody ReservationForm form) {
        return Result.success(reservationService.createReservation(form.getProductId()));
    }

    /** 买家取消预约 */
    @DeleteMapping("/{id}")
    public Result cancel(@PathVariable Long id) {
        return Result.success(reservationService.cancel(id));
    }

    /** 我发起的预约 */
    @GetMapping("/mine")
    public Result listMine(@RequestParam(required = false) String status) {
        return Result.success(reservationService.listMyReservations(status));
    }

    /** 我收到的预约（卖家） */
    @GetMapping("/received")
    public Result listReceived(@RequestParam(required = false) String status) {
        return Result.success(reservationService.listReceivedReservations(status));
    }

    /** 卖家确认预约，生成待付款订单 */
    @PostMapping("/{id}/confirm")
    public Result confirm(@PathVariable Long id) {
        return Result.success(reservationService.confirm(id));
    }

    /** 卖家拒绝预约 */
    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id, @RequestBody(required = false) ReasonForm form) {
        return Result.success(reservationService.reject(id, form == null ? null : form.getReason()));
    }
}
