package com.xiuxian.game.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.xiuxian.game.common.web.BusinessException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;

class WebSocketAuthHandshakeInterceptorTest {

    private static final long PLAYER_ID = 1001L;

    private JwtService jwtService;
    private WebSocketAuthHandshakeInterceptor interceptor;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("xiuxian-game", "test-secret-for-websocket-handshake-interceptor", 120);
        interceptor = new WebSocketAuthHandshakeInterceptor(jwtService);
    }

    @Test
    void handshakeAcceptsAccessTokenQueryParam() {
        String token = jwtService.issueToken(PLAYER_ID, "tester");
        ServerHttpRequest request = request("/ws?access_token=" + token);
        Map<String, Object> attributes = new HashMap<>();

        boolean accepted = interceptor.beforeHandshake(request, null, null, attributes);

        assertThat(accepted).isTrue();
        assertThat(attributes).containsEntry("playerId", PLAYER_ID);
    }

    @Test
    void handshakeRejectsMissingToken() {
        ServerHttpRequest request = request("/ws");

        assertThatThrownBy(() -> interceptor.beforeHandshake(request, null, null, new HashMap<>()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("缺少登录令牌");
    }

    private ServerHttpRequest request(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest(HttpMethod.GET.name(), uri);
        request.setServerName("localhost");
        request.setServerPort(8080);
        request.addHeader(HttpHeaders.HOST, "localhost:8080");
        return new ServletServerHttpRequest(request);
    }
}
