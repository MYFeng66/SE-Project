package com.se.project.resaleplatform.dto.form;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 商品发布 / 编辑入参 */
@Data
public class ProductForm {
    private String title;
    private String description;
    private BigDecimal price;
    private String category;
    private List<String> images;
}
