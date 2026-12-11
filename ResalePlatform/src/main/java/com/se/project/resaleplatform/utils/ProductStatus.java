package com.se.project.resaleplatform.utils;

/**
 * 商品状态，取值与前端契约字符串完全一致。
 */
public final class ProductStatus {

    private ProductStatus() {
    }

    public static final String DRAFT = "DRAFT";
    public static final String PENDING = "PENDING";
    public static final String PUBLISHED = "PUBLISHED";
    public static final String SOLD_OUT = "SOLD_OUT";
    public static final String OFFLINE = "OFFLINE";
    public static final String DELETED = "DELETED";
}
