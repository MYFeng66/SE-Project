package com.se.project.resaleplatform.dto.query;

import lombok.Data;

import java.math.BigDecimal;

/** 商品列表/搜索查询参数 */
@Data
public class ProductQuery {
    private String keyword;
    private String category;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private String sort;
    private Integer page;
    private Integer size;
}
