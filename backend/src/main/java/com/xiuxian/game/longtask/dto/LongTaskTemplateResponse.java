package com.xiuxian.game.longtask.dto;

import java.util.List;

public record LongTaskTemplateResponse(
        String code,
        String name,
        String taskType,
        int durationMinutes,
        String costJson,
        String rewardJson,
        String slotType,
        List<LongTaskDurationOptionResponse> durationOptions,
        boolean available,
        String lockedReason
) {
}
