package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.entity.Report;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.ReportMapper;
import com.se.project.resaleplatform.service.IReportService;
import com.se.project.resaleplatform.utils.ReportStatus;
import com.se.project.resaleplatform.utils.ReportTarget;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 举报实现。
 */
@Service
public class ReportService extends ServiceImpl<ReportMapper, Report> implements IReportService {

    @Override
    public Map<String, Object> submitReport(String targetType, Long targetId, String reason) {
        if (!ReportTarget.PRODUCT.equals(targetType) && !ReportTarget.USER.equals(targetType)) {
            throw new BusinessException("举报对象类型非法");
        }
        if (targetId == null || !StringUtils.hasText(reason)) {
            throw new BusinessException("举报理由不能为空");
        }
        Report report = buildReport(targetType, targetId, reason, UserHolder.requireUserId());
        save(report);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reportId", report.getId());
        return data;
    }

    @Override
    public List<Map<String, Object>> listReports(String status) {
        List<Report> reports = lambdaQuery()
                .eq(StringUtils.hasText(status), Report::getStatus, status)
                .orderByAsc(Report::getCreateTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Report report : reports) {
            list.add(buildReportView(report));
        }
        return list;
    }

    @Override
    public void handleReport(Long id, String result) {
        Report report = requireReport(id);
        report.setStatus(ReportStatus.HANDLED);
        report.setHandleResult(result);
        report.setHandlerId(UserHolder.requireUserId());
        report.setHandleTime(LocalDateTime.now());
        updateById(report);
    }

    @Override
    public void rejectReport(Long id, String remark) {
        Report report = requireReport(id);
        report.setStatus(ReportStatus.REJECTED);
        report.setHandleResult(remark);
        report.setHandlerId(UserHolder.requireUserId());
        report.setHandleTime(LocalDateTime.now());
        updateById(report);
    }

    // ==================== 私有方法 ====================

    private Report requireReport(Long id) {
        Report report = getById(id);
        if (report == null) {
            throw new BusinessException("举报不存在");
        }
        return report;
    }

    private Report buildReport(String targetType, Long targetId, String reason, Long reporterId) {
        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason(reason);
        report.setStatus(ReportStatus.PENDING);
        return report;
    }

    private Map<String, Object> buildReportView(Report report) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reportId", report.getId());
        m.put("reporterId", report.getReporterId());
        m.put("targetType", report.getTargetType());
        m.put("targetId", report.getTargetId());
        m.put("reason", report.getReason());
        m.put("status", report.getStatus());
        m.put("createTime", report.getCreateTime());
        return m;
    }
}
