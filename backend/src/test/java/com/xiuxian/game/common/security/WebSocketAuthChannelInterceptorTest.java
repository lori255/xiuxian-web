package com.xiuxian.game.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.chat.service.ChatPresenceService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

class WebSocketAuthChannelInterceptorTest {

    private static final long PLAYER_ID = 1001L;
    private static final String ROOM_ID = "room-1";

    private JwtService jwtService;
    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private ChatPresenceService chatPresenceService;
    private WebSocketAuthChannelInterceptor interceptor;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        jwtService = new JwtService("xiuxian-game", "test-secret-for-websocket-auth-interceptor", 120);
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        chatPresenceService = mock(ChatPresenceService.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        interceptor = new WebSocketAuthChannelInterceptor(jwtService, redisTemplate, new ObjectMapper(), chatPresenceService);
    }

    @Test
    void connectBindsPlayerPrincipalFromBearerToken() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + jwtService.issueToken(PLAYER_ID, "tester"));
        accessor.setLeaveMutable(true);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(message, null);
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);

        assertThat(resultAccessor.getUser())
                .isInstanceOf(WebSocketPlayerPrincipal.class)
                .extracting(user -> ((WebSocketPlayerPrincipal) user).playerId())
                .isEqualTo(PLAYER_ID);
        verify(chatPresenceService).connected(PLAYER_ID);
    }

    @Test
    void connectBindsPlayerPrincipalFromHandshakeSession() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setSessionAttributes(Map.of("playerId", PLAYER_ID));
        accessor.setLeaveMutable(true);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(message, null);
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);

        assertThat(resultAccessor.getUser())
                .isInstanceOf(WebSocketPlayerPrincipal.class)
                .extracting(user -> ((WebSocketPlayerPrincipal) user).playerId())
                .isEqualTo(PLAYER_ID);
        verify(chatPresenceService).connected(PLAYER_ID);
    }

    @Test
    void battleSubscriptionRequiresRoomOwnership() {
        when(valueOperations.get("battle:" + ROOM_ID)).thenReturn("""
                {"roomId":"room-1","playerId":1001}
                """);
        StompHeaderAccessor accessor = subscribedAccessor(PLAYER_ID, "/user/queue/battle/" + ROOM_ID);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = interceptor.preSend(message, null);

        assertThat(result).isSameAs(message);
    }

    @Test
    void battleSubscriptionRejectsOtherPlayersRoom() {
        when(valueOperations.get("battle:" + ROOM_ID)).thenReturn("""
                {"roomId":"room-1","playerId":2002}
                """);
        StompHeaderAccessor accessor = subscribedAccessor(PLAYER_ID, "/user/queue/battle/" + ROOM_ID);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(MessagingException.class)
                .hasMessageContaining("无权订阅该战斗");
    }

    @Test
    void publicBattleTopicIsRejected() {
        StompHeaderAccessor accessor = subscribedAccessor(PLAYER_ID, "/topic/battle/" + ROOM_ID);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(MessagingException.class)
                .hasMessageContaining("战斗订阅必须使用用户队列");
    }

    private StompHeaderAccessor subscribedAccessor(long playerId, String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        accessor.setUser(new WebSocketPlayerPrincipal(playerId));
        return accessor;
    }
}
