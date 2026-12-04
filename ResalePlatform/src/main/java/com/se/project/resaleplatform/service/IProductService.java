package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.ProductForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Product;

import java.math.BigDecimal;

/**
 * 商品（M2）：卖家侧的增删改与状态流转、管理员侧的审核。
 */
public interface IProductService extends IService<Product> {

    Result list(String keyword, String category, BigDecimal minPrice, BigDecimal maxPrice,
                String sort, Integer page, Integer size);

    Result detail(Long id);

    Result create(ProductForm form);

    Result update(Long id, ProductForm form);

    Result delete(Long id);

    Result submit(Long id);

    Result soldOut(Long id);

    Result offline(Long id);

    Result reOnline(Long id);

    Result myProducts(String status);


    Result myFavoriteProducts();

    Result addFavorite(Long productId);

    Result deleteFavorite(Long productId);

    // ---------- 管理员 ----------
    Result adminList(String status);

    Result approve(Long id);

    Result reject(Long id, String reason);

    Result sellerProducts(Long sellerId);

}
