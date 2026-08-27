package com.retrade.common.core.exception;

import com.retrade.common.core.enums.ErrorCode;

/**
 * 业务异常：携带 {@link ErrorCode}，由 {@code RetradeExceptionHandler} 统一翻译为 {@link Result}。
 *
 * <p>约定：业务代码（BR 校验、状态机非法跃迁、幂等拦截、越权、库存不足等）一律抛 {@code BizException}，
 * 不要直接抛 {@link RuntimeException} 或返回 HTTP 错误；这样错误码与文案与《P0 接口契约》保持一致。</p>
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String code;
    private final String msg;
    private final int httpStatus;

    public BizException(ErrorCode ec) {
        super(ec.getMsg());
        this.code = ec.getCode();
        this.msg = ec.getMsg();
        this.httpStatus = ec.getHttpStatus();
    }

    public BizException(ErrorCode ec, String detail) {
        super(ec.getMsg() + "：" + detail);
        this.code = ec.getCode();
        this.msg = ec.getMsg() + "：" + detail;
        this.httpStatus = ec.getHttpStatus();
    }

    public String getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
