package com.se.project.resaleplatform.interceptor;

import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.utils.RedisConstants;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

/**
 * 解析 Authorization: Bearer <token>，把 userId / role 放进 UserHolder。
 * 对 /admin/** 与 /cs/** 做角色校验；令牌有效则顺延过期时间。
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate redis;

    public LoginInterceptor(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        UserHolder.remove();
        String token = resolveToken(request);
        String uri = request.getRequestURI();

        if (!StringUtils.hasText(token)) {
            checkRole(uri, null);
            return true;
        }

        String key = RedisConstants.TOKEN_KEY + token;
        String value = redis.opsForValue().get(key);
        if (!StringUtils.hasText(value)) {
            return true;
        }

        String[] parts = value.split(":");
        Long userId;
        try {
            userId = Long.valueOf(parts[0]);
        } catch (NumberFormatException e) {
            return true;
        }
        String role = parts.length > 1 ? parts[1] : Role.USER;
        UserHolder.set(userId, role, token);
        redis.expire(key, Duration.ofMinutes(RedisConstants.TOKEN_TTL_MINUTES));

        try {
            checkRole(uri, role);
        } catch (RuntimeException e) {
            UserHolder.remove();
            throw e;
        }
        return true;
    }

    private void checkRole(String uri, String role) {
        if (uri.startsWith("/admin/") && !Role.ADMIN.equals(role)) {
            throw new BusinessException("无权访问，仅管理员可操作");
        }
        if (uri.startsWith("/cs/") && !Role.CUSTOMER_SERVICE.equals(role)) {
            throw new BusinessException("无权访问，仅客服可操作");
        }
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header)) {
            return header.startsWith("Bearer ") ? header.substring(7) : header;
        }
        return request.getHeader("token");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserHolder.remove();
    }
}
