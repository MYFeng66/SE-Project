package com.se.project.resaleplatform.dto.query;

import lombok.Data;

/** 评价列表查询参数 */
@Data
public class ReviewQuery {
    private Long sellerId;
    private Integer page;
    private Integer size;
}
