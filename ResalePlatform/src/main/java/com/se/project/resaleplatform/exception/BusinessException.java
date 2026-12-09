package com.se.project.resaleplatform.exception;

/**
 * 业务异常：message 是给用户看的提示语，由 WebExceptionAdvice 原样返回前端。
 * 系统异常请勿使用本类，直接抛原始异常走兜底处理。
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
