package com.se.project.resaleplatform.service;

import com.se.project.resaleplatform.entity.Reservation;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 预约表（同一商品同一买家只允许一条生效预约） 服务类
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
public interface ReservationService extends IService<Reservation> {

}
