package com.se.project.resaleplatform.service;

import com.se.project.resaleplatform.dto.query.AdminLogQuery;
import com.se.project.resaleplatform.dto.Result;

/** 统计与操作日志（M7） */
public interface IStatsService {

    /** 卖家工作台统计：在售、预约、待发货、已完成、平均评分 */
    Result sellerStats();

    /** 管理员工作台统计：待审核、驳回、举报、封禁用户 */
    Result adminStats();

    /** 操作日志，可按操作人与类型筛选，分页返回 */
    Result logs(AdminLogQuery query);
}
