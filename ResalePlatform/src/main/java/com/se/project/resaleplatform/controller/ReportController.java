package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IReportService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 举报（M6）：用户端提交 */
@RestController
@RequestMapping("/reports")
public class ReportController {

    private final IReportService reportService;

    public ReportController(IReportService reportService) {
        this.reportService = reportService;
    }

    /** 提交举报：body 需含 targetType（PRODUCT/USER）、targetId、reason */
    @PostMapping
    public Result submit(@RequestBody Map<String, Object> body) {
        Object targetId = body.get("targetId");
        return reportService.submit((String) body.get("targetType"),
                targetId == null ? null : Long.valueOf(targetId.toString()),
                (String) body.get("reason"));
    }
}
