package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.longtask.entity.PlayerLongTask;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RewardRuleGrantServiceLongTaskTest {

    private LongTaskRewardRuleProvider longTaskRewardRuleProvider;
    private RewardGrantExecutor rewardGrantExecutor;
    private RewardRuleGrantService service;

    @BeforeEach
    void setUp() {
        longTaskRewardRuleProvider = mock(LongTaskRewardRuleProvider.class);
        rewardGrantExecutor = mock(RewardGrantExecutor.class);
        service = new RewardRuleGrantService(
                mock(DailyTaskRewardRuleProvider.class),
                mock(SecretRealmStepRewardRuleProvider.class),
                mock(SecretRealmFirstClearRewardRuleProvider.class),
                mock(WorldBossTierRewardRuleProvider.class),
                mock(SectTaskRewardRuleProvider.class),
                longTaskRewardRuleProvider,
                mock(AchievementRewardRuleProvider.class),
                rewardGrantExecutor
        );
    }

    @Test
    void grantsLongTaskRewardWhenRuleTargetsExist() {
        RewardSummary expected = new RewardSummary(1035, 110, List.of("试剑残片 x5"), List.of("获得修为 1035"));
        when(longTaskRewardRuleProvider.targetsForLongTask(template(), 460, 100)).thenReturn(List.of(target()));
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenReturn(expected);

        RewardSummary summary = service.grantLongTask(42L, template(), task(), 460, 100);

        assertThat(summary).isSameAs(expected);
        ArgumentCaptor<RewardGrantCommand> captor = ArgumentCaptor.forClass(RewardGrantCommand.class);
        verify(rewardGrantExecutor).grant(captor.capture());
        RewardGrantCommand command = captor.getValue();
        assertThat(command.playerId()).isEqualTo(42L);
        assertThat(command.sourceType()).isEqualTo("LONG_TASK");
        assertThat(command.sourceId()).isEqualTo("99");
        assertThat(command.reason()).isEqualTo("Long task reward");
        assertThat(command.targets()).containsExactly(target());
    }

    @Test
    void returnsEmptyWhenProviderHasNoTargets() {
        when(longTaskRewardRuleProvider.targetsForLongTask(template(), 1, 1)).thenReturn(List.of());

        RewardSummary summary = service.grantLongTask(42L, template(), task(), 1, 1);

        assertThat(summary.exp()).isZero();
        assertThat(summary.messages()).isEmpty();
        verify(rewardGrantExecutor, never()).grant(any());
    }

    @Test
    void providerFailurePropagates() {
        when(longTaskRewardRuleProvider.targetsForLongTask(template(), 1, 1)).thenThrow(new IllegalStateException("temporary failure"));

        assertThatThrownBy(() -> service.grantLongTask(42L, template(), task(), 1, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("temporary failure");
        verify(rewardGrantExecutor, never()).grant(any());
    }

    private LongTaskTemplate template() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10022L);
        template.setCode("MINE_SWORD_BLANK_TEMPERING_150M");
        template.setName("剑坯温养");
        return template;
    }

    private PlayerLongTask task() {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(99L);
        task.setTemplateCode("MINE_SWORD_BLANK_TEMPERING_150M");
        task.setDurationTier("EXPEDITION");
        return task;
    }

    private RewardGrantTargetCommand target() {
        return new RewardGrantTargetCommand(
                "LONG_TASK",
                10022L,
                "MINE_SWORD_BLANK_TEMPERING_150M",
                "STAT",
                null,
                "EXP",
                1035,
                null,
                800000000000000001L,
                801000000000000001L,
                "GRANT_ALL"
        );
    }
}
