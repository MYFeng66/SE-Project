package com.se.project.resaleplatform.controller.admin;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.dto.form.ReasonForm;
import com.se.project.resaleplatform.service.IProductService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理端：商品审核与强制下架 */
@RestController
@RequestMapping("/admin/products")
public class AdminProductController {

    private final IProductService productService;

    public AdminProductController(IProductService productService) {
        this.productService = productService;
    }

    /** 待审核 / 指定状态的商品 */
    @GetMapping
    public Result list(@RequestParam(required = false) String status) {
        return Result.success(productService.listProductsForAudit(status));
    }

    /** 审核通过 */
    @PostMapping("/{id}/approve")
    public Result approve(@PathVariable Long id) {
        return Result.success(productService.approve(id));
    }

    /** 审核驳回，reason 必填 */
    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id, @RequestBody ReasonForm form) {
        return Result.success(productService.reject(id, form.getReason()));
    }

    /** 强制下架 */
    @PostMapping("/{id}/offline")
    public Result offline(@PathVariable Long id) {
        return Result.success(productService.offline(id));
    }

    /** 删除商品 */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        productService.removeProduct(id);
        return Result.success();
    }
}
