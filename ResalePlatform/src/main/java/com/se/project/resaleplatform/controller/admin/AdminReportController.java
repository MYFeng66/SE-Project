package com.se.project.resaleplatform.controller.admin;

import com.se.project.resaleplatform.dto.form.HandleReportForm;
import com.se.project.resaleplatform.dto.form.RemarkForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理端：举报处理 */
@RestController
@RequestMapping("/admin/reports")
public class AdminReportController {

    private final IReportService reportService;

    public AdminReportController(IReportService reportService) {
        this.reportService = reportService;
    }

    /** 举报列表，可按状态筛选 */
    @GetMapping
    public Result list(@RequestParam(required = false) String status) {
        return Result.success(reportService.listReports(status));
    }

    /** 处理举报，body 需含 result */
    @PostMapping("/{id}/handle")
    public Result handle(@PathVariable Long id, @RequestBody HandleReportForm form) {
        reportService.handleReport(id, form.getResult());
        return Result.success();
    }

    /** 驳回举报，body 需含 remark */
    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id, @RequestBody RemarkForm form) {
        reportService.rejectReport(id, form.getRemark());
        return Result.success();
    }
}
