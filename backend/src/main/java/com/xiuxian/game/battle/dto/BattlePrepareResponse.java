package com.xiuxian.game.battle.dto;

import java.util.List;

public record BattlePrepareResponse(
        Long npcTemplateId,
        String npcName,
        String realmText,
        Integer playerPowerScore,
        Integer npcPowerScore,
        Integer estimatedWinRate,
        String recommendationLevel,
        String recommendation,
        String sourceType,
        String sourceName,
        List<String> preparationHints,
        List<String> failureBranches,
        List<String> retreatCosts,
        List<String> linkedSystems
) {
}
