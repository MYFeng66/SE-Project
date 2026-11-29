package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Report;
import com.se.project.resaleplatform.mapper.ReportMapper;
import com.se.project.resaleplatform.service.IReportService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService extends ServiceImpl<ReportMapper, Report> implements IReportService {

    @Override
    public Result submit(String targetType, Long targetId, String reason) {
        if (!"PRODUCT".equals(targetType) && !"USER".equals(targetType)) {
            return Result.fail("举报对象类型非法");
        }
        if (targetId == null || !StringUtils.hasText(reason)) {
            return Result.fail("举报理由不能为空");
        }
        Report report = new Report();
        report.setReporterId(UserHolder.requireUserId());
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason(reason);
        report.setStatus("PENDING");
        save(report);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reportId", report.getId());
        return Result.success(data);
    }

    @Override
    public Result list(String status) {
        List<Report> reports = lambdaQuery()
                .eq(StringUtils.hasText(status), Report::getStatus, status)
                .orderByAsc(Report::getCreateTime)
                .list();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Report r : reports) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reportId", r.getId());
            m.put("reporterId", r.getReporterId());
            m.put("targetType", r.getTargetType());
            m.put("targetId", r.getTargetId());
            m.put("reason", r.getReason());
            m.put("status", r.getStatus());
            m.put("createTime", r.getCreateTime());
            list.add(m);
        }
        return Result.success(list);
    }

    @Override
    public Result handle(Long id, String result) {
        Report report = getById(id);
        if (report == null) {
            return Result.fail("举报不存在");
        }
        report.setStatus("HANDLED");
        report.setHandleResult(result);
        report.setHandlerId(UserHolder.requireUserId());
        report.setHandleTime(LocalDateTime.now());
        updateById(report);
        return Result.success();
    }

    @Override
    public Result reject(Long id, String remark) {
        Report report = getById(id);
        if (report == null) {
            return Result.fail("举报不存在");
        }
        report.setStatus("REJECTED");
        report.setHandleResult(remark);
        report.setHandlerId(UserHolder.requireUserId());
        report.setHandleTime(LocalDateTime.now());
        updateById(report);
        return Result.success();
    }
}
