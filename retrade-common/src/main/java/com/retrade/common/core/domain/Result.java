package com.retrade.common.core.domain;

import com.retrade.common.core.enums.ErrorCode;

import java.io.Serializable;

/**
 * 统一响应结构（对齐《P0 接口契约》§1.2）。
 *
 * <pre>{@code
 * { "code": "A0000", "msg": "success", "data": { } }
 * }</pre>
 *
 * <ul>
 *   <li>成功一律 {@code code="A0000"}；</li>
 *   <li>失败统一返回对应 {@code code + msg}，不抛 HTTP 500（除真正的服务端异常）；</li>
 *   <li>列表/分页用 {@code data} 承载（建议分页对象含 {@code list/total/page/size}）。</li>
 * </ul>
 *
 * 推荐用静态工厂 {@link #success()} / {@link #success(Object)} / {@link #error(ErrorCode)}，
 * 或使用便捷门面 {@code com.retrade.common.core.domain.R}。
 *
 * @param <T> 业务数据类型
 */
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字符串错误码，A0000 表示成功 */
    private String code;
    /** 人类可读信息；失败时给出原因 */
    private String msg;
    /** 业务数据；列表/分页用 data 承载 */
    private T data;

    public Result() {
    }

    public Result(String code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> Result<T> success() {
        return new Result<>(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMsg(), null);
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMsg(), data);
    }

    public static <T> Result<T> success(String msg, T data) {
        return new Result<>(ErrorCode.SUCCESS.getCode(), msg, data);
    }

    public static <T> Result<T> error(String code, String msg) {
        return new Result<>(code, msg, null);
    }

    public static <T> Result<T> error(ErrorCode ec) {
        return new Result<>(ec.getCode(), ec.getMsg(), null);
    }

    public static <T> Result<T> error(ErrorCode ec, String detail) {
        return new Result<>(ec.getCode(), ec.getMsg() + "：" + detail, null);
    }

    public boolean isSuccess() {
        return ErrorCode.SUCCESS.getCode().equals(this.code);
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
