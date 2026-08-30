package com.retrade.common.core.enums;

/**
 * 统一错误码（对齐《P0 接口契约》§1.5 + 各模块业务码）。
 *
 * <p>分段约定：
 * <ul>
 *   <li>A0000–A0500：公共 / 系统级（参数、鉴权、权限、限流、服务器错误）</li>
 *   <li>A1001–A1xxx：用户 / 账号 / 地址</li>
 *   <li>A2001–A2xxx：商品 / 类目 / 库存</li>
 *   <li>A3001–A3xxx：订单 / 购物车 / 收货地址</li>
 *   <li>A4001–A4xxx：支付 / 回调</li>
 * </ul>
 *
 * <p>成功一律 {@code A0000}；{@link #httpStatus} 仅用于建议的 HTTP 状态码，
 * 真正由网关/全局异常处理器映射，业务 body 永远返回 {@code code + msg + data}。
 */
public enum ErrorCode {

    // ===== 公共 / 系统级（A0000–A0500） =====
    SUCCESS("A0000", "success", 200),
    PARAM_INVALID("A0001", "参数校验失败", 400),
    UNAUTHORIZED("A0002", "未登录或令牌失效", 401),
    FORBIDDEN("A0003", "无权限", 403),
    NOT_FOUND("A0004", "资源不存在", 404),
    CONFLICT("A0005", "状态冲突（重复操作）", 409),
    BIZ_REJECTED("A0006", "业务规则拒绝", 422),
    RATE_LIMITED("A0007", "请求过快", 429),
    SENSITIVE_WORD("A0008", "内容包含敏感词", 422),
    SERVER_ERROR("A0500", "服务器内部错误", 500),

    // ===== 用户 / 账号 / 地址（A1xxx） =====
    USER_EXISTS("A1001", "用户名/手机/邮箱已存在", 400),
    CAPTCHA_ERROR("A1002", "验证码错误/过期", 400),
    ACCOUNT_OR_PWD_ERROR("A1005", "账号或密码错误", 400),
    REFRESH_TOKEN_INVALID("A1006", "刷新令牌无效/过期", 401),
    ADDRESS_INVALID("A1007", "地址不存在或非本人", 400),
    USER_STATUS_INVALID("A1008", "用户状态仅可为 0(禁用) 或 1(正常)", 400),

    // ===== 商品 / 类目 / 库存（A2xxx） =====
    PRODUCT_NOT_FOUND("A2001", "商品不存在", 404),
    PRODUCT_FORBIDDEN("A2002", "非本人或商品未上架不可操作", 403),
    PRODUCT_SOLD("A2003", "已售商品不可编辑/删除", 409),
    PRODUCT_IMAGES_EXCEED("A2004", "图片超过9张", 400),
    CATEGORY_NOT_FOUND("A2005", "类目不存在", 404),
    PRODUCT_ILLEGAL("A2006", "标题/价格不合规（敏感词/≤0）", 400),
    STOCK_NOT_ENOUGH("A2007", "库存不足/已售罄", 409),
    AUDIT_REASON_REQUIRED("A2008", "封禁商品必须填写违规原因", 400),
    AUDIT_ACTION_INVALID("A2009", "审核动作仅可为 approve/reject/ban/off_shelf", 400),

    // ===== 订单 / 购物车 / 收货地址（A3xxx） =====
    ORDER_NOT_FOUND("A3001", "订单不存在", 404),
    ORDER_NOT_OWNER("A3002", "非本人订单", 403),
    ORDER_STATE_ILLEGAL("A3003", "订单状态非法（不可执行该操作）", 409),
    PRODUCT_NOT_BUYABLE("A3004", "商品不可购买（非在售/已下架）", 409),
    STOCK_NOT_ENOUGH_ORDER("A3005", "库存不足，无法下单", 409),
    ORDER_DUP("A3006", "重复下单（幂等拦截）", 409),
    ADDRESS_MISSING("A3007", "收货地址缺失/非本人", 400),

    // ===== 沟通 / 私信 IM（A3xxx 扩展） =====
    CONVERSATION_NOT_FOUND("A3009", "会话不存在", 404),
    CONVERSATION_NOT_MEMBER("A3008", "非会话成员，无权操作", 403),

    // ===== 支付 / 回调（A4xxx） =====
    PAY_CREATE_FAIL("A4001", "支付单创建失败", 500),
    PAY_FAILED("A4002", "支付失败", 400),
    PAY_SIGN_ERROR("A4003", "回调签名错误", 400),
    PAY_DUP("A4004", "重复回调已处理", 200);

    private final String code;
    private final String msg;
    private final int httpStatus;

    ErrorCode(String code, String msg, int httpStatus) {
        this.code = code;
        this.msg = msg;
        this.httpStatus = httpStatus;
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
