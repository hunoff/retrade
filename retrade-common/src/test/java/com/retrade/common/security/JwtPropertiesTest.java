package com.retrade.common.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JwtProperties 单元测试：验证密钥来源分层与启动校验行为。
 *
 * <p>背景：JWT 密钥原先硬编码在 {@code JwtProperties} 的字段默认值里，
 * 会随源码进入 Git 历史。改造后密钥按 profile 分层注入，缺配置时启动即失败。</p>
 */
class JwtPropertiesTest {

    private static final int MIN_SECRET_BYTES = 32;

    private static String secretOf(int bytes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes; i++) {
            sb.append((char) ('a' + (i % 26)));
        }
        return sb.toString();
    }

    @Test
    @DisplayName("密钥已配置且长度达标 → 校验通过")
    void shouldPassValidationWhenSecretConfigured() {
        JwtProperties props = new JwtProperties();
        props.setSecret(secretOf(MIN_SECRET_BYTES));
        assertDoesNotThrow(props::validate);
    }

    @Test
    @DisplayName("密钥未配置 → 启动即失败，提示注入方式")
    void shouldFailFastWhenSecretMissing() {
        JwtProperties props = new JwtProperties();
        props.setSecret(null);
        IllegalStateException ex = assertThrows(IllegalStateException.class, props::validate);
        assertTrue(ex.getMessage().contains("RETRADE_JWT_SECRET"),
                "报错信息应指引通过环境变量注入，实际: " + ex.getMessage());
    }

    @Test
    @DisplayName("密钥为空白字符串 → 同样视为未配置")
    void shouldFailFastWhenSecretBlank() {
        JwtProperties props = new JwtProperties();
        props.setSecret("   ");
        assertThrows(IllegalStateException.class, props::validate);
    }

    @Test
    @DisplayName("密钥长度不足 32 字节 → 启动即失败并说明要求")
    void shouldFailFastWhenSecretTooShort() {
        JwtProperties props = new JwtProperties();
        props.setSecret("too-short");
        IllegalStateException ex = assertThrows(IllegalStateException.class, props::validate);
        assertTrue(ex.getMessage().contains("32"),
                "报错信息应说明 HS256 的长度要求，实际: " + ex.getMessage());
    }

    @Test
    @DisplayName("默认值不含任何硬编码密钥")
    void defaultShouldNotContainHardcodedSecret() {
        JwtProperties props = new JwtProperties();
        // 新实例的 secret 必须为空 —— 真实密钥只能来自配置注入
        org.junit.jupiter.api.Assertions.assertNull(props.getSecret(),
                "JwtProperties 不应再持有硬编码的默认密钥");
    }
}
