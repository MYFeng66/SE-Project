package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Report;

/** 举报（M6） */
public interface IReportService extends IService<Report> {

    /** 提交举报（PRODUCT/USER），初始待处理 */
    Result submit(String targetType, Long targetId, String reason);

    /** 管理员查询举报列表，可按状态筛选 */
    Result list(String status);

    /** 管理员处理举报 */
    Result handle(Long id, String result);

    /** 管理员驳回举报 */
    Result reject(Long id, String remark);
}
