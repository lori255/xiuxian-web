package com.xiuxian.game.chat.service;

import com.xiuxian.game.realtime.service.RealtimeEventService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ChatPresenceRealtimeListener {

    private final RealtimeEventService realtimeEventService;

    public ChatPresenceRealtimeListener(RealtimeEventService realtimeEventService) {
        this.realtimeEventService = realtimeEventService;
    }

    @EventListener
    public void onPresenceChanged(ChatPresenceChangedEvent event) {
        realtimeEventService.broadcast(
                RealtimeEventService.CHAT_PRESENCE_UPDATED,
                "chat",
                event.online() ? "online" : "offline"
        );
    }
}
