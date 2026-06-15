package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.drop.model.DropRollItemResult;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BattleNpcDropRewardServiceTest {

    private DropRuleMapper dropRuleMapper;
    private DropService dropService;
    private RewardGrantExecutor rewardGrantExecutor;
    private RealmService realmService;
    private BattleNpcDropRewardService service;

    @BeforeEach
    void setUp() {
        dropRuleMapper = mock(DropRuleMapper.class);
        dropService = mock(DropService.class);
        rewardGrantExecutor = mock(RewardGrantExecutor.class);
        realmService = mock(RealmService.class);
        service = new BattleNpcDropRewardService(
                dropRuleMapper,
                dropService,
                new DropRewardAdapter(),
                rewardGrantExecutor,
                realmService,
                com.xiuxian.game.support.GameConfigStub.create()
        );
    }

    @Test
    void npcWithoutDropRuleStillGrantsBaseExpAndSpiritStone() {
        when(dropRuleMapper.countEnabledRulesByOwner("NPC", 3001L)).thenReturn(0);
        when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);
        RewardSummary summary = new RewardSummary(90, 23, List.of(), List.of("获得修为 90", "获得灵石 23"));
        AtomicReference<RewardGrantCommand> commandRef = new AtomicReference<>();
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenAnswer(invocation -> {
            commandRef.set(invocation.getArgument(0));
            return summary;
        });

        RewardSummary result = service.grantWithDropRules(42L, npc(), worldState());

        assertThat(result).isSameAs(summary);
        verify(dropService, never()).roll(any(), any(), any());
        // 基础奖励按境界与世界倍率计算：exp 80×1.125=90，灵石 20×1.125=22.5→23
        assertThat(commandRef.get().targets())
                .extracting(RewardGrantTargetCommand::targetType, RewardGrantTargetCommand::targetCode, RewardGrantTargetCommand::quantity)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("STAT", "EXP", 90),
                        org.assertj.core.groups.Tuple.tuple("CURRENCY", "SPIRIT_STONE", 23)
                );
    }

    @Test
    void npcRuleGrantsBaseRewardsAndDropItemsThroughExecutor() {
        when(dropRuleMapper.countEnabledRulesByOwner("NPC", 3001L)).thenReturn(1);
        when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);
        when(dropService.roll(eq("NPC"), eq(3001L), any())).thenReturn(new DropRollResult(
                "NPC",
                3001L,
                "WILD_WOLF_DEMON",
                List.of(
                        new DropRollItemResult("ITEM", 6101L, "WOLF_FANG", 2, "BOUND", 6301L, 6311L, "INDEPENDENT"),
                        new DropRollItemResult("CURRENCY", null, "SPIRIT_STONE", 5, null, 6301L, 6312L, "INDEPENDENT")
                )
        ));
        RewardSummary summary = new RewardSummary(90, 28, List.of("狼妖獠牙 x2"), List.of("获得修为 90", "获得灵石 28"));
        AtomicReference<RewardGrantCommand> commandRef = new AtomicReference<>();
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenAnswer(invocation -> {
            commandRef.set(invocation.getArgument(0));
            return summary;
        });

        RewardSummary result = service.grantWithDropRules(42L, npc(), worldState());

        assertThat(result).isSameAs(summary);
        RewardGrantCommand command = commandRef.get();
        assertThat(command.playerId()).isEqualTo(42L);
        assertThat(command.sourceType()).isEqualTo("BATTLE");
        assertThat(command.sourceId()).isEqualTo("WILD_WOLF_DEMON");
        assertThat(command.targets())
                .extracting(RewardGrantTargetCommand::targetType, RewardGrantTargetCommand::targetCode, RewardGrantTargetCommand::quantity)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("STAT", "EXP", 90),
                        org.assertj.core.groups.Tuple.tuple("CURRENCY", "SPIRIT_STONE", 28),
                        org.assertj.core.groups.Tuple.tuple("ITEM", "WOLF_FANG", 2)
                );
        assertThat(command.targets().get(2).sourceRuleId()).isEqualTo(6301L);
        assertThat(command.targets().get(2).sourceRuleItemId()).isEqualTo(6311L);
        assertThat(command.targets().get(2).sourceDropMode()).isEqualTo("INDEPENDENT");
    }

    @Test
    void itemQuantityIsNotMultipliedByBattleRewardMultiplier() {
        when(dropRuleMapper.countEnabledRulesByOwner("NPC", 3001L)).thenReturn(1);
        when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);
        when(dropService.roll(eq("NPC"), eq(3001L), any())).thenReturn(new DropRollResult(
                "NPC",
                3001L,
                "WILD_WOLF_DEMON",
                List.of(new DropRollItemResult("ITEM", 6101L, "WOLF_FANG", 2, null, 6301L, 6311L, "INDEPENDENT"))
        ));
        AtomicReference<RewardGrantCommand> commandRef = new AtomicReference<>();
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenAnswer(invocation -> {
            commandRef.set(invocation.getArgument(0));
            return new RewardSummary(90, 23, List.of("狼妖獠牙 x2"), List.of("获得物品 狼妖獠牙 x2"));
        });

        service.grantWithDropRules(42L, npc(), worldState());

        assertThat(commandRef.get().targets())
                .filteredOn(target -> "ITEM".equals(target.targetType()))
                .extracting(RewardGrantTargetCommand::quantity)
                .containsExactly(2);
    }

    @Test
    void dropChainExceptionPropagates() {
        when(dropRuleMapper.countEnabledRulesByOwner("NPC", 3001L)).thenReturn(1);
        when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);
        when(dropService.roll(eq("NPC"), eq(3001L), any())).thenThrow(new IllegalStateException("temporary drop failure"));

        assertThatThrownBy(() -> service.grantWithDropRules(42L, npc(), worldState()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("temporary drop failure");

        verify(rewardGrantExecutor, never()).grant(any());
    }

    @Test
    void existingNpcRuleWithEmptyRollStillGrantsBaseRewards() {
        when(dropRuleMapper.countEnabledRulesByOwner("NPC", 3001L)).thenReturn(1);
        when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);
        when(dropService.roll(eq("NPC"), eq(3001L), any())).thenReturn(DropRollResult.empty("NPC", 3001L));
        RewardSummary summary = new RewardSummary(90, 23, List.of(), List.of("获得修为 90", "获得灵石 23"));
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenReturn(summary);

        RewardSummary result = service.grantWithDropRules(42L, npc(), worldState());

        assertThat(result).isSameAs(summary);
        verify(rewardGrantExecutor).grant(any(RewardGrantCommand.class));
    }

    @Test
    void oversizedBattleRewardMultiplierFailsAsBusinessException() {
        when(dropRuleMapper.countEnabledRulesByOwner("NPC", 3001L)).thenReturn(0);
        when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);

        assertThatThrownBy(() -> service.grantWithDropRules(42L, npc(), worldState(BigDecimal.valueOf(Integer.MAX_VALUE))))
                .isInstanceOf(BusinessException.class)
                .hasMessage("战斗奖励数值配置过大");

        verify(rewardGrantExecutor, never()).grant(any());
    }

    private NpcTemplate npc() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(3001L);
        npc.setCode("WILD_WOLF_DEMON");
        npc.setRealm("QI_REFINING");
        npc.setRealmLevel(1);
        return npc;
    }

    private WorldStateResponse worldState() {
        return worldState(BigDecimal.valueOf(1.125));
    }

    private WorldStateResponse worldState(BigDecimal battleRewardMultiplier) {
        return new WorldStateResponse(
                LocalDate.now(),
                "BEAST_RESTLESS",
                "妖兽躁动",
                "战斗收益提升。",
                BigDecimal.ONE,
                battleRewardMultiplier,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.valueOf(1.25),
                LocalDateTime.now()
        );
    }
}
