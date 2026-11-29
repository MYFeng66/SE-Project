package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.Report;

/** 举报（M6） */
public interface IReportService extends IService<Report> {

    Result submit(String targetType, Long targetId, String reason);

    Result list(String status);

    Result handle(Long id, String result);

    Result reject(Long id, String remark);
}
