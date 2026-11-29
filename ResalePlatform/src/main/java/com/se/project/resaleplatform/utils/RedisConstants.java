package com.se.project.resaleplatform.utils;

/**
 * Redis 键前缀与过期时间（分钟）。
 */
public interface RedisConstants {

    /** 验证码：resale:code:LOGIN:{phone} */
    String CODE_KEY = "resale:code:LOGIN:";
    long CODE_TTL_MINUTES = 5;

    /** 登录令牌：resale:token:{token} -> userId:role */
    String TOKEN_KEY = "resale:token:";
    long TOKEN_TTL_MINUTES = 30;

    /** 验证码发送频控：resale:code:limit:{phone} */
    String CODE_LIMIT_KEY = "resale:code:limit:";
    long CODE_LIMIT_SECONDS = 60;
}
