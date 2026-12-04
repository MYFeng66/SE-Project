package com.se.project.resaleplatform.config;

import com.se.project.resaleplatform.dto.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理：把所有异常统一成 {@code Result.fail(一句话)}。
 *
 * <p>业务异常（登录失效、无权限、规则不满足）直接 throw RuntimeException("人话")，
 * 这里的 message 会原样返回给前端展示；真正的系统异常只记日志，对外给兜底文案。
 */
@Slf4j
@RestControllerAdvice
public class WebExceptionAdvice {

    /**
     * 静态资源/路径找不到：返回 404，不要当成 500 或业务失败。
     * 浏览器自动请求 favicon.ico 之类的场景走这里。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result> handleNoResource(NoResourceFoundException e) {
        log.debug("资源不存在：{}", e.getResourcePath());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Result.fail("请求的路径不存在：" + e.getResourcePath()));
    }

    @ExceptionHandler(RuntimeException.class)
    public Result handleRuntime(RuntimeException e) {
        log.warn("请求被拒绝：{}", e.getMessage());
        String message = e.getMessage();
        return Result.fail(message == null || message.isBlank() ? "请求处理失败" : message);
    }

    @ExceptionHandler(Exception.class)
    public Result handleException(Exception e) {
        log.error("程序发生异常", e);
        return Result.fail("系统繁忙，请稍后重试");
    }
}
