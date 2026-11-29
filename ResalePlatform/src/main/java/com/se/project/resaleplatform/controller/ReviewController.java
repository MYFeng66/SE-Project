package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IReviewService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 评价（M5） */
@RestController
@RequestMapping("/reviews")
public class ReviewController {

    private final IReviewService reviewService;

    public ReviewController(IReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /** 提交评价 */
    @PostMapping
    public Result create(@RequestBody Map<String, Object> body) {
        Byte rating = body.get("rating") == null ? null
                : Byte.valueOf(body.get("rating").toString());
        return reviewService.create((String) body.get("orderNo"), rating,
                (String) body.get("content"), (String) body.get("images"));
    }

    /** 追评 */
    @PostMapping("/{id}/append")
    public Result append(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return reviewService.append(id, body.get("content"));
    }

    /** 删除评价（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        return reviewService.delete(id);
    }

    /** 卖家回评 */
    @PostMapping("/{id}/reply")
    public Result reply(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return reviewService.reply(id, body.get("content"));
    }

    /** 某个卖家的评价列表 */
    @GetMapping
    public Result list(@RequestParam(required = false) Long sellerId,
                       @RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        return reviewService.listBySeller(sellerId, page, size);
    }
}
