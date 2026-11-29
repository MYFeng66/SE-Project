package com.se.project.resaleplatform.service.impl;

import com.se.project.resaleplatform.entity.Payment;
import com.se.project.resaleplatform.mapper.PaymentMapper;
import com.se.project.resaleplatform.service.PaymentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 支付记录表（模拟支付） 服务实现类
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Service
public class PaymentServiceImpl extends ServiceImpl<PaymentMapper, Payment> implements PaymentService {

}
