package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.CartItem;

/** 购物车（M4） */
public interface ICartService extends IService<CartItem> {

    /** 我的购物车列表 */
    Result listCart();

    /** 加入购物车，已存在则更新数量 */
    Result add(Long productId, Integer quantity);

    /** 修改购物车项数量 */
    Result updateQuantity(Long id, Integer quantity);

    /** 移除购物车项 */
    Result remove(Long id);
}
