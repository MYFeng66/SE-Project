package com.se.project.resaleplatform.dto.query;

import lombok.Data;

/** 操作日志查询参数 */
@Data
public class AdminLogQuery {
    private Long operatorId;
    private String type;
    private Integer page;
    private Integer size;
}
