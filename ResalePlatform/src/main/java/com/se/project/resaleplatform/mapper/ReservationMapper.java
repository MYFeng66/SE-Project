package com.se.project.resaleplatform.mapper;

import com.se.project.resaleplatform.entity.Reservation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * <p>
 * 预约表（同一商品同一买家只允许一条生效预约） Mapper 接口
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
public interface ReservationMapper extends BaseMapper<Reservation> {

}
