package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RewardRuleGrantServiceSectTaskTest {

    private SectTaskRewardRuleProvider sectTaskRewardRuleProvider;
    private RewardGrantExecutor rewardGrantExecutor;
    private RewardRuleGrantService service;

    @BeforeEach
    void setUp() {
        sectTaskRewardRuleProvider = mock(SectTaskRewardRuleProvider.class);
        rewardGrantExecutor = mock(RewardGrantExecutor.class);
        service = new RewardRuleGrantService(
                mock(DailyTaskRewardRuleProvider.class),
                mock(SecretRealmStepRewardRuleProvider.class),
                mock(SecretRealmFirstClearRewardRuleProvider.class),
                mock(WorldBossTierRewardRuleProvider.class),
                sectTaskRewardRuleProvider,
                mock(LongTaskRewardRuleProvider.class),
                mock(AchievementRewardRuleProvider.class),
                rewardGrantExecutor
        );
    }

    @Test
    void grantsSectTaskRewardWhenRuleTargetsExist() {
        RewardSummary expected = new RewardSummary(220, 44, List.of("丹光碎片 x1"), List.of("获得修为 220"));
        when(sectTaskRewardRuleProvider.targetsForSectTask(template())).thenReturn(List.of(target()));
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenReturn(expected);

        RewardSummary summary = service.grantSectTask(42L, template());

        assertThat(summary).isSameAs(expected);
        ArgumentCaptor<RewardGrantCommand> captor = ArgumentCaptor.forClass(RewardGrantCommand.class);
        verify(rewardGrantExecutor).grant(captor.capture());
        RewardGrantCommand command = captor.getValue();
        assertThat(command.playerId()).isEqualTo(42L);
        assertThat(command.sourceType()).isEqualTo("SECT_TASK");
        assertThat(command.sourceId()).isEqualTo("SECT_CORE_LIGHT_NOTES");
        assertThat(command.targets()).containsExactly(target());
    }

    @Test
    void returnsEmptyWhenProviderHasNoTargets() {
        when(sectTaskRewardRuleProvider.targetsForSectTask(template())).thenReturn(List.of());

        RewardSummary summary = service.grantSectTask(42L, template());

        assertThat(summary.exp()).isZero();
        assertThat(summary.messages()).isEmpty();
        verify(rewardGrantExecutor, never()).grant(any());
    }

    @Test
    void providerFailurePropagates() {
        when(sectTaskRewardRuleProvider.targetsForSectTask(template())).thenThrow(new IllegalStateException("temporary failure"));

        assertThatThrownBy(() -> service.grantSectTask(42L, template()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("temporary failure");
        verify(rewardGrantExecutor, never()).grant(any());
    }

    private SectTaskTemplate template() {
        SectTaskTemplate template = new SectTaskTemplate();
        template.setId(9001L);
        template.setCode("SECT_CORE_LIGHT_NOTES");
        template.setName("护送丹光札记");
        return template;
    }

    private RewardGrantTargetCommand target() {
        return new RewardGrantTargetCommand(
                "SECT_TASK",
                9001L,
                "SECT_CORE_LIGHT_NOTES",
                "STAT",
                null,
                "EXP",
                220,
                null,
                780000000000000001L,
                781000000000000001L,
                "GRANT_ALL"
        );
    }
}
