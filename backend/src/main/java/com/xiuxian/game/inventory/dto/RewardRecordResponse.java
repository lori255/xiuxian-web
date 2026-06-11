package com.xiuxian.game.inventory.dto;

import com.xiuxian.game.reward.model.RulePreviewItem;
import java.time.LocalDateTime;
import java.util.List;

public record RewardRecordResponse(
        Long id,
        String sourceType,
        String sourceTypeName,
        String sourceId,
        String sourceName,
        List<RulePreviewItem> targets,
        LocalDateTime createdAt
) {
}
