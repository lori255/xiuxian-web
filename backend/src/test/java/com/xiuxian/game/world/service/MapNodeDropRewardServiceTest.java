package com.xiuxian.game.world.service;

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
import com.xiuxian.game.drop.model.DropRollContext;
import com.xiuxian.game.drop.model.DropRollItemResult;
import com.xiuxian.game.drop.model.DropRollResult;
import com.xiuxian.game.drop.service.DropService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.reward.service.DropRewardAdapter;
import com.xiuxian.game.reward.service.RewardGrantExecutor;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MapNodeDropRewardServiceTest {

    private DropRuleMapper dropRuleMapper;
    private DropService dropService;
    private RewardGrantExecutor rewardGrantExecutor;
    private MapNodeDropRewardService service;

    @BeforeEach
    void setUp() {
        dropRuleMapper = mock(DropRuleMapper.class);
        dropService = mock(DropService.class);
        rewardGrantExecutor = mock(RewardGrantExecutor.class);
        service = new MapNodeDropRewardService(
                dropRuleMapper,
                dropService,
                new DropRewardAdapter(),
                rewardGrantExecutor,
                mock(com.xiuxian.game.player.service.PlayerService.class)
        );
    }

    @Test
    void missingChannelRuleThrowsGatherRewardMissing() {
        when(dropRuleMapper.countEnabledRulesByOwnerAndChannel("MAP_NODE", 15003L, "GATHER")).thenReturn(0);

        assertThatThrownBy(() -> service.grantWithDropRules(42L, node(), "GATHER", "GATHER", 18))
                .isInstanceOf(BusinessException.class)
                .hasMessage("此地暂未配置采集产物")
                .extracting("code")
                .isEqualTo("WORLD_GATHER_REWARD_MISSING");

        verify(dropService, never()).roll(any(), any(), any());
        verify(rewardGrantExecutor, never()).grant(any());
    }

    @Test
    void gatherRuleGrantsBaseExpAndDropTargets() {
        when(dropRuleMapper.countEnabledRulesByOwnerAndChannel("MAP_NODE", 15003L, "GATHER")).thenReturn(1);
        AtomicReference<DropRollContext> contextRef = new AtomicReference<>();
        when(dropService.roll(eq("MAP_NODE"), eq(15003L), any())).thenAnswer(invocation -> {
            contextRef.set(invocation.getArgument(2));
            return new DropRollResult(
                    "MAP_NODE",
                    15003L,
                    "SPIRIT_FIELD_NODE",
                    List.of(new DropRollItemResult("ITEM", 6003L, "SPIRIT_HERB", 2, "BOUND", 6601L, 6611L, "WEIGHTED"))
            );
        });
        RewardSummary summary = new RewardSummary(18, 0, List.of("凝露草 x2"), List.of("获得修为 18", "获得物品 凝露草 x2"));
        AtomicReference<RewardGrantCommand> commandRef = new AtomicReference<>();
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenAnswer(invocation -> {
            commandRef.set(invocation.getArgument(0));
            return summary;
        });

        MapNodeDropRewardResult result = service.grantWithDropRules(42L, node(), "GATHER", "GATHER", 18);

        assertThat(result.summary()).isSameAs(summary);
        assertThat(contextRef.get().dropChannel()).isEqualTo("GATHER");
        RewardGrantCommand command = commandRef.get();
        assertThat(command.playerId()).isEqualTo(42L);
        assertThat(command.sourceType()).isEqualTo("WORLD_NODE_ACTION");
        assertThat(command.sourceId()).isEqualTo("15003:GATHER");
        assertThat(command.targets())
                .extracting(RewardGrantTargetCommand::targetType, RewardGrantTargetCommand::targetCode, RewardGrantTargetCommand::quantity)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("STAT", "EXP", 18),
                        org.assertj.core.groups.Tuple.tuple("ITEM", "SPIRIT_HERB", 2)
                );
        assertThat(command.targets().get(1).dropOwnerType()).isEqualTo("MAP_NODE");
        assertThat(command.targets().get(1).dropOwnerCode()).isEqualTo("SPIRIT_FIELD_NODE");
        assertThat(command.targets().get(1).sourceRuleId()).isEqualTo(6601L);
        assertThat(command.targets().get(1).sourceRuleItemId()).isEqualTo(6611L);
        assertThat(command.targets().get(1).sourceDropMode()).isEqualTo("WEIGHTED");
    }

    @Test
    void skillManualChannelCanBeGrantedByService() {
        when(dropRuleMapper.countEnabledRulesByOwnerAndChannel("MAP_NODE", 15003L, "SKILL_MANUAL")).thenReturn(1);
        when(dropService.roll(eq("MAP_NODE"), eq(15003L), any())).thenReturn(new DropRollResult(
                "MAP_NODE",
                15003L,
                "SPIRIT_FIELD_NODE",
                List.of(new DropRollItemResult("ITEM", 6201L, "SKILL_MANUAL_BASIC_SWORD_QI", 1, "BOUND", 6602L, 6612L, "WEIGHTED"))
        ));
        RewardSummary summary = new RewardSummary(0, 0, List.of("基础剑气玉简 x1"), List.of("获得物品 基础剑气玉简 x1"));
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenReturn(summary);

        MapNodeDropRewardResult result = service.grantWithDropRules(42L, node(), "SKILL_MANUAL", "SKILL_MANUAL", 0);

        assertThat(result.summary()).isSameAs(summary);
        verify(dropRuleMapper).countEnabledRulesByOwnerAndChannel("MAP_NODE", 15003L, "SKILL_MANUAL");
    }

    @Test
    void dropChainExceptionPropagates() {
        when(dropRuleMapper.countEnabledRulesByOwnerAndChannel("MAP_NODE", 15003L, "GATHER")).thenReturn(1);
        when(dropService.roll(eq("MAP_NODE"), eq(15003L), any())).thenThrow(new IllegalStateException("temporary map drop failure"));

        assertThatThrownBy(() -> service.grantWithDropRules(42L, node(), "GATHER", "GATHER", 18))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("temporary map drop failure");

        verify(rewardGrantExecutor, never()).grant(any());
    }

    private MapNode node() {
        MapNode node = new MapNode();
        node.setId(15003L);
        node.setCode("SPIRIT_FIELD_NODE");
        node.setName("灵田");
        return node;
    }
}
