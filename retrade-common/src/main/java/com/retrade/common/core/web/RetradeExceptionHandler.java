package com.retrade.common.core.web;

import com.retrade.common.core.domain.Result;
import com.retrade.common.core.exception.BizException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 闲转统一异常处理器（仅捕获 {@link BizException}，避免与 RuoYi 既有
 * {@code GlobalExceptionHandler} 对同类异常产生歧义）。
 *
 * <p>所有业务异常（BR 校验失败、状态机非法跃迁、幂等拦截、越权、库存不足……）都携带
 * {@link com.retrade.common.core.enums.ErrorCode}，这里统一翻译为 {@link Result}，
 * 并把 {@code ErrorCode.httpStatus} 映射为 HTTP 状态码。成功响应由各 Controller 自行返回 {@code Result/R}。</p>
 */
@RestControllerAdvice
public class RetradeExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Object>> handleBizException(BizException ex) {
        Result<Object> body = Result.error(ex.getCode(), ex.getMsg());
        return ResponseEntity.status(ex.getHttpStatus()).body(body);
    }
}
