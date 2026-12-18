package com.se.project.resaleplatform.interceptor;

import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.utils.RedisConstants;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * LoginInterceptor 令牌解析、角色校验与 ThreadLocal 清理单元测试。
 */
@ExtendWith(MockitoExtension.class)
class LoginInterceptorTest {

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private ValueOperations<String, String> valueOps;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;

    private LoginInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new LoginInterceptor(redis);
        lenient().when(redis.opsForValue()).thenReturn(valueOps);
    }

    @AfterEach
    void tearDown() {
        UserHolder.remove();
    }

    private void token(String token) {
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
    }

    @Test
    @DisplayName("有效令牌：解析 userId/role 写入 UserHolder 并续期")
    void validToken_shouldPopulateHolderAndRenewTtl() {
        when(request.getRequestURI()).thenReturn("/products/my");
        token("tok-1");
        String key = RedisConstants.TOKEN_KEY + "tok-1";
        when(valueOps.get(key)).thenReturn("7:USER");

        boolean result = interceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertEquals(7L, UserHolder.getUserId());
        assertEquals(Role.USER, UserHolder.getRole());
        assertEquals("tok-1", UserHolder.getToken());
        verify(redis).expire(eq(key), any(Duration.class));

        interceptor.afterCompletion(request, response, new Object(), null);
        assertNull(UserHolder.getUserId());
    }

    @Test
    @DisplayName("令牌值格式非法：忽略令牌且不抛异常")
    void malformedTokenValue_shouldBeIgnored() {
        when(request.getRequestURI()).thenReturn("/products/my");
        token("bad");
        when(valueOps.get(RedisConstants.TOKEN_KEY + "bad")).thenReturn("not-a-number");

        boolean result = interceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertNull(UserHolder.getUserId());
        verify(redis, never()).expire(any(), any());
    }

    @Test
    @DisplayName("令牌值为空串或仅冒号：忽略令牌且不抛异常")
    void emptyOrColonTokenValue_shouldBeIgnored() {
        when(request.getRequestURI()).thenReturn("/products/my");
        token("t1");
        when(valueOps.get(RedisConstants.TOKEN_KEY + "t1")).thenReturn("");
        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertNull(UserHolder.getUserId());

        token("t2");
        when(valueOps.get(RedisConstants.TOKEN_KEY + "t2")).thenReturn(":ADMIN");
        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertNull(UserHolder.getUserId());
    }

    @Test
    @DisplayName("未登录访问 /admin/** 被拒绝")
    void adminPath_withoutToken_shouldThrow() {
        when(request.getRequestURI()).thenReturn("/admin/products");
        when(request.getHeader("Authorization")).thenReturn(null);
        when(request.getHeader("token")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request, response, new Object()));
        assertEquals("无权访问，仅管理员可操作", ex.getMessage());
    }

    @Test
    @DisplayName("已登录但无权访问 /admin/**：拒绝且清理 ThreadLocal，避免串号")
    void adminPath_withNonAdminToken_shouldThrowAndClearHolder() {
        when(request.getRequestURI()).thenReturn("/admin/products");
        token("tok-user");
        when(valueOps.get(RedisConstants.TOKEN_KEY + "tok-user")).thenReturn("7:USER");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request, response, new Object()));
        assertEquals("无权访问，仅管理员可操作", ex.getMessage());
        assertNull(UserHolder.getUserId());
        assertNull(UserHolder.getRole());
    }

    @Test
    @DisplayName("客服角色访问 /cs/** 放行")
    void csPath_withCsToken_shouldPass() {
        when(request.getRequestURI()).thenReturn("/cs/tickets");
        token("tok-cs");
        when(valueOps.get(RedisConstants.TOKEN_KEY + "tok-cs")).thenReturn("4:CUSTOMER_SERVICE");

        boolean result = interceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertEquals(4L, UserHolder.getUserId());
        assertEquals(Role.CUSTOMER_SERVICE, UserHolder.getRole());
    }

    @Test
    @DisplayName("普通用户访问 /cs/** 被拒绝")
    void csPath_withUserToken_shouldThrow() {
        when(request.getRequestURI()).thenReturn("/cs/tickets");
        token("tok-user");
        when(valueOps.get(RedisConstants.TOKEN_KEY + "tok-user")).thenReturn("7:USER");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request, response, new Object()));
        assertEquals("无权访问，仅客服可操作", ex.getMessage());
        assertNull(UserHolder.getUserId());
    }

    @Test
    @DisplayName("Authorization 缺失时回退读取 token 请求头")
    void tokenHeaderFallback_shouldResolveToken() {
        when(request.getRequestURI()).thenReturn("/products");
        when(request.getHeader("Authorization")).thenReturn(null);
        when(request.getHeader("token")).thenReturn("tok-header");
        when(valueOps.get(RedisConstants.TOKEN_KEY + "tok-header")).thenReturn("8");

        boolean result = interceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertEquals(8L, UserHolder.getUserId());
        assertEquals(Role.USER, UserHolder.getRole());
    }
}
