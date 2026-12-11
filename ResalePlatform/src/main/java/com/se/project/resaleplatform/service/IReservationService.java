package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.entity.Reservation;

import java.util.List;
import java.util.Map;

/** 预约（M3） */
public interface IReservationService extends IService<Reservation> {

    /** 买家预约商品，同一商品不可重复预约 */
    Map<String, Object> createReservation(Long productId);

    /** 买家取消自己的等待中预约 */
    Map<String, Object> cancel(Long id);

    /** 我发出的预约，可按状态筛选 */
    List<Map<String, Object>> listMyReservations(String status);

    /** 我收到的预约（卖家视角），可按状态筛选 */
    List<Map<String, Object>> listReceivedReservations(String status);

    /** 卖家确认预约，生成待付款订单 */
    Map<String, Object> confirm(Long id);

    /** 卖家拒绝预约 */
    Map<String, Object> reject(Long id, String reason);
}
