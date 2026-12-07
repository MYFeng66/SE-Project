package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Review;

/** 评价（M5） */
public interface IReviewService extends IService<Review> {

    /** 买家评价已完成订单（1~5 分，每单一次） */
    Result create(String orderNo, Byte rating, String content, String images);

    /** 买家追评 */
    Result append(Long id, String content);

    /** 删除评价（逻辑删除，买家或管理员） */
    Result delete(Long id);

    /** 卖家回复评价（每条一次） */
    Result reply(Long id, String content);

    /** 某卖家的评价列表（含回复），分页返回 */
    Result listBySeller(Long sellerId, Integer page, Integer size);
}
