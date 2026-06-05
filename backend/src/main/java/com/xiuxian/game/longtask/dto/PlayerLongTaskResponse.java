package com.xiuxian.game.longtask.dto;

import java.time.LocalDateTime;

public record PlayerLongTaskResponse(
        String id,
        String templateCode,
        String name,
        String taskType,
        String status,
        String slotType,
        String durationTier,
        String costJson,
        String rewardJson,
        LocalDateTime startedAt,
        LocalDateTime finishAt,
        LocalDateTime claimedAt,
        LocalDateTime canceledAt,
        long remainingSeconds
) {
}
