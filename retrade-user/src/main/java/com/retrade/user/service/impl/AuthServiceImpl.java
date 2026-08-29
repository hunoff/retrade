package com.retrade.user.service.impl;

import com.retrade.common.core.domain.Result;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.security.JwtProperties;
import com.retrade.user.domain.Member;
import com.retrade.user.dto.LoginRequest;
import com.retrade.user.dto.RegisterRequest;
import com.retrade.user.dto.TokenResponse;
import com.retrade.common.security.JwtUtil;
import com.retrade.user.service.AuthService;
import com.retrade.user.service.MemberService;
import io.jsonwebtoken.JwtException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * C2C 认证业务实现。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final int RATE_LIMIT_MAX = 10;
    private static final Duration RATE_LIMIT_WINDOW = Duration.ofMinutes(1);

    private final MemberService memberService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final JwtProperties jwtProperties;
    private final StringRedisTemplate redisTemplate;

    public AuthServiceImpl(MemberService memberService,
                          BCryptPasswordEncoder passwordEncoder,
                          JwtUtil jwtUtil,
                          JwtProperties jwtProperties,
                          StringRedisTemplate redisTemplate) {
        this.memberService = memberService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.jwtProperties = jwtProperties;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public TokenResponse register(RegisterRequest request) {
        checkRateLimit("register:" + clientIp());

        String username = request.getUsername();
        if (isBlank(username) || isBlank(request.getPassword()) || request.getPassword().length() < 6) {
            throw new BizException(ErrorCode.PARAM_INVALID);
        }
        if (memberService.existsByUsername(username)
                || (request.getPhone() != null && memberService.existsByPhone(request.getPhone()))
                || (request.getEmail() != null && memberService.existsByEmail(request.getEmail()))) {
            throw new BizException(ErrorCode.USER_EXISTS);
        }

        Member member = new Member();
        member.setUsername(username);
        member.setPhone(request.getPhone());
        member.setEmail(request.getEmail());
        member.setPassword(passwordEncoder.encode(request.getPassword()));
        member.setNickname(isBlank(request.getNickname()) ? username : request.getNickname());
        member.setAvatar(null);
        member.setCreditScore(100);
        member.setRole(0);
        member.setStatus(1);
        member.setDeleted(0);
        member.setCreatedAt(LocalDateTime.now());
        member.setUpdatedAt(LocalDateTime.now());

        Long id = memberService.create(member);
        return issueTokens(id);
    }

    @Override
    public TokenResponse login(LoginRequest request) {
        checkRateLimit("login:" + (request.getAccount() == null ? clientIp() : request.getAccount()));

        Member member = findByAccount(request.getAccount());
        if (member == null
                || isBlank(request.getPassword())
                || !passwordEncoder.matches(request.getPassword(), member.getPassword())) {
            throw new BizException(ErrorCode.ACCOUNT_OR_PWD_ERROR);
        }
        if (Objects.equals(member.getStatus(), 0)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        memberService.touchLastLogin(member.getId());
        return issueTokens(member.getId());
    }

    @Override
    public TokenResponse refresh(String refreshToken) {
        if (isBlank(refreshToken) || !jwtUtil.isType(refreshToken, "refresh")) {
            throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
        }
        Long memberId;
        try {
            memberId = jwtUtil.parseMemberId(refreshToken);
        } catch (JwtException e) {
            throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
        }
        if (memberService.selectById(memberId) == null) {
            throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
        }
        return issueTokens(memberId);
    }

    private TokenResponse issueTokens(Long memberId) {
        return new TokenResponse(
                jwtUtil.generateAccessToken(memberId),
                jwtUtil.generateRefreshToken(memberId),
                "Bearer",
                jwtProperties.getAccessTtlMinutes() * 60L);
    }

    private Member findByAccount(String account) {
        if (isBlank(account)) {
            return null;
        }
        Member member = memberService.selectByUsername(account);
        if (member == null) {
            member = memberService.selectByPhone(account);
        }
        if (member == null) {
            member = memberService.selectByEmail(account);
        }
        return member;
    }

    private void checkRateLimit(String key) {
        String redisKey = "rl:auth:" + key;
        Long count = redisTemplate.opsForValue().increment(redisKey);
        if (count != null && count == 1) {
            redisTemplate.expire(redisKey, RATE_LIMIT_WINDOW);
        }
        if (count != null && count > RATE_LIMIT_MAX) {
            throw new BizException(ErrorCode.RATE_LIMITED);
        }
    }

    private String clientIp() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return "unknown";
        }
        String ip = attrs.getRequest().getHeader("X-Forwarded-For");
        if (isBlank(ip)) {
            ip = attrs.getRequest().getRemoteAddr();
        }
        return ip;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
