package com.xiuxian.game.progression.dto;

import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.dto.PlayerProfileResponse;

public record ClaimTaskResponse(
        DailyTaskResponse task,
        RewardSummary reward,
        PlayerProfileResponse player
) {
}
