package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IReservationService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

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
    public Result create(@RequestBody Map<String, Long> body) {
        return reservationService.create(body.get("productId"));
    }

    /** 买家取消预约 */
    @DeleteMapping("/{id}")
    public Result cancel(@PathVariable Long id) {
        return reservationService.cancel(id);
    }

    /** 我发起的预约 */
    @GetMapping("/mine")
    public Result mine(@RequestParam(required = false) String status) {
        return reservationService.mine(status);
    }

    /** 我收到的预约（卖家） */
    @GetMapping("/received")
    public Result received(@RequestParam(required = false) String status) {
        return reservationService.received(status);
    }

    /** 卖家确认预约，生成待付款订单 */
    @PostMapping("/{id}/confirm")
    public Result confirm(@PathVariable Long id) {
        return reservationService.confirm(id);
    }

    /** 卖家拒绝预约 */
    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        return reservationService.reject(id, body == null ? null : body.get("reason"));
    }
}
