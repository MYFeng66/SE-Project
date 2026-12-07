package com.se.project.resaleplatform.controller.admin;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IStatsService;
import org.springframework.web.bind.annotation.*;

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
        return statsService.adminStats();
    }

    /** 操作日志，可按操作人与操作类型筛选 */
    @GetMapping("/logs")
    public Result logs(@RequestParam(required = false) Long operatorId,
                       @RequestParam(required = false) String type,
                       @RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        return statsService.logs(operatorId, type, page, size);
    }
}
