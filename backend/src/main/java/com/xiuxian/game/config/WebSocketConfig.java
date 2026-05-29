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

    private final WebSocketAuthChannelInterceptor authChannelInterceptor;
    private final WebSocketAuthHandshakeInterceptor authHandshakeInterceptor;
    private final String[] allowedOriginPatterns;

    public WebSocketConfig(
            WebSocketAuthChannelInterceptor authChannelInterceptor,
            WebSocketAuthHandshakeInterceptor authHandshakeInterceptor,
            @Value("${game.websocket.allowed-origin-patterns:http://localhost:5173,http://localhost:8080}") String allowedOriginPatterns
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
