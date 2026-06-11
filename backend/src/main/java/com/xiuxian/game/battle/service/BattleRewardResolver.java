package com.xiuxian.game.battle.service;

import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.world.service.WorldService;
import org.springframework.stereotype.Component;

@Component
public class BattleRewardResolver {

    private final WorldService worldService;
    private final BattleNpcDropRewardService battleNpcDropRewardService;

    public BattleRewardResolver(
            WorldService worldService,
            BattleNpcDropRewardService battleNpcDropRewardService
    ) {
        this.worldService = worldService;
        this.battleNpcDropRewardService = battleNpcDropRewardService;
    }

    public RewardSummary grantWinner(Long playerId, NpcTemplate npcTemplate) {
        return battleNpcDropRewardService.grantWithDropRules(playerId, npcTemplate, worldService.today());
    }
}
