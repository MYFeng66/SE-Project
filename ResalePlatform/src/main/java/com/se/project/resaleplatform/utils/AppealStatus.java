package com.se.project.resaleplatform.utils;

/**
 * 封禁申诉状态，取值与前端契约字符串完全一致。
 */
public final class AppealStatus {

    private AppealStatus() {
    }

    public static final String PENDING = "PENDING";
    public static final String AGREED = "AGREED";
    public static final String REJECTED = "REJECTED";
}
