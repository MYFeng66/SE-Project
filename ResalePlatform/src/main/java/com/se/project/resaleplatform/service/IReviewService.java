package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Review;

/** 评价（M5） */
public interface IReviewService extends IService<Review> {

    Result create(String orderNo, Byte rating, String content, String images);

    Result append(Long id, String content);

    Result delete(Long id);

    Result reply(Long id, String content);

    Result listBySeller(Long sellerId, Integer page, Integer size);

}
