package com.se.project.resaleplatform.utils;

/**
 * 举报状态，取值与前端契约字符串完全一致。
 */
public final class ReportStatus {

    private ReportStatus() {
    }

    public static final String PENDING = "PENDING";
    public static final String HANDLED = "HANDLED";
    public static final String REJECTED = "REJECTED";
}
