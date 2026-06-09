package com.xiuxian.game.realtime.service;

import com.xiuxian.game.realtime.dto.RealtimeEventResponse;
import java.util.LinkedHashSet;
import java.util.Set;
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
        if (types == null) {
            return;
        }
        Set<String> distinctTypes = new LinkedHashSet<>();
        for (String type : types) {
            if (type != null && !type.isBlank()) {
                distinctTypes.add(type);
            }
        }
        for (String type : distinctTypes) {
            sendToPlayer(playerId, type);
        }
    }

    /** 玩家档案已变更：左侧状态栏和角色面板应刷新。 */
    public void sendPlayerChanged(Long playerId, String... relatedTypes) {
        sendToPlayer(playerId, prepend(PLAYER_UPDATED, relatedTypes));
    }

    /** 玩家档案和背包均已变更：用于奖励、用药、装备、材料消耗等高频路径。 */
    public void sendPlayerInventoryChanged(Long playerId, String... relatedTypes) {
        sendPlayerChanged(playerId, prepend(INVENTORY_UPDATED, relatedTypes));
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

    private String[] prepend(String firstType, String... relatedTypes) {
        int relatedLength = relatedTypes == null ? 0 : relatedTypes.length;
        String[] types = new String[relatedLength + 1];
        types[0] = firstType;
        if (relatedLength > 0) {
            System.arraycopy(relatedTypes, 0, types, 1, relatedLength);
        }
        return types;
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
