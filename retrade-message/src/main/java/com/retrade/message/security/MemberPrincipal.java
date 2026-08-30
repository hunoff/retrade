package com.retrade.message.security;

import java.security.Principal;

/**
 * WebSocket 会话身份（由握手拦截器注入 memberId，经 {@code DefaultHandshakeHandler.determineUser} 绑定到 STOMP 会话）。
 */
public class MemberPrincipal implements Principal {

    private final Long memberId;
    private final String name;

    public MemberPrincipal(Long memberId) {
        this.memberId = memberId;
        this.name = "member:" + memberId;
    }

    public Long getMemberId() {
        return memberId;
    }

    @Override
    public String getName() {
        return name;
    }
}
