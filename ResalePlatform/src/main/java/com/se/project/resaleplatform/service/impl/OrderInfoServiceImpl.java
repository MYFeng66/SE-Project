package com.se.project.resaleplatform.service.impl;

import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.mapper.OrderInfoMapper;
import com.se.project.resaleplatform.service.OrderInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 订单表（uk_buyer_request 承担支付幂等） 服务实现类
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Service
public class OrderInfoServiceImpl extends ServiceImpl<OrderInfoMapper, OrderInfo> implements OrderInfoService {

}
