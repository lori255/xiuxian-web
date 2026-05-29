package com.xiuxian.game.sect.dto;

public record SectTaskResponse(
        String code,
        String name,
        String taskType,
        String costJson,
        String rewardJson,
        Integer contribution,
        boolean completedToday
) {
}
