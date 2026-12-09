package com.se.project.resaleplatform.dto.form;

import lombok.Data;

import java.util.List;

/** 下单入参：商品明细 + 收货信息 */
@Data
public class OrderForm {
    private List<Item> items;
    private Long addressId;

    @Data
    public static class Item {
        private Long productId;
        private Integer quantity;
    }
}
