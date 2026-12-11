package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.entity.Report;

import java.util.List;
import java.util.Map;

/** 举报（M6） */
public interface IReportService extends IService<Report> {

    /** 提交举报（PRODUCT/USER），初始待处理 */
    Map<String, Object> submitReport(String targetType, Long targetId, String reason);

    /** 管理员查询举报列表，可按状态筛选 */
    List<Map<String, Object>> listReports(String status);

    /** 管理员处理举报 */
    void handleReport(Long id, String result);

    /** 管理员驳回举报 */
    void rejectReport(Long id, String remark);
}
