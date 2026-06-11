package com.xiuxian.game.longtask.dto;

import com.xiuxian.game.reward.model.RulePreviewItem;
import java.util.List;

public record LongTaskTemplateResponse(
        String code,
        String name,
        String taskType,
        int durationMinutes,
        List<RulePreviewItem> costPreview,
        List<RulePreviewItem> rewardPreview,
        String slotType,
        List<LongTaskDurationOptionResponse> durationOptions,
        boolean available,
        String lockedReason
) {
}
