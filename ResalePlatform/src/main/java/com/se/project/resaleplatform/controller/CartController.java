package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.ICartService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 购物车（M4） */
@RestController
@RequestMapping("/cart")
public class CartController {

    private final ICartService cartService;

    public CartController(ICartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public Result list() {
        return cartService.listCart();
    }

    @PostMapping
    public Result add(@RequestBody Map<String, Integer> body) {
        Integer qty = body.get("quantity");
        Integer productId = body.get("productId");
        return cartService.add(productId == null ? null : productId.longValue(), qty);
    }

    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        return cartService.updateQuantity(id, body.get("quantity"));
    }

    @DeleteMapping("/{id}")
    public Result remove(@PathVariable Long id) {
        return cartService.remove(id);
    }
}
