package com.se.project.resaleplatform.service.impl;

import com.se.project.resaleplatform.entity.OrderItem;
import com.se.project.resaleplatform.mapper.OrderItemMapper;
import com.se.project.resaleplatform.service.OrderItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 订单明细表（存下单时快照） 服务实现类
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Service
public class OrderItemServiceImpl extends ServiceImpl<OrderItemMapper, OrderItem> implements OrderItemService {

}
