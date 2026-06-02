package com.xiuxian.game.chat.service;

import com.xiuxian.game.common.security.WebSocketPlayerPrincipal;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
public class WebSocketPresenceListener {

    private final ChatPresenceService chatPresenceService;

    public WebSocketPresenceListener(ChatPresenceService chatPresenceService) {
        this.chatPresenceService = chatPresenceService;
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        if (event.getUser() instanceof WebSocketPlayerPrincipal principal) {
            chatPresenceService.disconnected(principal.playerId());
        }
    }
}
