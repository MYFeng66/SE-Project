package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.ProductForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IProductService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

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
    public Result list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String category,
                       @RequestParam(required = false) BigDecimal minPrice,
                       @RequestParam(required = false) BigDecimal maxPrice,
                       @RequestParam(required = false) String sort,
                       @RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        return productService.list(keyword, category, minPrice, maxPrice, sort, page, size);
    }


    /** 商品详情 */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        return productService.detail(id);
    }

    /** 发布商品（保存为草稿） */
    @PostMapping("/release")
    public Result create(@RequestBody ProductForm form) {
        return productService.create(form);
    }

    /** 编辑商品，已发布的商品会回到待审核 */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody ProductForm form) {
        return productService.update(id, form);
    }

    /** 删除商品（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        return productService.delete(id);
    }

    /** 提交审核 */
    @PostMapping("/{id}/submit")
    public Result submit(@PathVariable Long id) {
        return productService.submit(id);
    }

    /** 标记售罄 */
    @PostMapping("/{id}/soldout")
    public Result soldOut(@PathVariable Long id) {
        return productService.soldOut(id);
    }

    /** 下架（卖家或管理员），会连带关闭预约、取消待付款订单 */
    @PostMapping("/{id}/offline")
    public Result offline(@PathVariable Long id) {
        return productService.offline(id);
    }

    /** 重新上架，回到待审核 */
    @PostMapping("/{id}/reonline")
    public Result reOnline(@PathVariable Long id) {
        return productService.reOnline(id);
    }

    /** 我的商品 */
    @GetMapping("/mine")
    public Result myProducts(@RequestParam(required = false) String status) {
        return productService.myProducts(status);
    }

    /** 查询我的收藏 */
    @GetMapping("/favorite")
    public Result myFavorites() {
        return productService.myFavoriteProducts();
    }

    /** 添加收藏*/
    @PostMapping("/favorite/{productId}")
    public Result addFavorite(@PathVariable Long productId) {
        return productService.addFavorite(productId);
    }

    /** 删除收藏*/
    @DeleteMapping("/favorite/{productId}")
    public Result deleteFavorite(@PathVariable Long productId) {
        return productService.deleteFavorite(productId);
    }

    /** 卖家主页商品列表 */
    @GetMapping("/seller/{sellerId}")
    public Result sellerProducts(@PathVariable Long sellerId) {
        return productService.sellerProducts(sellerId);
    }


}
