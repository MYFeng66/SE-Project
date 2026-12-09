package com.se.project.resaleplatform.dto.form;

import lombok.Data;

@Data
public class ReviewCreateForm {
    private String orderNo;
    private Byte rating;
    private String content;
    private String images;
}
