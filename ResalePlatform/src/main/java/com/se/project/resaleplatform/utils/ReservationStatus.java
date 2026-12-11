package com.se.project.resaleplatform.utils;

/**
 * 预约状态，取值与前端契约字符串完全一致。
 */
public final class ReservationStatus {

    private ReservationStatus() {
    }

    public static final String WAITING = "WAITING";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELLED = "CANCELLED";
    public static final String CLOSED = "CLOSED";
}
