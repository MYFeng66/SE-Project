package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Reservation;

/** 预约（M3） */
public interface IReservationService extends IService<Reservation> {

    /** 买家预约商品，同一商品不可重复预约 */
    Result create(Long productId);

    /** 买家取消自己的等待中预约 */
    Result cancel(Long id);

    /** 我发出的预约，可按状态筛选 */
    Result mine(String status);

    /** 我收到的预约（卖家视角），可按状态筛选 */
    Result received(String status);

    /** 卖家确认预约，生成待付款订单 */
    Result confirm(Long id);

    /** 卖家拒绝预约 */
    Result reject(Long id, String reason);
}
