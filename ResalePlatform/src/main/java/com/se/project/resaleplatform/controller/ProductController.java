package com.se.project.resaleplatform.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.dto.form.ProductForm;
import com.se.project.resaleplatform.dto.query.ProductQuery;
import com.se.project.resaleplatform.service.IProductService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 商品（M2）卖家与公开接口 */
@RestController
@RequestMapping("/products")
public class ProductController {

    private final IProductService productService;

    public ProductController(IProductService productService) {
        this.productService = productService;
    }

    /** 首页列表与搜索 */
    @GetMapping
    public Result list(ProductQuery query) {
        IPage<Map<String, Object>> pageResult = productService.pageProducts(query);
        return Result.success(pageResult.getRecords(), pageResult.getTotal());
    }

    /** 商品详情 */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        return Result.success(productService.getProductDetail(id));
    }

    /** 发布商品（保存为草稿） */
    @PostMapping("/release")
    public Result create(@RequestBody ProductForm form) {
        return Result.success(productService.createProduct(form));
    }

    /** 编辑商品，已发布的商品会回到待审核 */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody ProductForm form) {
        return Result.success(productService.updateProduct(id, form));
    }

    /** 删除商品（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        productService.removeProduct(id);
        return Result.success();
    }

    /** 提交审核 */
    @PostMapping("/{id}/submit")
    public Result submit(@PathVariable Long id) {
        return Result.success(productService.submit(id));
    }

    /** 标记售罄 */
    @PostMapping("/{id}/soldout")
    public Result soldOut(@PathVariable Long id) {
        return Result.success(productService.soldOut(id));
    }

    /** 下架（卖家或管理员），会连带关闭预约、取消待付款订单 */
    @PostMapping("/{id}/offline")
    public Result offline(@PathVariable Long id) {
        return Result.success(productService.offline(id));
    }

    /** 重新上架，回到待审核 */
    @PostMapping("/{id}/reonline")
    public Result reOnline(@PathVariable Long id) {
        return Result.success(productService.reOnline(id));
    }

    /** 我的商品 */
    @GetMapping("/mine")
    public Result listMine(@RequestParam(required = false) String status) {
        return Result.success(productService.listMyProducts(status));
    }

    /** 查询我的收藏 */
    @GetMapping("/favorite")
    public Result listFavorites() {
        return Result.success(productService.listFavoriteProducts());
    }

    /** 切换收藏 */
    @PostMapping("/favorite/{productId}")
    public Result toggleFavorite(@PathVariable Long productId) {
        productService.toggleFavorite(productId);
        return Result.success();
    }

    /** 卖家主页商品列表 */
    @GetMapping("/seller/{sellerId}")
    public Result listSellerProducts(@PathVariable Long sellerId) {
        return Result.success(productService.listSellerProducts(sellerId));
    }
}
