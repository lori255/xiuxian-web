package com.xiuxian.game.longtask.dto;

public record LongTaskDurationOptionResponse(
        String tier,
        String label,
        String description,
        int durationMinutes,
        String costJson,
        String rewardJson
) {
}
