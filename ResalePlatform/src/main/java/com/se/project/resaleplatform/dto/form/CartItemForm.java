package com.se.project.resaleplatform.dto.form;

import lombok.Data;

@Data
public class CartItemForm {
    private Long productId;
    private Integer quantity;
}
