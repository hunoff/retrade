package com.retrade.user.util;

/**
 * 敏感信息脱敏工具。
 *
 * <p>用于资料接口返回时对 phone / email 做部分遮挡，避免明文泄露。</p>
 */
public final class MaskUtil {

    private MaskUtil() {
    }

    /**
     * 手机号脱敏：138****8000（保留前 3 后 4）。
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    /**
     * 邮箱脱敏：a***@b.com（保留首字符与域名）。
     */
    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return email;
        }
        int at = email.indexOf('@');
        String name = email.substring(0, at);
        String domain = email.substring(at);
        if (name.isEmpty()) {
            return email;
        }
        return name.charAt(0) + "***" + domain;
    }
}
