package com.xiuxian.game.common.security;

import static org.assertj.core.api.Assertions.assertThat;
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

    private WebSocketAuthHandshakeInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new WebSocketAuthHandshakeInterceptor();
    }

    @Test
    void handshakeDoesNotRequireUrlToken() {
        ServerHttpRequest request = request("/ws");
        Map<String, Object> attributes = new HashMap<>();

        boolean accepted = interceptor.beforeHandshake(request, null, null, attributes);

        assertThat(accepted).isTrue();
        assertThat(attributes).doesNotContainKey("playerId");
    }

    private ServerHttpRequest request(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest(HttpMethod.GET.name(), uri);
        request.setServerName("localhost");
        request.setServerPort(8080);
        request.addHeader(HttpHeaders.HOST, "localhost:8080");
        return new ServletServerHttpRequest(request);
    }
}
