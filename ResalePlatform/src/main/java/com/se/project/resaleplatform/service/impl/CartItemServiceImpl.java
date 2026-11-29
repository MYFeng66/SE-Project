package com.se.project.resaleplatform.service.impl;

import com.se.project.resaleplatform.entity.CartItem;
import com.se.project.resaleplatform.mapper.CartItemMapper;
import com.se.project.resaleplatform.service.CartItemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 购物车表 服务实现类
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Service
public class CartItemServiceImpl extends ServiceImpl<CartItemMapper, CartItem> implements CartItemService {

}
