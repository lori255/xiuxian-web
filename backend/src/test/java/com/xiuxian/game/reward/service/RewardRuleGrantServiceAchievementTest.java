package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.achievement.entity.AchievementTemplate;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RewardRuleGrantServiceAchievementTest {

    private AchievementRewardRuleProvider achievementRewardRuleProvider;
    private RewardGrantExecutor rewardGrantExecutor;
    private RewardRuleGrantService service;

    @BeforeEach
    void setUp() {
        achievementRewardRuleProvider = mock(AchievementRewardRuleProvider.class);
        rewardGrantExecutor = mock(RewardGrantExecutor.class);
        service = new RewardRuleGrantService(
                mock(DailyTaskRewardRuleProvider.class),
                mock(SecretRealmStepRewardRuleProvider.class),
                mock(SecretRealmFirstClearRewardRuleProvider.class),
                mock(WorldBossTierRewardRuleProvider.class),
                mock(SectTaskRewardRuleProvider.class),
                mock(LongTaskRewardRuleProvider.class),
                achievementRewardRuleProvider,
                rewardGrantExecutor
        );
    }

    @Test
    void grantsAchievementRewardWhenRuleTargetsExist() {
        RewardSummary expected = new RewardSummary(300, 80, List.of("铁木剑 x1"), List.of("获得修为 300"));
        when(achievementRewardRuleProvider.targetsForAchievement(template())).thenReturn(List.of(target()));
        when(rewardGrantExecutor.grant(any(RewardGrantCommand.class))).thenReturn(expected);

        RewardSummary summary = service.grantAchievement(42L, template());

        assertThat(summary).isSameAs(expected);
        ArgumentCaptor<RewardGrantCommand> captor = ArgumentCaptor.forClass(RewardGrantCommand.class);
        verify(rewardGrantExecutor).grant(captor.capture());
        RewardGrantCommand command = captor.getValue();
        assertThat(command.playerId()).isEqualTo(42L);
        assertThat(command.sourceType()).isEqualTo("ACHIEVEMENT");
        assertThat(command.sourceId()).isEqualTo("FIRST_IRONWOOD_SWORD");
        assertThat(command.reason()).isEqualTo("Achievement reward");
        assertThat(command.targets()).containsExactly(target());
    }

    @Test
    void returnsEmptyWhenProviderHasNoTargets() {
        when(achievementRewardRuleProvider.targetsForAchievement(template())).thenReturn(List.of());

        RewardSummary summary = service.grantAchievement(42L, template());

        assertThat(summary.exp()).isZero();
        assertThat(summary.messages()).isEmpty();
        verify(rewardGrantExecutor, never()).grant(any());
    }

    @Test
    void providerFailurePropagates() {
        when(achievementRewardRuleProvider.targetsForAchievement(template())).thenThrow(new IllegalStateException("temporary failure"));

        assertThatThrownBy(() -> service.grantAchievement(42L, template()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("temporary failure");
        verify(rewardGrantExecutor, never()).grant(any());
    }

    private AchievementTemplate template() {
        AchievementTemplate template = new AchievementTemplate();
        template.setId(30001L);
        template.setCode("FIRST_IRONWOOD_SWORD");
        template.setName("铁木初锋");
        return template;
    }

    private RewardGrantTargetCommand target() {
        return new RewardGrantTargetCommand(
                "ACHIEVEMENT",
                30001L,
                "FIRST_IRONWOOD_SWORD",
                "ITEM",
                6101L,
                "IRONWOOD_SWORD",
                1,
                "BOUND",
                810000000000000001L,
                811000000000000001L,
                "GRANT_ALL"
        );
    }
}
