package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IStatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 卖家数据面板（M7） */
@RestController
public class StatsController {

    private final IStatsService statsService;

    public StatsController(IStatsService statsService) {
        this.statsService = statsService;
    }

    /** 卖家工作台统计：在售商品、待处理预约、待发货、已完成与平均评分 */
    @GetMapping("/stats/seller")
    public Result sellerStats() {
        return Result.success(statsService.sellerStats());
    }
}
