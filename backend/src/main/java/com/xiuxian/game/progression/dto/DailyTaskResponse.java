package com.xiuxian.game.progression.dto;

public record DailyTaskResponse(
        String code,
        String name,
        String taskType,
        Integer progress,
        Integer targetCount,
        Boolean completed,
        Boolean claimed,
        String rewardJson,
        String recommendationTitle,
        String routeTarget,
        String shortDesc
) {
}
