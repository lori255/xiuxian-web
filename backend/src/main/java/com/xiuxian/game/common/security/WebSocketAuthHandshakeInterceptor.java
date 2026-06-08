package com.xiuxian.game.common.security;

import java.util.Map;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

/**
 * WebSocket 握手拦截器
 *
 * 注意：此拦截器当前为空实现，实际的认证逻辑在 {@link WebSocketAuthChannelInterceptor} 中处理。
 *
 * 设计说明：
 * - beforeHandshake: 直接返回 true，允许所有握手请求建立 WebSocket 连接
 * - 实际认证延迟到 STOMP CONNECT 帧时进行（由 WebSocketAuthChannelInterceptor 处理）
 * - 这样设计的好处是可以在 STOMP 层面统一处理认证、订阅授权等逻辑
 *
 * 如果需要在握手阶段进行预检（如 origin 验证、token 预检），可以在此处实现。
 * 当前 origin 验证由 WebSocketConfig.setAllowedOriginPatterns() 配置。
 */
@Component
public class WebSocketAuthHandshakeInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
    ) {
        // 允许所有握手请求，实际认证在 STOMP CONNECT 时进行
        return true;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
    ) {
        // 握手完成后无需额外处理
    }
}
