package com.se.project.resaleplatform.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.se.project.resaleplatform.dto.query.AdminLogQuery;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IStatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 管理端：统计与操作日志 */
@RestController
@RequestMapping("/admin")
public class AdminStatsController {

    private final IStatsService statsService;

    public AdminStatsController(IStatsService statsService) {
        this.statsService = statsService;
    }

    /** 管理端统计：待审核商品、被驳回、已处理举报、封禁用户 */
    @GetMapping("/stats")
    public Result stats() {
        return Result.success(statsService.adminStats());
    }

    /** 操作日志，可按操作人与操作类型筛选 */
    @GetMapping("/logs")
    public Result logs(AdminLogQuery query) {
        IPage<Map<String, Object>> pageResult = statsService.pageLogs(query);
        return Result.success(pageResult.getRecords(), pageResult.getTotal());
    }
}
