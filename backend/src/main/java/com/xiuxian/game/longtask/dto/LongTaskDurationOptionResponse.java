package com.xiuxian.game.longtask.dto;

import com.xiuxian.game.reward.model.RulePreviewItem;
import java.util.List;

public record LongTaskDurationOptionResponse(
        String tier,
        String label,
        String description,
        int durationMinutes,
        List<RulePreviewItem> costPreview,
        List<RulePreviewItem> rewardPreview
) {
}
