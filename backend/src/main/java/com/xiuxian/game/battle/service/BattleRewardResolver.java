package com.xiuxian.game.battle.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.realm.service.RealmService;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

@Component
public class BattleRewardResolver {

    private final DropTableParser dropTableParser;
    private final RewardService rewardService;
    private final ObjectMapper objectMapper;
    private final WorldService worldService;
    private final RealmService realmService;

    public BattleRewardResolver(
            DropTableParser dropTableParser,
            RewardService rewardService,
            ObjectMapper objectMapper,
            WorldService worldService,
            RealmService realmService
    ) {
        this.dropTableParser = dropTableParser;
        this.rewardService = rewardService;
        this.objectMapper = objectMapper;
        this.worldService = worldService;
        this.realmService = realmService;
    }

    public RewardSummary grantWinner(Long playerId, NpcTemplate npcTemplate) {
        WorldStateResponse worldState = worldService.today();
        return rewardService.grant(
                playerId,
                buildRewardJson(npcTemplate, worldState),
                "BATTLE",
                npcTemplate.getCode(),
                worldState.battleRewardMultiplier()
        );
    }

    String buildRewardJson(NpcTemplate npcTemplate) {
        return buildRewardJson(npcTemplate, worldService.today());
    }

    String buildRewardJson(NpcTemplate npcTemplate, WorldStateResponse worldState) {
        // 经验计算：基础值 × (境界序号 + 1) × 境界层数
        // 炼气1层(realm=0): 80 × 1 × 1 = 80
        // 筑基1层(realm=1): 80 × 2 × 1 = 160
        // 金丹2层(realm=2): 80 × 3 × 2 = 480
        // 元婴1层(realm=3): 80 × 4 × 1 = 320
        int realmIndex = realmService.getRealmOrder(npcTemplate.getRealm());
        int realmLevel = Math.max(1, npcTemplate.getRealmLevel());
        long exp = 80L * (realmIndex + 1) * realmLevel;
        long spiritStone = 20L * (realmIndex + 1) * realmLevel;

        List<BattleRewardItem> items = new ArrayList<>();
        for (DropSpec drop : dropTableParser.parse(npcTemplate.getDropTableJson())) {
            if ("SPIRIT_STONE".equals(drop.item())) {
                spiritStone += ThreadLocalRandom.current().nextInt(drop.min(), drop.max() + 1);
                continue;
            }
            if (ThreadLocalRandom.current().nextDouble() <= adjustedDropChance(drop.chance(), worldState)) {
                items.add(new BattleRewardItem(drop.item(), drop.quantity()));
            }
        }
        try {
            return objectMapper.writeValueAsString(new BattleRewardSpec(exp, spiritStone, items));
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战斗奖励保存失败");
        }
    }

    private double adjustedDropChance(double baseChance, WorldStateResponse worldState) {
        BigDecimal multiplier = worldState == null || worldState.rareDropChanceMultiplier() == null
                ? BigDecimal.ONE
                : worldState.rareDropChanceMultiplier();
        return Math.max(0.0D, Math.min(1.0D, BigDecimal.valueOf(baseChance).multiply(multiplier).doubleValue()));
    }
}

record BattleRewardSpec(long exp, long spiritStone, List<BattleRewardItem> items) {
}

record BattleRewardItem(String code, int quantity) {
}
