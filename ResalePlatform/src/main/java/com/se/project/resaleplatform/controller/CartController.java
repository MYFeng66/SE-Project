package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.CartItemForm;
import com.se.project.resaleplatform.dto.form.QuantityForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.ICartService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 购物车（M4） */
@RestController
@RequestMapping("/cart")
public class CartController {

    private final ICartService cartService;

    public CartController(ICartService cartService) {
        this.cartService = cartService;
    }

    /** 我的购物车 */
    @GetMapping
    public Result list() {
        return Result.success(cartService.listCartItems());
    }

    /** 加入购物车（已存在则更新数量） */
    @PostMapping
    public Result create(@RequestBody CartItemForm form) {
        cartService.addCartItem(form.getProductId(), form.getQuantity());
        return Result.success();
    }

    /** 修改购物车项数量 */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody QuantityForm form) {
        cartService.updateQuantity(id, form.getQuantity());
        return Result.success();
    }

    /** 移除购物车项 */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        cartService.removeCartItem(id);
        return Result.success();
    }
}
