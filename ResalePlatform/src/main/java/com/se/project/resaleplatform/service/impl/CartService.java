package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.CartItem;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.mapper.CartItemMapper;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.service.ICartService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CartService extends ServiceImpl<CartItemMapper, CartItem> implements ICartService {

    private final ProductMapper productMapper;

    public CartService(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @Override
    public Result listCart() {
        Long buyerId = UserHolder.requireUserId();
        List<CartItem> items = lambdaQuery()
                .eq(CartItem::getBuyerId, buyerId)
                .orderByDesc(CartItem::getCreateTime)
                .list();
        List<Map<String, Object>> views = new ArrayList<>();
        for (CartItem item : items) {
            Product p = productMapper.selectById(item.getProductId());
            if (p == null || Boolean.TRUE.equals(p.getDeleted())) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("cartId", item.getId());
            m.put("productId", p.getId());
            m.put("title", p.getTitle());
            m.put("price", p.getPrice());
            m.put("quantity", item.getQuantity());
            m.put("status", p.getStatus());
            views.add(m);
        }
        return Result.success(views);
    }

    @Override
    public Result add(Long productId, Integer quantity) {
        Long buyerId = UserHolder.requireUserId();
        Product p = productMapper.selectById(productId);
        if (p == null || Boolean.TRUE.equals(p.getDeleted())) {
            return Result.fail("商品不存在");
        }
        if (p.getSellerId().equals(buyerId)) {
            return Result.fail("不能购买自己发布的商品");
        }
        CartItem exist = lambdaQuery()
                .eq(CartItem::getBuyerId, buyerId)
                .eq(CartItem::getProductId, productId)
                .one();
        if (exist != null) {
            exist.setQuantity(quantity == null ? 1 : quantity);
            updateById(exist);
            return Result.success();
        }
        CartItem item = new CartItem();
        item.setBuyerId(buyerId);
        item.setProductId(productId);
        item.setQuantity(quantity == null ? 1 : quantity);
        save(item);
        return Result.success();
    }

    @Override
    public Result updateQuantity(Long id, Integer quantity) {
        CartItem item = getById(id);
        if (item == null) {
            return Result.fail("购物车项不存在");
        }
        if (!item.getBuyerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能操作自己的购物车");
        }
        item.setQuantity(quantity == null || quantity < 1 ? 1 : quantity);
        updateById(item);
        return Result.success();
    }

    @Override
    public Result remove(Long id) {
        CartItem item = getById(id);
        if (item == null) {
            return Result.success();
        }
        if (!item.getBuyerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能操作自己的购物车");
        }
        removeById(id);
        return Result.success();
    }
}
