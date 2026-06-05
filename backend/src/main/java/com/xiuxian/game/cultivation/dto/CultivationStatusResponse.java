package com.xiuxian.game.cultivation.dto;

import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record CultivationStatusResponse(
        PlayerProfileResponse player,
        long offlineSeconds,
        long gainedExp,
        double ratePerHour,
        double baseRatePerHour,
        int toxicityPenaltyPercent,
        List<BreakthroughMaterialResponse> breakthroughMaterials,
        String eventType,
        List<String> narrative,
        boolean settled,
        boolean inCultivation,
        boolean resting,
        String cultivationStartedAt,
        int recoveredHp,
        int recoveredMp
) {
}
