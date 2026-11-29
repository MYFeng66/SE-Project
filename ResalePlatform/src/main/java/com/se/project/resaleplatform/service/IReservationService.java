package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Reservation;

/** 预约（M3） */
public interface IReservationService extends IService<Reservation> {

    Result create(Long productId);

    Result cancel(Long id);

    Result mine(String status);

    Result received(String status);

    Result confirm(Long id);

    Result reject(Long id, String reason);
}
