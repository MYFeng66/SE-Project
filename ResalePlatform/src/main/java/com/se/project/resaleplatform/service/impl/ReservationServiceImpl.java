package com.se.project.resaleplatform.service.impl;

import com.se.project.resaleplatform.entity.Reservation;
import com.se.project.resaleplatform.mapper.ReservationMapper;
import com.se.project.resaleplatform.service.ReservationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 预约表（同一商品同一买家只允许一条生效预约） 服务实现类
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Service
public class ReservationServiceImpl extends ServiceImpl<ReservationMapper, Reservation> implements ReservationService {

}
