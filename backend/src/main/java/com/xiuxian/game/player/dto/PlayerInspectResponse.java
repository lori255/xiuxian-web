package com.xiuxian.game.player.dto;

import java.util.List;

public record PlayerInspectResponse(
        Long playerId,
        String nickname,
        String spiritRoot,
        String realm,
        Integer realmLevel,
        Integer hp,
        Integer maxHp,
        Integer mp,
        Integer maxMp,
        Integer attack,
        Integer defense,
        Integer powerScore,
        List<EquipmentResponse> equipment
) {
}
