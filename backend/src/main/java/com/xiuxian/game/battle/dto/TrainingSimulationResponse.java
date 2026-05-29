package com.xiuxian.game.battle.dto;

import java.util.List;

public record TrainingSimulationResponse(
        Long npcTemplateId,
        String npcName,
        Integer playerPowerScore,
        Integer npcPowerScore,
        Integer estimatedWinRate,
        Integer estimatedRounds,
        String recommendationLevel,
        String recommendation,
        List<String> narrative
) {
}
