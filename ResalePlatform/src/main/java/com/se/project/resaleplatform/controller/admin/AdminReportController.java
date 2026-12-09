package com.se.project.resaleplatform.controller.admin;

import com.se.project.resaleplatform.dto.form.HandleReportForm;
import com.se.project.resaleplatform.dto.form.RemarkForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IReportService;
import org.springframework.web.bind.annotation.*;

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
        return reportService.list(status);
    }

    /** 处理举报，body 需含 result */
    @PostMapping("/{id}/handle")
    public Result handle(@PathVariable Long id, @RequestBody HandleReportForm form) {
        return reportService.handle(id, form.getResult());
    }

    /** 驳回举报，body 需含 remark */
    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id, @RequestBody RemarkForm form) {
        return reportService.reject(id, form.getRemark());
    }
}
