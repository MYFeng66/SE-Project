package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.CartItemForm;
import com.se.project.resaleplatform.dto.form.QuantityForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.ICartService;
import org.springframework.web.bind.annotation.*;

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
        return cartService.listCart();
    }

    /** 加入购物车（已存在则更新数量） */
    @PostMapping
    public Result add(@RequestBody CartItemForm form) {
        return cartService.add(form.getProductId(), form.getQuantity());
    }

    /** 修改购物车项数量 */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody QuantityForm form) {
        return cartService.updateQuantity(id, form.getQuantity());
    }

    /** 移除购物车项 */
    @DeleteMapping("/{id}")
    public Result remove(@PathVariable Long id) {
        return cartService.remove(id);
    }
}
