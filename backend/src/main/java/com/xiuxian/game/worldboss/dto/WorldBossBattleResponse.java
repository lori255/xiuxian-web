package com.xiuxian.game.worldboss.dto;

import com.xiuxian.game.battle.model.BattleRoom;

public record WorldBossBattleResponse(
        BattleRoom battle,
        WorldBossCurrentResponse boss,
        String notice
) {
}
