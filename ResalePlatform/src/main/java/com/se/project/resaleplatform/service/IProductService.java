package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.form.ProductForm;
import com.se.project.resaleplatform.dto.query.ProductQuery;
import com.se.project.resaleplatform.entity.Product;

import java.util.List;
import java.util.Map;

/**
 * 商品（M2）：卖家侧的增删改与状态流转、管理员侧的审核。
 */
public interface IProductService extends IService<Product> {

    /** 商品列表（首页/搜索）：仅已发布，支持筛选、排序、分页 */
    IPage<Map<String, Object>> pageProducts(ProductQuery query);

    /** 商品详情，浏览量 +1 */
    Map<String, Object> getProductDetail(Long id);

    /** 发布商品（保存为草稿） */
    Map<String, Object> createProduct(ProductForm form);

    /** 编辑商品，已发布商品会回到待审核 */
    Map<String, Object> updateProduct(Long id, ProductForm form);

    /** 删除商品（逻辑删除） */
    void removeProduct(Long id);

    /** 提交审核 */
    Map<String, Object> submit(Long id);

    /** 标记售罄 */
    Map<String, Object> soldOut(Long id);

    /** 下架（卖家或管理员），连带关闭预约、取消未付款订单 */
    Map<String, Object> offline(Long id);

    /** 重新上架，回到待审核 */
    Map<String, Object> reOnline(Long id);

    /** 我的商品，可按状态筛选 */
    List<Map<String, Object>> listMyProducts(String status);

    /** 我的收藏 */
    List<Map<String, Object>> listFavoriteProducts();

    /** 切换收藏状态 */
    void toggleFavorite(Long productId);

    // ---------- 管理员 ----------
    /** 待审核 / 指定状态的商品 */
    List<Map<String, Object>> listProductsForAudit(String status);

    /** 审核通过 */
    Map<String, Object> approve(Long id);

    /** 审核驳回，reason 必填 */
    Map<String, Object> reject(Long id, String reason);

    /** 卖家主页商品列表 */
    List<Map<String, Object>> listSellerProducts(Long sellerId);
}
