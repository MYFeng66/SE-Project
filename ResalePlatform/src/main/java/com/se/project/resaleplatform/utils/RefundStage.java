package com.se.project.resaleplatform.utils;

/**
 * 退款处理阶段，取值与前端契约字符串完全一致。
 */
public final class RefundStage {

    private RefundStage() {
    }

    public static final String SELLER = "SELLER";
    public static final String SERVICE = "SERVICE";
    public static final String ADMIN = "ADMIN";
}
