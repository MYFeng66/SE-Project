package com.se.project.resaleplatform.mapper;

import com.se.project.resaleplatform.entity.OrderInfo;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * <p>
 * 订单表（uk_buyer_request 承担支付幂等） Mapper 接口
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
public interface OrderInfoMapper extends BaseMapper<OrderInfo> {

}
