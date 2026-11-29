package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.ProductForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IProductService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/** 商品（M2）卖家与公开接口 */
@RestController
public class ProductController {

    private final IProductService productService;

    public ProductController(IProductService productService) {
        this.productService = productService;
    }

    /** 首页列表与搜索 */
    @GetMapping("/products")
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
    @GetMapping("/products/{id}")
    public Result detail(@PathVariable Long id) {
        return productService.detail(id);
    }

    /** 发布商品（保存为草稿） */
    @PostMapping("/products")
    public Result create(@RequestBody ProductForm form) {
        return productService.create(form);
    }

    /** 编辑商品，已发布的商品会回到待审核 */
    @PutMapping("/products/{id}")
    public Result update(@PathVariable Long id, @RequestBody ProductForm form) {
        return productService.update(id, form);
    }

    /** 删除商品（逻辑删除） */
    @DeleteMapping("/products/{id}")
    public Result delete(@PathVariable Long id) {
        return productService.delete(id);
    }

    /** 提交审核 */
    @PostMapping("/products/{id}/submit")
    public Result submit(@PathVariable Long id) {
        return productService.submit(id);
    }

    /** 标记售罄 */
    @PostMapping("/products/{id}/soldout")
    public Result soldOut(@PathVariable Long id) {
        return productService.soldOut(id);
    }

    /** 下架（卖家或管理员），会连带关闭预约、取消待付款订单 */
    @PostMapping("/products/{id}/offline")
    public Result offline(@PathVariable Long id) {
        return productService.offline(id);
    }

    /** 重新上架，回到待审核 */
    @PostMapping("/products/{id}/reonline")
    public Result reonline(@PathVariable Long id) {
        return productService.reonline(id);
    }

    /** 我的商品 */
    @GetMapping("/my/products")
    public Result myProducts(@RequestParam(required = false) String status) {
        return productService.myProducts(status);
    }
}
