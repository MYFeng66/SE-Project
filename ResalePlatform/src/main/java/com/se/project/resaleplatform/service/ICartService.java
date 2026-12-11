package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.entity.CartItem;

import java.util.List;
import java.util.Map;

/** 购物车（M4） */
public interface ICartService extends IService<CartItem> {

    /** 我的购物车列表 */
    List<Map<String, Object>> listCartItems();

    /** 加入购物车，已存在则更新数量 */
    void addCartItem(Long productId, Integer quantity);

    /** 修改购物车项数量 */
    void updateQuantity(Long id, Integer quantity);

    /** 移除购物车项 */
    void removeCartItem(Long id);
}
