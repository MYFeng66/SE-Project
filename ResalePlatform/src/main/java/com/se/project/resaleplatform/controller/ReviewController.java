package com.se.project.resaleplatform.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.se.project.resaleplatform.dto.form.ContentForm;
import com.se.project.resaleplatform.dto.form.ReviewCreateForm;
import com.se.project.resaleplatform.dto.query.ReviewQuery;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IReviewService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public Result create(@RequestBody ReviewCreateForm form) {
        return Result.success(reviewService.createReview(form.getOrderNo(), form.getRating(),
                form.getContent(), form.getImages()));
    }

    /** 追评 */
    @PostMapping("/{id}/append")
    public Result append(@PathVariable Long id, @RequestBody ContentForm form) {
        reviewService.appendReview(id, form.getContent());
        return Result.success();
    }

    /** 删除评价（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        reviewService.removeReview(id);
        return Result.success();
    }

    /** 卖家回评 */
    @PostMapping("/{id}/reply")
    public Result reply(@PathVariable Long id, @RequestBody ContentForm form) {
        return Result.success(reviewService.replyReview(id, form.getContent()));
    }

    /** 某个卖家的评价列表 */
    @GetMapping
    public Result list(ReviewQuery query) {
        IPage<Map<String, Object>> pageResult = reviewService.pageReviews(query);
        return Result.success(pageResult.getRecords(), pageResult.getTotal());
    }
}
