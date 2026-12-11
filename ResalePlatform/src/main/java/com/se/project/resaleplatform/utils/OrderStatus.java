package com.se.project.resaleplatform.utils;

/**
 * 订单状态，取值与前端契约字符串完全一致。
 */
public final class OrderStatus {

    private OrderStatus() {
    }

    public static final String UNPAID = "UNPAID";
    public static final String PAID = "PAID";
    public static final String SHIPPED = "SHIPPED";
    public static final String FINISHED = "FINISHED";
    public static final String TO_REVIEW = "TO_REVIEW";
    public static final String REVIEWED = "REVIEWED";
    public static final String CANCELLED = "CANCELLED";
    public static final String REFUNDING = "REFUNDING";
    public static final String REFUNDED = "REFUNDED";
}
