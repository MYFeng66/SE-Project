package com.se.project.resaleplatform.controller.admin;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IReportService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 管理端：举报处理 */
@RestController
@RequestMapping("/admin/reports")
public class AdminReportController {

    private final IReportService reportService;

    public AdminReportController(IReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public Result list(@RequestParam(required = false) String status) {
        return reportService.list(status);
    }

    @PostMapping("/{id}/handle")
    public Result handle(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return reportService.handle(id, body.get("result"));
    }

    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return reportService.reject(id, body.get("remark"));
    }
}
