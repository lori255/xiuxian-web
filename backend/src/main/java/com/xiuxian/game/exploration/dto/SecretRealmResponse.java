package com.xiuxian.game.exploration.dto;

import java.time.LocalDateTime;
import java.util.List;

public record SecretRealmResponse(
        Long runId,
        String realmCode,
        String realmName,
        Long nodeId,
        String nodeName,
        String entranceText,
        Integer currentStep,
        Integer stepCount,
        String status,
        String currentTitle,
        String currentType,
        Integer pendingStep,
        String battleRoomId,
        String rewardsJson,
        Boolean firstClearAvailable,
        Boolean canContinue,
        Boolean canRetreat,
        Boolean canClaim,
        LocalDateTime expiresAt,
        List<String> messages
) {
}
