package com.xiuxian.game.common.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.chat.service.ChatPresenceService;
import com.xiuxian.game.common.web.BusinessException;
import java.security.Principal;
import java.util.Map;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final String BATTLE_QUEUE_PREFIX = "/user/queue/battle/";
    private final JwtService jwtService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final ChatPresenceService chatPresenceService;

    public WebSocketAuthChannelInterceptor(
            JwtService jwtService,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            ChatPresenceService chatPresenceService
    ) {
        this.jwtService = jwtService;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.chatPresenceService = chatPresenceService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticate(accessor);
        }
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscription(accessor);
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String authorization = firstHeader(accessor, "Authorization");
        Long playerId;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            playerId = jwtService.requirePlayerId(authorization);
        } else {
            playerId = playerIdFromSession(accessor);
            if (playerId == null) {
                playerId = jwtService.requirePlayerIdFromToken(firstHeader(accessor, "access_token"));
            }
        }
        accessor.setUser(new WebSocketPlayerPrincipal(playerId));
        chatPresenceService.connected(playerId);
    }

    private Long playerIdFromSession(StompHeaderAccessor accessor) {
        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes == null) {
            return null;
        }
        Object playerId = sessionAttributes.get("playerId");
        if (playerId instanceof Long value) {
            return value;
        }
        if (playerId instanceof Number value) {
            return value.longValue();
        }
        return null;
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        Principal user = accessor.getUser();
        if (!(user instanceof WebSocketPlayerPrincipal principal)) {
            throw new MessagingException("WebSocket 未认证");
        }
        String destination = accessor.getDestination();
        if (destination == null || destination.isBlank()) {
            throw new MessagingException("订阅地址不能为空");
        }
        if (destination.startsWith("/topic/battle/")) {
            throw new MessagingException("战斗订阅必须使用用户队列");
        }
        if (!destination.startsWith(BATTLE_QUEUE_PREFIX)) {
            return;
        }
        String roomId = destination.substring(BATTLE_QUEUE_PREFIX.length());
        if (roomId.isBlank()) {
            throw new MessagingException("战斗房间不能为空");
        }
        if (!isBattleOwner(principal.playerId(), roomId)) {
            throw new MessagingException("无权订阅该战斗");
        }
    }

    private boolean isBattleOwner(Long playerId, String roomId) {
        String rawRoom = redisTemplate.opsForValue().get("battle:" + roomId);
        if (rawRoom == null) {
            throw new MessagingException("战斗房间不存在或已过期");
        }
        try {
            JsonNode room = objectMapper.readTree(rawRoom);
            JsonNode owner = room.get("playerId");
            JsonNode defender = room.get("defenderPlayerId");
            return isSameId(owner, playerId) || isSameId(defender, playerId);
        } catch (Exception exception) {
            throw new MessagingException("战斗状态损坏", exception);
        }
    }

    private boolean isSameId(JsonNode node, Long playerId) {
        if (node == null || node.isNull() || playerId == null) {
            return false;
        }
        if (node.isNumber()) {
            return node.asLong() == playerId;
        }
        if (!node.isTextual()) {
            return false;
        }
        try {
            return Long.parseLong(node.asText()) == playerId;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private String firstHeader(StompHeaderAccessor accessor, String name) {
        try {
            return accessor.getFirstNativeHeader(name);
        } catch (BusinessException exception) {
            throw exception;
        }
    }
}
