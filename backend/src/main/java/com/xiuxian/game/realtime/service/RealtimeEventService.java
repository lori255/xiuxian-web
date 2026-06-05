package com.xiuxian.game.realtime.service;

import com.xiuxian.game.realtime.dto.RealtimeEventResponse;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class RealtimeEventService {

    public static final String PLAYER_UPDATED = "PLAYER_UPDATED";
    public static final String INVENTORY_UPDATED = "INVENTORY_UPDATED";
    public static final String LONG_TASK_UPDATED = "LONG_TASK_UPDATED";
    public static final String GOALS_UPDATED = "GOALS_UPDATED";
    public static final String ACHIEVEMENTS_UPDATED = "ACHIEVEMENTS_UPDATED";
    public static final String SECT_UPDATED = "SECT_UPDATED";
    public static final String EXPLORE_UPDATED = "EXPLORE_UPDATED";
    public static final String FACILITY_UPDATED = "FACILITY_UPDATED";
    public static final String MARKET_UPDATED = "MARKET_UPDATED";
    public static final String RANKING_UPDATED = "RANKING_UPDATED";
    public static final String WORLD_BOSS_UPDATED = "WORLD_BOSS_UPDATED";
    public static final String CHAT_PRIVATE_UPDATED = "CHAT_PRIVATE_UPDATED";
    public static final String CHAT_PRESENCE_UPDATED = "CHAT_PRESENCE_UPDATED";
    public static final String BATTLE_CHALLENGE_INVITE = "BATTLE_CHALLENGE_INVITE";
    public static final String BATTLE_CHALLENGE_UPDATED = "BATTLE_CHALLENGE_UPDATED";

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimeEventService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void sendToPlayer(Long playerId, String type) {
        sendToPlayer(playerId, type, type, "");
    }

    /** 一次推送多个事件类型，供各模块的“刷新面板”聚合通知使用。 */
    public void sendToPlayer(Long playerId, String... types) {
        for (String type : types) {
            sendToPlayer(playerId, type);
        }
    }

    public void sendToPlayer(Long playerId, String type, String resource, String message) {
        if (playerId == null) {
            return;
        }
        publishAfterCommit(() -> messagingTemplate.convertAndSendToUser(
                String.valueOf(playerId),
                "/queue/events",
                new RealtimeEventResponse(type, "PLAYER", resource, message == null ? "" : message)
        ));
    }

    public void broadcast(String type, String resource, String message) {
        publishAfterCommit(() -> messagingTemplate.convertAndSend(
                "/topic/events",
                new RealtimeEventResponse(type, "PUBLIC", resource, message == null ? "" : message)
        ));
    }

    private void publishAfterCommit(Runnable publisher) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            publisher.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                publisher.run();
            }
        });
    }
}
