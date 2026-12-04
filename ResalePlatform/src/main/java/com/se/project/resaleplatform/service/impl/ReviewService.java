package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Review;
import com.se.project.resaleplatform.entity.ReviewReply;
import com.se.project.resaleplatform.mapper.OrderInfoMapper;
import com.se.project.resaleplatform.mapper.ReviewMapper;
import com.se.project.resaleplatform.mapper.ReviewReplyMapper;
import com.se.project.resaleplatform.service.IReviewService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReviewService extends ServiceImpl<ReviewMapper, Review> implements IReviewService {

    private final OrderInfoMapper orderMapper;
    private final ReviewReplyMapper replyMapper;

    public ReviewService(OrderInfoMapper orderMapper, ReviewReplyMapper replyMapper) {
        this.orderMapper = orderMapper;
        this.replyMapper = replyMapper;
    }

    @Override
    public Result create(String orderNo, Byte rating, String content, String images) {
        Long userId = UserHolder.requireUserId();
        OrderInfo order = orderMapper.selectOne(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getOrderNo, orderNo));
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (!order.getBuyerId().equals(userId)) {
            return Result.fail("只能评价自己的订单");
        }
        if (!"FINISHED".equals(order.getStatus()) && !"TO_REVIEW".equals(order.getStatus())) {
            return Result.fail("只有已完成订单可以评价");
        }
        if (rating == null || rating < 1 || rating > 5) {
            return Result.fail("评分必须在 1~5 之间");
        }
        if (!StringUtils.hasText(content)) {
            return Result.fail("评价内容不能为空");
        }
        if (lambdaQuery().eq(Review::getOrderId, order.getId()).count() > 0) {
            return Result.fail("该订单已评价");
        }

        Review review = new Review();
        review.setOrderId(order.getId());
        review.setBuyerId(userId);
        review.setSellerId(order.getSellerId());
        review.setRating(rating);
        review.setContent(content);
        review.setImages(images);
        review.setDeleted(false);
        save(review);

        order.setStatus("REVIEWED");
        orderMapper.updateById(order);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reviewId", review.getId());
        return Result.success(data);
    }

    @Override
    public Result append(Long id, String content) {
        Review review = getById(id);
        if (review == null) {
            return Result.fail("评价不存在");
        }
        if (!review.getBuyerId().equals(UserHolder.requireUserId())) {
            return Result.fail("只能追评自己的评价");
        }
        if (!StringUtils.hasText(content)) {
            return Result.fail("追评内容不能为空");
        }
        review.setAppendContent(content);
        review.setAppendTime(LocalDateTime.now());
        updateById(review);
        return Result.success();
    }

    @Override
    public Result delete(Long id) {
        Review review = getById(id);
        if (review == null) {
            return Result.success();
        }
        if (!review.getBuyerId().equals(UserHolder.requireUserId())
                && !"ADMIN".equals(UserHolder.getRole())) {
            return Result.fail("只能删除自己的评价");
        }
        review.setDeleted(true);
        updateById(review);
        return Result.success();
    }

    @Override
    public Result reply(Long id, String content) {
        Review review = getById(id);
        if (review == null) {
            return Result.fail("评价不存在");
        }
        Long userId = UserHolder.requireUserId();
        if (!review.getSellerId().equals(userId)) {
            return Result.fail("只能回复自己作为卖家的评价");
        }
        if (!StringUtils.hasText(content)) {
            return Result.fail("回复内容不能为空");
        }
        if (replyMapper.selectCount(new LambdaQueryWrapper<ReviewReply>()
                .eq(ReviewReply::getReviewId, id)) > 0) {
            return Result.fail("该评价已回复");
        }
        ReviewReply reply = new ReviewReply();
        reply.setReviewId(id);
        reply.setSellerId(userId);
        reply.setContent(content);
        replyMapper.insert(reply);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("replyId", reply.getId());
        return Result.success(data);
    }

    @Override
    public Result listBySeller(Long sellerId, Integer page, Integer size) {
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 20 : Math.min(size, 50);
        Page<Review> result = page(new Page<>(p, s), new LambdaQueryWrapper<Review>()
                .eq(sellerId != null, Review::getSellerId, sellerId)
                .eq(Review::getDeleted, false)
                .orderByDesc(Review::getCreateTime));

        List<Map<String, Object>> list = new ArrayList<>();
        for (Review r : result.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reviewId", r.getId());
            m.put("rating", r.getRating());
            m.put("content", r.getContent());
            m.put("images", r.getImages());
            m.put("appendContent", r.getAppendContent());
            m.put("createTime", r.getCreateTime());
            List<ReviewReply> replies = replyMapper.selectList(new LambdaQueryWrapper<ReviewReply>()
                    .eq(ReviewReply::getReviewId, r.getId()));
            List<Map<String, Object>> replyViews = new ArrayList<>();
            for (ReviewReply rp : replies) {
                Map<String, Object> rm = new LinkedHashMap<>();
                rm.put("content", rp.getContent());
                rm.put("createTime", rp.getCreateTime());
                replyViews.add(rm);
            }
            m.put("replies", replyViews);
            list.add(m);
        }
        return Result.success(list, result.getTotal());
    }

}
