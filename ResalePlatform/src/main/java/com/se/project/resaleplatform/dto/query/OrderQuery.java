package com.se.project.resaleplatform.dto.query;

import lombok.Data;

/** 订单列表查询参数 */
@Data
public class OrderQuery {
    private String view;
    private String status;
    private Integer page;
    private Integer size;
}
