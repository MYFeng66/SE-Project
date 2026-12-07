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

    /** 商品列表（首页/搜索）：仅已发布，支持筛选、排序、分页 */
    Result list(String keyword, String category, BigDecimal minPrice, BigDecimal maxPrice,
                String sort, Integer page, Integer size);

    /** 商品详情，浏览量 +1 */
    Result detail(Long id);

    /** 发布商品（保存为草稿） */
    Result create(ProductForm form);

    /** 编辑商品，已发布商品会回到待审核 */
    Result update(Long id, ProductForm form);

    /** 删除商品（逻辑删除） */
    Result delete(Long id);

    /** 提交审核 */
    Result submit(Long id);

    /** 标记售罄 */
    Result soldOut(Long id);

    /** 下架（卖家或管理员），连带关闭预约、取消未付款订单 */
    Result offline(Long id);

    /** 重新上架，回到待审核 */
    Result reOnline(Long id);

    /** 我的商品，可按状态筛选 */
    Result myProducts(String status);

    /** 我的收藏 */
    Result myFavoriteProducts();

    /** 添加收藏 */
    Result addFavorite(Long productId);

    /** 删除收藏 */
    Result deleteFavorite(Long productId);

    // ---------- 管理员 ----------
    /** 待审核 / 指定状态的商品 */
    Result adminList(String status);

    /** 审核通过 */
    Result approve(Long id);

    /** 审核驳回，reason 必填 */
    Result reject(Long id, String reason);

    /** 卖家主页商品列表 */
    Result sellerProducts(Long sellerId);
}
