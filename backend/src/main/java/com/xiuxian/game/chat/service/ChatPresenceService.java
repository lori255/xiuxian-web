package com.xiuxian.game.chat.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class ChatPresenceService {

    private final ConcurrentHashMap<Long, AtomicInteger> sessionsByPlayer = new ConcurrentHashMap<>();
    private final ApplicationEventPublisher eventPublisher;

    public ChatPresenceService(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void connected(Long playerId) {
        if (playerId == null) {
            return;
        }
        int sessions = sessionsByPlayer.computeIfAbsent(playerId, ignored -> new AtomicInteger()).incrementAndGet();
        if (sessions == 1) {
            eventPublisher.publishEvent(new ChatPresenceChangedEvent(playerId, true));
        }
    }

    public void disconnected(Long playerId) {
        if (playerId == null) {
            return;
        }
        AtomicInteger counter = sessionsByPlayer.get(playerId);
        if (counter == null) {
            return;
        }
        int sessions = counter.decrementAndGet();
        if (sessions <= 0) {
            sessionsByPlayer.remove(playerId);
            eventPublisher.publishEvent(new ChatPresenceChangedEvent(playerId, false));
        }
    }

    public boolean isOnline(Long playerId) {
        AtomicInteger counter = sessionsByPlayer.get(playerId);
        return counter != null && counter.get() > 0;
    }

    public Set<Long> onlinePlayerIds() {
        return Set.copyOf(sessionsByPlayer.keySet());
    }
}
