package com.xiuxian.game.exploration.dto;

import com.xiuxian.game.progression.dto.GameResultCardResponse;
import java.time.LocalDateTime;
import java.util.List;

public record EventChainResponse(
        Long id,
        String chainCode,
        String chainName,
        Long nodeId,
        String nodeName,
        Long tileId,
        Integer currentStep,
        Integer maxSteps,
        String status,
        String title,
        String content,
        List<String> linkedSystems,
        List<String> discoveredClues,
        List<EventChainChoiceResponse> choices,
        LocalDateTime expiresAt,
        List<String> messages,
        GameResultCardResponse resultCard
) {
}
