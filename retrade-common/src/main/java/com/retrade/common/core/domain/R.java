package com.retrade.common.core.domain;

import com.retrade.common.core.enums.ErrorCode;

/**
 * 统一响应便捷门面（静态工具，等价于 {@link Result} 的静态工厂，命名沿用项目习惯）。
 *
 * <p>用法：
 * <pre>{@code
 *   return R.ok(data);
 *   return R.fail(ErrorCode.ORDER_NOT_FOUND);
 *   return R.fail(ErrorCode.STOCK_NOT_ENOUGH, "仅剩 2 件");
 * }</pre>
 */
public final class R {

    private R() {
    }

    public static <T> Result<T> ok() {
        return Result.success();
    }

    public static <T> Result<T> ok(T data) {
        return Result.success(data);
    }

    public static <T> Result<T> ok(String msg, T data) {
        return Result.success(msg, data);
    }

    public static <T> Result<T> fail(String code, String msg) {
        return Result.error(code, msg);
    }

    public static <T> Result<T> fail(ErrorCode ec) {
        return Result.error(ec);
    }

    public static <T> Result<T> fail(ErrorCode ec, String detail) {
        return Result.error(ec, detail);
    }
}
