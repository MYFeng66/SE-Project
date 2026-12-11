package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.entity.CartItem;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.CartItemMapper;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.service.ICartService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 购物车实现。
 */
@Service
public class CartService extends ServiceImpl<CartItemMapper, CartItem> implements ICartService {

    private final ProductMapper productMapper;

    public CartService(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @Override
    public List<Map<String, Object>> listCartItems() {
        Long buyerId = UserHolder.requireUserId();
        List<CartItem> items = lambdaQuery()
                .eq(CartItem::getBuyerId, buyerId)
                .orderByDesc(CartItem::getCreateTime)
                .list();

        List<Long> productIds = new ArrayList<>();
        for (CartItem item : items) {
            productIds.add(item.getProductId());
        }
        Map<Long, Product> productById = new LinkedHashMap<>();
        if (!productIds.isEmpty()) {
            for (Product product : productMapper.selectByIds(productIds)) {
                productById.put(product.getId(), product);
            }
        }

        List<Map<String, Object>> views = new ArrayList<>();
        for (CartItem item : items) {
            Product product = productById.get(item.getProductId());
            if (product == null) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("cartId", item.getId());
            m.put("productId", product.getId());
            m.put("title", product.getTitle());
            m.put("price", product.getPrice());
            m.put("quantity", item.getQuantity());
            m.put("status", product.getStatus());
            views.add(m);
        }
        return views;
    }

    @Override
    public void addCartItem(Long productId, Integer quantity) {
        Long buyerId = UserHolder.requireUserId();
        Product product = productMapper.selectById(productId);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            throw new BusinessException("商品不存在");
        }
        if (product.getSellerId().equals(buyerId)) {
            throw new BusinessException("不能购买自己发布的商品");
        }

        CartItem exist = byBuyerAndProduct(buyerId, productId);
        if (exist != null) {
            exist.setQuantity(quantity == null ? 1 : quantity);
            updateById(exist);
            return;
        }
        CartItem item = new CartItem();
        item.setBuyerId(buyerId);
        item.setProductId(productId);
        item.setQuantity(quantity == null ? 1 : quantity);
        save(item);
    }

    @Override
    public void updateQuantity(Long id, Integer quantity) {
        CartItem item = requireCartItem(id);
        if (!item.getBuyerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能操作自己的购物车");
        }
        item.setQuantity(quantity == null || quantity < 1 ? 1 : quantity);
        updateById(item);
    }

    @Override
    public void removeCartItem(Long id) {
        CartItem item = getById(id);
        if (item == null) {
            return;
        }
        if (!item.getBuyerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能操作自己的购物车");
        }
        removeById(id);
    }

    // ==================== 私有方法 ====================

    private CartItem requireCartItem(Long id) {
        CartItem item = getById(id);
        if (item == null) {
            throw new BusinessException("购物车项不存在");
        }
        return item;
    }

    private CartItem byBuyerAndProduct(Long buyerId, Long productId) {
        return lambdaQuery()
                .eq(CartItem::getBuyerId, buyerId)
                .eq(CartItem::getProductId, productId)
                .one();
    }
}
