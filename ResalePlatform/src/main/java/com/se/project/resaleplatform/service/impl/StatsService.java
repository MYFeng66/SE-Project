package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.se.project.resaleplatform.dto.query.AdminLogQuery;
import com.se.project.resaleplatform.dto.Result;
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
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    public Result sellerStats() {
        Long userId = UserHolder.requireUserId();

        List<Long> productIds = new ArrayList<>();
        for (Product p : productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, userId).eq(Product::getDeleted, false))) {
            productIds.add(p.getId());
        }

        long onSale = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getSellerId, userId).eq(Product::getStatus, "PUBLISHED"));
        long reservations = productIds.isEmpty() ? 0
                : reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .in(Reservation::getProductId, productIds).eq(Reservation::getStatus, "WAITING"));
        long toShip = orderMapper.selectCount(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getSellerId, userId).eq(OrderInfo::getStatus, "PAID"));
        long finished = orderMapper.selectCount(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getSellerId, userId).in(OrderInfo::getStatus, "FINISHED", "REVIEWED"));
        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getSellerId, userId).eq(Review::getDeleted, false));
        BigDecimal avg = BigDecimal.ZERO;
        if (!reviews.isEmpty()) {
            int sum = 0;
            for (Review r : reviews) {
                sum += r.getRating() == null ? 0 : r.getRating();
            }
            avg = BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(reviews.size()), 1, RoundingMode.HALF_UP);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("onSale", onSale);
        data.put("reservations", reservations);
        data.put("toShip", toShip);
        data.put("finished", finished);
        data.put("avgRating", avg);
        return Result.success(data);
    }

    @Override
    public Result adminStats() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pendingProducts", productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, "PENDING")));
        data.put("rejected", productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .isNotNull(Product::getRejectReason)));
        data.put("reportsHandled", reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getStatus, "HANDLED")));
        data.put("bannedUsers", userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getAccountStatus, "BANNED")));
        return Result.success(data);
    }

    @Override
    public Result logs(AdminLogQuery query) {
        Long operatorId = query.getOperatorId();
        String type = query.getType();
        int p = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int s = query.getSize() == null || query.getSize() < 1 ? 20 : Math.min(query.getSize(), 50);
        Page<OperationLog> result = new Page<>(p, s);
        LambdaQueryWrapper<OperationLog> qw = new LambdaQueryWrapper<OperationLog>()
                .eq(operatorId != null, OperationLog::getOperatorId, operatorId)
                .eq(StringUtils.hasText(type), OperationLog::getOperateType, type)
                .orderByDesc(OperationLog::getOperateTime);
        logMapper.selectPage(result, qw);

        List<Map<String, Object>> list = new ArrayList<>();
        for (OperationLog l : result.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("operatorId", l.getOperatorId());
            m.put("operatorRole", l.getOperatorRole());
            m.put("operateType", l.getOperateType());
            m.put("targetId", l.getTargetId());
            m.put("result", l.getResult());
            m.put("operateTime", l.getOperateTime());
            list.add(m);
        }
        return Result.success(list, result.getTotal());
    }
}
