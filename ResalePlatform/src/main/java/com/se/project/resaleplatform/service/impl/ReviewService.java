package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.query.ReviewQuery;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Review;
import com.se.project.resaleplatform.entity.ReviewReply;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.OrderInfoMapper;
import com.se.project.resaleplatform.mapper.ReviewMapper;
import com.se.project.resaleplatform.mapper.ReviewReplyMapper;
import com.se.project.resaleplatform.service.IReviewService;
import com.se.project.resaleplatform.utils.OrderStatus;
import com.se.project.resaleplatform.utils.PageConstants;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 评价实现。
 */
@Service
public class ReviewService extends ServiceImpl<ReviewMapper, Review> implements IReviewService {

    private final OrderInfoMapper orderMapper;
    private final ReviewReplyMapper replyMapper;

    public ReviewService(OrderInfoMapper orderMapper, ReviewReplyMapper replyMapper) {
        this.orderMapper = orderMapper;
        this.replyMapper = replyMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createReview(String orderNo, Byte rating, String content, String images) {
        Long userId = UserHolder.requireUserId();
        OrderInfo order = orderMapper.selectOne(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!order.getBuyerId().equals(userId)) {
            throw new BusinessException("只能评价自己的订单");
        }
        if (!OrderStatus.FINISHED.equals(order.getStatus())
                && !OrderStatus.TO_REVIEW.equals(order.getStatus())) {
            throw new BusinessException("只有已完成订单可以评价");
        }
        if (rating == null || rating < 1 || rating > 5) {
            throw new BusinessException("评分必须在 1~5 之间");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("评价内容不能为空");
        }
        if (lambdaQuery().eq(Review::getOrderId, order.getId()).count() > 0) {
            throw new BusinessException("该订单已评价");
        }

        Review review = buildReview(order, userId, rating, content, images);
        save(review);

        order.setStatus(OrderStatus.REVIEWED);
        orderMapper.updateById(order);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reviewId", review.getId());
        return data;
    }

    @Override
    public void appendReview(Long id, String content) {
        Review review = requireReview(id);
        if (!review.getBuyerId().equals(UserHolder.requireUserId())) {
            throw new BusinessException("只能追评自己的评价");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("追评内容不能为空");
        }
        review.setAppendContent(content);
        review.setAppendTime(LocalDateTime.now());
        updateById(review);
    }

    @Override
    public void removeReview(Long id) {
        Review review = getById(id);
        if (review == null) {
            return;
        }
        if (!review.getBuyerId().equals(UserHolder.requireUserId())
                && !Role.ADMIN.equals(UserHolder.getRole())) {
            throw new BusinessException("只能删除自己的评价");
        }
        review.setDeleted(true);
        updateById(review);
    }

    @Override
    public Map<String, Object> replyReview(Long id, String content) {
        Review review = requireReview(id);
        Long userId = UserHolder.requireUserId();
        if (!review.getSellerId().equals(userId)) {
            throw new BusinessException("只能回复自己作为卖家的评价");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("回复内容不能为空");
        }
        if (replyMapper.selectCount(new LambdaQueryWrapper<ReviewReply>()
                .eq(ReviewReply::getReviewId, id)) > 0) {
            throw new BusinessException("该评价已回复");
        }
        ReviewReply reply = new ReviewReply();
        reply.setReviewId(id);
        reply.setSellerId(userId);
        reply.setContent(content);
        replyMapper.insert(reply);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("replyId", reply.getId());
        return data;
    }

    @Override
    public IPage<Map<String, Object>> pageReviews(ReviewQuery query) {
        int page = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1
                ? PageConstants.DEFAULT_PAGE_SIZE
                : Math.min(query.getSize(), PageConstants.MAX_PAGE_SIZE);
        Page<Review> result = page(new Page<>(page, size), new LambdaQueryWrapper<Review>()
                .eq(query.getSellerId() != null, Review::getSellerId, query.getSellerId())
                .eq(Review::getDeleted, false)
                .orderByDesc(Review::getCreateTime));

        Map<Long, List<ReviewReply>> repliesByReview = new LinkedHashMap<>();
        List<Long> reviewIds = new ArrayList<>();
        for (Review review : result.getRecords()) {
            reviewIds.add(review.getId());
        }
        if (!reviewIds.isEmpty()) {
            List<ReviewReply> replies = replyMapper.selectList(new LambdaQueryWrapper<ReviewReply>()
                    .in(ReviewReply::getReviewId, reviewIds));
            for (ReviewReply reply : replies) {
                repliesByReview.computeIfAbsent(reply.getReviewId(), k -> new ArrayList<>()).add(reply);
            }
        }
        return result.convert(review -> buildReviewView(
                review, repliesByReview.getOrDefault(review.getId(), List.of())));
    }

    // ==================== 私有方法 ====================

    private Review requireReview(Long id) {
        Review review = getById(id);
        if (review == null) {
            throw new BusinessException("评价不存在");
        }
        return review;
    }

    private Review buildReview(OrderInfo order, Long buyerId, Byte rating, String content, String images) {
        Review review = new Review();
        review.setOrderId(order.getId());
        review.setBuyerId(buyerId);
        review.setSellerId(order.getSellerId());
        review.setRating(rating);
        review.setContent(content);
        review.setImages(images);
        review.setDeleted(false);
        return review;
    }

    private Map<String, Object> buildReviewView(Review review, List<ReviewReply> replies) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reviewId", review.getId());
        m.put("rating", review.getRating());
        m.put("content", review.getContent());
        m.put("images", review.getImages());
        m.put("appendContent", review.getAppendContent());
        m.put("createTime", review.getCreateTime());

        List<Map<String, Object>> replyViews = new ArrayList<>();
        for (ReviewReply reply : replies) {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("content", reply.getContent());
            rm.put("createTime", reply.getCreateTime());
            replyViews.add(rm);
        }
        m.put("replies", replyViews);
        return m;
    }
}
