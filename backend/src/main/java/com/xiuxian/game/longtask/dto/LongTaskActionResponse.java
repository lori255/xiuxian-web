package com.xiuxian.game.longtask.dto;

import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record LongTaskActionResponse(
        PlayerLongTaskResponse task,
        RewardSummary reward,
        PlayerProfileResponse player,
        List<String> messages
) {
}
