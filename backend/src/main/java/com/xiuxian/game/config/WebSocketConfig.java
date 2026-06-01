package com.xiuxian.game.config;

import com.xiuxian.game.common.security.WebSocketAuthChannelInterceptor;
import com.xiuxian.game.common.security.WebSocketAuthHandshakeInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String DEFAULT_ALLOWED_ORIGIN_PATTERNS = String.join(",",
            "http://localhost:5173",
            "http://localhost:[*]",
            "http://127.0.0.1:5173",
            "http://127.0.0.1:[*]",
            "http://192.168.*.*:5173",
            "http://192.168.*.*:[*]",
            "http://10.*.*.*:5173",
            "http://10.*.*.*:[*]",
            "http://172.16.*.*:5173",
            "http://172.16.*.*:[*]",
            "http://172.17.*.*:5173",
            "http://172.17.*.*:[*]",
            "http://172.18.*.*:5173",
            "http://172.18.*.*:[*]",
            "http://172.19.*.*:5173",
            "http://172.19.*.*:[*]",
            "http://172.20.*.*:5173",
            "http://172.20.*.*:[*]",
            "http://172.21.*.*:5173",
            "http://172.21.*.*:[*]",
            "http://172.22.*.*:5173",
            "http://172.22.*.*:[*]",
            "http://172.23.*.*:5173",
            "http://172.23.*.*:[*]",
            "http://172.24.*.*:5173",
            "http://172.24.*.*:[*]",
            "http://172.25.*.*:5173",
            "http://172.25.*.*:[*]",
            "http://172.26.*.*:5173",
            "http://172.26.*.*:[*]",
            "http://172.27.*.*:5173",
            "http://172.27.*.*:[*]",
            "http://172.28.*.*:5173",
            "http://172.28.*.*:[*]",
            "http://172.29.*.*:5173",
            "http://172.29.*.*:[*]",
            "http://172.30.*.*:5173",
            "http://172.30.*.*:[*]",
            "http://172.31.*.*:5173",
            "http://172.31.*.*:[*]",
            "http://localhost:8080",
            "http://127.0.0.1:8080"
    );

    private final WebSocketAuthChannelInterceptor authChannelInterceptor;
    private final WebSocketAuthHandshakeInterceptor authHandshakeInterceptor;
    private final String[] allowedOriginPatterns;

    public WebSocketConfig(
            WebSocketAuthChannelInterceptor authChannelInterceptor,
            WebSocketAuthHandshakeInterceptor authHandshakeInterceptor,
            @Value("${game.websocket.allowed-origin-patterns:#{T(com.xiuxian.game.config.WebSocketConfig).DEFAULT_ALLOWED_ORIGIN_PATTERNS}}") String allowedOriginPatterns
    ) {
        this.authChannelInterceptor = authChannelInterceptor;
        this.authHandshakeInterceptor = authHandshakeInterceptor;
        this.allowedOriginPatterns = allowedOriginPatterns.split("\\s*,\\s*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws-native")
                .addInterceptors(authHandshakeInterceptor)
                .setAllowedOriginPatterns(allowedOriginPatterns);
        registry.addEndpoint("/ws")
                .addInterceptors(authHandshakeInterceptor)
                .setAllowedOriginPatterns(allowedOriginPatterns)
                .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authChannelInterceptor);
    }
}
