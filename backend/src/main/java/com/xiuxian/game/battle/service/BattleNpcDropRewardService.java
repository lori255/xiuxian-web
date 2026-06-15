package com.xiuxian.game.battle.service;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.drop.model.DropRollContext;
import com.xiuxian.game.drop.model.DropRollResult;
import com.xiuxian.game.drop.service.DropService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.realm.service.RealmService;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.reward.service.DropRewardAdapter;
import com.xiuxian.game.reward.service.RewardGrantExecutor;
import com.xiuxian.game.world.dto.WorldStateResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BattleNpcDropRewardService {

    private static final String OWNER_TYPE_NPC = "NPC";
    private static final String SOURCE_TYPE_BATTLE = "BATTLE";
    private static final String TARGET_TYPE_STAT = "STAT";
    private static final String TARGET_CODE_EXP = "EXP";
    private static final String TARGET_TYPE_CURRENCY = "CURRENCY";
    private static final String TARGET_CODE_SPIRIT_STONE = "SPIRIT_STONE";

    private final DropRuleMapper dropRuleMapper;
    private final DropService dropService;
    private final DropRewardAdapter dropRewardAdapter;
    private final RewardGrantExecutor rewardGrantExecutor;
    private final RealmService realmService;
    private final com.xiuxian.game.meta.service.GameConfigService gameConfigService;

    public BattleNpcDropRewardService(
            DropRuleMapper dropRuleMapper,
            DropService dropService,
            DropRewardAdapter dropRewardAdapter,
            RewardGrantExecutor rewardGrantExecutor,
            RealmService realmService,
            com.xiuxian.game.meta.service.GameConfigService gameConfigService
    ) {
        this.dropRuleMapper = dropRuleMapper;
        this.dropService = dropService;
        this.dropRewardAdapter = dropRewardAdapter;
        this.rewardGrantExecutor = rewardGrantExecutor;
        this.realmService = realmService;
        this.gameConfigService = gameConfigService;
    }

    /**
     * NPC 战斗奖励唯一入口：基础经验/灵石（按境界与世界倍率计算）+ NPC drop_rule 掉落。
     * 4.8 起无开关与旧 drop_table_json fallback：NPC 无掉落规则时只发基础奖励。
     */
    public RewardSummary grantWithDropRules(Long playerId, NpcTemplate npcTemplate, WorldStateResponse worldState) {
        if (npcTemplate == null || npcTemplate.getId() == null) {
            return new RewardSummary(0L, 0L, List.of(), List.of());
        }
        List<RewardGrantTargetCommand> dropTargets = List.of();
        if (dropRuleMapper.countEnabledRulesByOwner(OWNER_TYPE_NPC, npcTemplate.getId()) > 0) {
            DropRollResult rollResult = dropService.roll(
                    OWNER_TYPE_NPC,
                    npcTemplate.getId(),
                    new DropRollContext(playerId, npcTemplate.getRealm(), null, null)
            );
            dropTargets = dropRewardAdapter.toRewardTargets(rollResult);
        }
        RewardGrantCommand command = new RewardGrantCommand(
                playerId,
                SOURCE_TYPE_BATTLE,
                npcTemplate.getCode(),
                "NPC battle drop",
                battleTargets(npcTemplate, worldState, dropTargets)
        );
        return rewardGrantExecutor.grant(command);
    }

    private List<RewardGrantTargetCommand> battleTargets(
            NpcTemplate npcTemplate,
            WorldStateResponse worldState,
            List<RewardGrantTargetCommand> dropTargets
    ) {
        List<RewardGrantTargetCommand> targets = new ArrayList<>();
        targets.add(baseTarget(npcTemplate, TARGET_TYPE_STAT, TARGET_CODE_EXP, scaled(baseExp(npcTemplate), worldState)));
        targets.add(baseTarget(npcTemplate, TARGET_TYPE_CURRENCY, TARGET_CODE_SPIRIT_STONE, scaled(rawSpiritStone(npcTemplate, dropTargets), worldState)));
        for (RewardGrantTargetCommand target : dropTargets) {
            if (TARGET_TYPE_CURRENCY.equals(target.targetType()) && TARGET_CODE_SPIRIT_STONE.equals(target.targetCode())) {
                continue;
            }
            targets.add(target);
        }
        return List.copyOf(targets);
    }

    private long baseExp(NpcTemplate npcTemplate) {
        long perRealmLevel = gameConfigService.longValue("battle.npc_drop.base_exp_per_realm_level", 80L);
        return perRealmLevel * (realmIndex(npcTemplate) + 1) * realmLevel(npcTemplate);
    }

    private long rawSpiritStone(NpcTemplate npcTemplate, List<RewardGrantTargetCommand> dropTargets) {
        long perRealmLevel = gameConfigService.longValue("battle.npc_drop.base_spirit_stone_per_realm_level", 20L);
        long spiritStone = perRealmLevel * (realmIndex(npcTemplate) + 1) * realmLevel(npcTemplate);
        for (RewardGrantTargetCommand target : dropTargets) {
            if (TARGET_TYPE_CURRENCY.equals(target.targetType())
                    && TARGET_CODE_SPIRIT_STONE.equals(target.targetCode())
                    && target.quantity() != null
                    && target.quantity() > 0) {
                spiritStone += target.quantity();
            }
        }
        return spiritStone;
    }

    private int realmIndex(NpcTemplate npcTemplate) {
        return realmService.getRealmOrder(npcTemplate.getRealm());
    }

    private int realmLevel(NpcTemplate npcTemplate) {
        return Math.max(1, npcTemplate.getRealmLevel() == null ? 1 : npcTemplate.getRealmLevel());
    }

    private int scaled(long value, WorldStateResponse worldState) {
        BigDecimal multiplier = worldState == null || worldState.battleRewardMultiplier() == null
                ? BigDecimal.ONE
                : worldState.battleRewardMultiplier();
        try {
            return BigDecimal.valueOf(value)
                    .multiply(multiplier)
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValueExact();
        } catch (ArithmeticException exception) {
            throw new BusinessException("战斗奖励数值配置过大", "BATTLE_REWARD_TOO_LARGE");
        }
    }

    private RewardGrantTargetCommand baseTarget(NpcTemplate npcTemplate, String targetType, String targetCode, int quantity) {
        return new RewardGrantTargetCommand(
                OWNER_TYPE_NPC,
                npcTemplate.getId(),
                npcTemplate.getCode(),
                targetType,
                null,
                targetCode,
                quantity,
                null,
                null,
                null,
                null
        );
    }
}
