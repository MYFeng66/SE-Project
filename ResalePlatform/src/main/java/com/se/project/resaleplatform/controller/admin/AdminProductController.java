package com.se.project.resaleplatform.controller.admin;

import com.se.project.resaleplatform.dto.form.ReasonForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IProductService;
import org.springframework.web.bind.annotation.*;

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
        return productService.adminList(status);
    }

    /** 审核通过 */
    @PostMapping("/{id}/approve")
    public Result approve(@PathVariable Long id) {
        return productService.approve(id);
    }

    /** 审核驳回，reason 必填 */
    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id, @RequestBody ReasonForm form) {
        return productService.reject(id, form.getReason());
    }

    /** 强制下架 */
    @PostMapping("/{id}/offline")
    public Result offline(@PathVariable Long id) {
        return productService.offline(id);
    }

    /** 删除商品 */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        return productService.delete(id);
    }
}
