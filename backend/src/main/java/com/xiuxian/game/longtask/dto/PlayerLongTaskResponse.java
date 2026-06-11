package com.xiuxian.game.longtask.dto;

import com.xiuxian.game.reward.model.RulePreviewItem;
import java.time.LocalDateTime;
import java.util.List;

public record PlayerLongTaskResponse(
        String id,
        String templateCode,
        String name,
        String taskType,
        String status,
        String slotType,
        String durationTier,
        List<RulePreviewItem> costPreview,
        List<RulePreviewItem> rewardPreview,
        LocalDateTime startedAt,
        LocalDateTime finishAt,
        LocalDateTime claimedAt,
        LocalDateTime canceledAt,
        long remainingSeconds
) {
}
