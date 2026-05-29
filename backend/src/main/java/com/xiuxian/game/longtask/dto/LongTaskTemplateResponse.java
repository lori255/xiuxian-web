package com.xiuxian.game.longtask.dto;

public record LongTaskTemplateResponse(
        String code,
        String name,
        String taskType,
        int durationMinutes,
        String costJson,
        String rewardJson,
        String slotType,
        boolean available,
        String lockedReason
) {
}
