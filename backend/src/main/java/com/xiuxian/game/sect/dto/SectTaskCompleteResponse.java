package com.xiuxian.game.sect.dto;

import com.xiuxian.game.inventory.dto.RewardSummary;

public record SectTaskCompleteResponse(
        SectTaskResponse task,
        RewardSummary reward,
        SectMemberResponse member,
        SectResponse sect
) {
}
