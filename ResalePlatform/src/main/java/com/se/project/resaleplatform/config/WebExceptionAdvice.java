package com.se.project.resaleplatform.config;

import com.se.project.resaleplatform.dto.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class WebExceptionAdvice {

    @ExceptionHandler
    public Result handleException(Exception e) {
      log.error(e.getMessage());
      return Result.fail("程序发生异常");
    }
}
