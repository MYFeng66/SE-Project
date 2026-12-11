package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.se.project.resaleplatform.dto.query.AdminLogQuery;
import com.se.project.resaleplatform.entity.OperationLog;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.Report;
import com.se.project.resaleplatform.entity.Reservation;
import com.se.project.resaleplatform.entity.Review;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.mapper.OperationLogMapper;
import com.se.project.resaleplatform.mapper.OrderInfoMapper;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.mapper.ReportMapper;
import com.se.project.resaleplatform.mapper.ReservationMapper;
import com.se.project.resaleplatform.mapper.ReviewMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IStatsService;
import com.se.project.resaleplatform.utils.OrderStatus;
import com.se.project.resaleplatform.utils.PageConstants;
import com.se.project.resaleplatform.utils.ProductStatus;
import com.se.project.resaleplatform.utils.ReportStatus;
import com.se.project.resaleplatform.utils.ReservationStatus;
import com.se.project.resaleplatform.utils.UserHolder;
import com.se.project.resaleplatform.utils.UserStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计与操作日志实现。
 */
@Service
public class StatsService implements IStatsService {

    private final ProductMapper productMapper;
    private final ReservationMapper reservationMapper;
    private final OrderInfoMapper orderMapper;
    private final ReviewMapper reviewMapper;
    private final UserMapper userMapper;
    private final ReportMapper reportMapper;
    private final OperationLogMapper logMapper;

    public StatsService(ProductMapper productMapper, ReservationMapper reservationMapper,
                        OrderInfoMapper orderMapper, ReviewMapper reviewMapper, UserMapper userMapper,
                        ReportMapper reportMapper, OperationLogMapper logMapper) {
        this.productMapper = productMapper;
        this.reservationMapper = reservationMapper;
        this.orderMapper = orderMapper;
        this.reviewMapper = reviewMapper;
        this.userMapper = userMapper;
        this.reportMapper = reportMapper;
        this.logMapper = logMapper;
    }

    @Override
    public Map<String, Object> sellerStats() {
        Long userId = UserHolder.requireUserId();

        List<Long> productIds = new ArrayList<>();
        for (Product product : productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, userId).eq(Product::getDeleted, false))) {
            productIds.add(product.getId());
        }

        long onSale = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, userId).eq(Product::getStatus, ProductStatus.PUBLISHED));
        long reservations = productIds.isEmpty() ? 0
                : reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .in(Reservation::getProductId, productIds).eq(Reservation::getStatus, ReservationStatus.WAITING));
        long toShip = orderMapper.selectCount(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getSellerId, userId).eq(OrderInfo::getStatus, OrderStatus.PAID));
        long finished = orderMapper.selectCount(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getSellerId, userId)
                .in(OrderInfo::getStatus, OrderStatus.FINISHED, OrderStatus.REVIEWED));

        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getSellerId, userId).eq(Review::getDeleted, false));
        BigDecimal avg = BigDecimal.ZERO;
        if (!reviews.isEmpty()) {
            int sum = 0;
            for (Review review : reviews) {
                sum += review.getRating() == null ? 0 : review.getRating();
            }
            avg = BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(reviews.size()), 1, RoundingMode.HALF_UP);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("onSale", onSale);
        data.put("reservations", reservations);
        data.put("toShip", toShip);
        data.put("finished", finished);
        data.put("avgRating", avg);
        return data;
    }

    @Override
    public Map<String, Object> adminStats() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pendingProducts", productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, ProductStatus.PENDING)));
        data.put("rejected", productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .isNotNull(Product::getRejectReason)));
        data.put("reportsHandled", reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getStatus, ReportStatus.HANDLED)));
        data.put("bannedUsers", userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getAccountStatus, UserStatus.BANNED)));
        return data;
    }

    @Override
    public IPage<Map<String, Object>> pageLogs(AdminLogQuery query) {
        Long operatorId = query.getOperatorId();
        String type = query.getType();
        int page = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1
                ? PageConstants.DEFAULT_PAGE_SIZE
                : Math.min(query.getSize(), PageConstants.MAX_PAGE_SIZE);
        LambdaQueryWrapper<OperationLog> qw = new LambdaQueryWrapper<OperationLog>()
                .eq(operatorId != null, OperationLog::getOperatorId, operatorId)
                .eq(StringUtils.hasText(type), OperationLog::getOperateType, type)
                .orderByDesc(OperationLog::getOperateTime);
        return logMapper.selectPage(new Page<>(page, size), qw).convert(this::buildLogView);
    }

    // ==================== 私有方法 ====================

    private Map<String, Object> buildLogView(OperationLog log) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("operatorId", log.getOperatorId());
        m.put("operatorRole", log.getOperatorRole());
        m.put("operateType", log.getOperateType());
        m.put("targetId", log.getTargetId());
        m.put("result", log.getResult());
        m.put("operateTime", log.getOperateTime());
        return m;
    }
}
