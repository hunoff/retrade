package com.retrade.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * C2C 用户 JWT 工具（jjwt 0.9.1 风格）。
 *
 * <p>双令牌：
 * <ul>
 *   <li>accessToken：{@code typ=access}，有效期 {@code retrade.jwt.access-ttl-minutes}，用于业务接口鉴权；</li>
 *   <li>refreshToken：{@code typ=refresh}，有效期 {@code retrade.jwt.refresh-ttl-days}，仅用于 {@code /auth/refresh} 换取新令牌。</li>
 * </ul>
 * subject 存放 memberId。
 *
 * <p>本类由 retrade-user 上移到 retrade-common，供 WebSocket 握手等跨模块场景复用同一密钥解析令牌。</p>
 */
@Component
public class JwtUtil {

    private static final String CLAIM_TYPE = "typ";

    private final SecretKey key;
    private final long accessTtlMillis;
    private final long refreshTtlMillis;

    public JwtUtil(JwtProperties props) {
        // jjwt 0.9.1 无 Keys 类，用标准 JDK SecretKeySpec 构造 HmacSHA256 密钥
        this.key = new SecretKeySpec(props.getSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.accessTtlMillis = props.getAccessTtlMinutes() * 60_000L;
        this.refreshTtlMillis = props.getRefreshTtlDays() * 24L * 60 * 60_000L;
    }

    public String generateAccessToken(Long memberId) {
        return buildToken(memberId, "access", accessTtlMillis);
    }

    public String generateRefreshToken(Long memberId) {
        return buildToken(memberId, "refresh", refreshTtlMillis);
    }

    private String buildToken(Long memberId, String type, long ttlMillis) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setSubject(String.valueOf(memberId))
                .claim(CLAIM_TYPE, type)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + ttlMillis))
                .signWith(SignatureAlgorithm.HS256, key)
                .compact();
    }

    /** 解析令牌并返回 memberId；签名/过期异常抛出 JwtException（调用方捕获后映射错误码） */
    public Long parseMemberId(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(key)
                .parseClaimsJws(token)
                .getBody();
        return Long.valueOf(claims.getSubject());
    }

    /** 校验令牌类型是否匹配（access / refresh） */
    public boolean isType(String token, String expectedType) {
        try {
            Claims claims = Jwts.parser()
                    .setSigningKey(key)
                    .parseClaimsJws(token)
                    .getBody();
            return expectedType.equals(claims.get(CLAIM_TYPE));
        } catch (JwtException e) {
            return false;
        }
    }
}
