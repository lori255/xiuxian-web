package com.xiuxian.game.exploration.dto;

import com.xiuxian.game.progression.dto.GameResultCardResponse;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record ExploreResolveResponse(
        String eventName,
        String choiceLabel,
        Boolean success,
        List<String> narrative,
        List<String> messages,
        RewardSummary reward,
        PlayerProfileResponse player,
        GameResultCardResponse resultCard
) {
}
