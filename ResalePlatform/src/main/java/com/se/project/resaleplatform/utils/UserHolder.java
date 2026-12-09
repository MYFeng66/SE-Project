package com.se.project.resaleplatform.utils;

import com.se.project.resaleplatform.exception.BusinessException;

/**
 * 保存当前请求的登录信息（由 LoginInterceptor 写入，请求结束清理）。
 */
public class UserHolder {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> TOKEN = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE = new ThreadLocal<>();

    public static void set(Long userId, String role, String token) {
        USER_ID.set(userId);
        ROLE.set(role);
        TOKEN.set(token);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    public static String getRole() {
        return ROLE.get();
    }

    public static String getToken() {
        return TOKEN.get();
    }

    /** 取当前用户 id，未登录直接抛异常（由 WebExceptionAdvice 转成 fail 响应） */
    public static Long requireUserId() {
        Long id = USER_ID.get();
        if (id == null) {
            throw new BusinessException("请先登录");
        }
        return id;
    }

    public static String requireRole() {
        String role = ROLE.get();
        if (role == null) {
            throw new BusinessException("请先登录");
        }
        return role;
    }

    public static void remove() {
        USER_ID.remove();
        ROLE.remove();
        TOKEN.remove();
    }
}
