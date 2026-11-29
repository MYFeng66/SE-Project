package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.CartItem;

/** 购物车（M4） */
public interface ICartService extends IService<CartItem> {

    Result listCart();

    Result add(Long productId, Integer quantity);

    Result updateQuantity(Long id, Integer quantity);

    Result remove(Long id);
}
