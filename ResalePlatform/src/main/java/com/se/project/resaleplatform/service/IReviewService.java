package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.query.ReviewQuery;
import com.se.project.resaleplatform.entity.Review;

import java.util.Map;

/** 评价（M5） */
public interface IReviewService extends IService<Review> {

    /** 买家评价已完成订单（1~5 分，每单一次） */
    Map<String, Object> createReview(String orderNo, Byte rating, String content, String images);

    /** 买家追评 */
    void appendReview(Long id, String content);

    /** 删除评价（逻辑删除，买家或管理员） */
    void removeReview(Long id);

    /** 卖家回复评价（每条一次） */
    Map<String, Object> replyReview(Long id, String content);

    /** 某卖家的评价列表（含回复），分页返回 */
    IPage<Map<String, Object>> pageReviews(ReviewQuery query);
}
