package com.se.project.resaleplatform.utils;

/**
 * Redis 键前缀与过期时间。
 */
public final class RedisConstants {

    /** 验证码：resale:code:LOGIN:{phone} */
    public static final String CODE_KEY = "resale:code:LOGIN:";
    public static final long CODE_TTL_MINUTES = 5;

    /** 登录令牌：resale:token:{token} -> userId:role */
    public static final String TOKEN_KEY = "resale:token:";
    public static final long TOKEN_TTL_MINUTES = 30;

    /** 验证码发送频控：resale:code:limit:{phone} */
    public static final String CODE_LIMIT_KEY = "resale:code:limit:";
    public static final long CODE_LIMIT_SECONDS = 60;

    private RedisConstants() {
    }
}
