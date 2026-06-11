package com.xiuxian.game.reward.service;

import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.achievement.entity.AchievementTemplate;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.longtask.entity.PlayerLongTask;
import com.xiuxian.game.progression.entity.DailyTaskTemplate;
import com.xiuxian.game.reward.model.RewardGrantCommand;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * 规则化奖励发放唯一入口：reward_rule / reward_rule_item -> RewardGrantExecutor。
 * 4.8 起不再有开关与旧 JSON fallback：无规则即无奖励（返回空 RewardSummary），异常直接传播。
 */
@Service
public class RewardRuleGrantService {

    private static final String SOURCE_TYPE_DAILY_TASK = "DAILY_TASK";
    private static final String SOURCE_TYPE_SECRET_REALM_STEP = "SECRET_REALM_STEP";
    private static final String SOURCE_TYPE_SECRET_REALM_FIRST_CLEAR = "SECRET_REALM_FIRST_CLEAR";
    private static final String SOURCE_TYPE_WORLD_BOSS = "WORLD_BOSS";
    private static final String SOURCE_TYPE_SECT_TASK = "SECT_TASK";
    private static final String SOURCE_TYPE_LONG_TASK = "LONG_TASK";
    private static final String SOURCE_TYPE_ACHIEVEMENT = "ACHIEVEMENT";

    private final DailyTaskRewardRuleProvider dailyTaskRewardRuleProvider;
    private final SecretRealmStepRewardRuleProvider secretRealmStepRewardRuleProvider;
    private final SecretRealmFirstClearRewardRuleProvider secretRealmFirstClearRewardRuleProvider;
    private final WorldBossTierRewardRuleProvider worldBossTierRewardRuleProvider;
    private final SectTaskRewardRuleProvider sectTaskRewardRuleProvider;
    private final LongTaskRewardRuleProvider longTaskRewardRuleProvider;
    private final AchievementRewardRuleProvider achievementRewardRuleProvider;
    private final RewardGrantExecutor rewardGrantExecutor;

    public RewardRuleGrantService(
            DailyTaskRewardRuleProvider dailyTaskRewardRuleProvider,
            SecretRealmStepRewardRuleProvider secretRealmStepRewardRuleProvider,
            SecretRealmFirstClearRewardRuleProvider secretRealmFirstClearRewardRuleProvider,
            WorldBossTierRewardRuleProvider worldBossTierRewardRuleProvider,
            SectTaskRewardRuleProvider sectTaskRewardRuleProvider,
            LongTaskRewardRuleProvider longTaskRewardRuleProvider,
            AchievementRewardRuleProvider achievementRewardRuleProvider,
            RewardGrantExecutor rewardGrantExecutor
    ) {
        this.dailyTaskRewardRuleProvider = dailyTaskRewardRuleProvider;
        this.secretRealmStepRewardRuleProvider = secretRealmStepRewardRuleProvider;
        this.secretRealmFirstClearRewardRuleProvider = secretRealmFirstClearRewardRuleProvider;
        this.worldBossTierRewardRuleProvider = worldBossTierRewardRuleProvider;
        this.sectTaskRewardRuleProvider = sectTaskRewardRuleProvider;
        this.longTaskRewardRuleProvider = longTaskRewardRuleProvider;
        this.achievementRewardRuleProvider = achievementRewardRuleProvider;
        this.rewardGrantExecutor = rewardGrantExecutor;
    }

    public RewardSummary grantDailyTask(Long playerId, DailyTaskTemplate template) {
        if (playerId == null || template == null) {
            return emptySummary();
        }
        return grant(playerId, SOURCE_TYPE_DAILY_TASK, template.getCode(), "Daily task reward",
                dailyTaskRewardRuleProvider.targetsForDailyTask(template));
    }

    public RewardSummary grantSecretRealmStep(Long playerId, SecretRealmTemplate template, int step) {
        if (playerId == null || template == null || step <= 0) {
            return emptySummary();
        }
        return grant(playerId, SOURCE_TYPE_SECRET_REALM_STEP, template.getCode() + ":" + step,
                "Secret realm step reward", secretRealmStepRewardRuleProvider.targetsForStep(template, step));
    }

    public RewardSummary grantSecretRealmFirstClear(Long playerId, SecretRealmTemplate template) {
        if (playerId == null || template == null) {
            return emptySummary();
        }
        return grant(playerId, SOURCE_TYPE_SECRET_REALM_FIRST_CLEAR, template.getCode(),
                "Secret realm first clear reward", secretRealmFirstClearRewardRuleProvider.targetsForFirstClear(template));
    }

    public RewardSummary grantWorldBossTier(Long playerId, com.xiuxian.game.worldboss.entity.WorldBossTemplate template, String tierCode, Long spawnId) {
        if (playerId == null || template == null || tierCode == null || tierCode.isBlank()) {
            return emptySummary();
        }
        Optional<WorldBossTierRewardRuleProvider.TierRule> tier = worldBossTierRewardRuleProvider.tiersForBoss(template).stream()
                .filter(candidate -> tierCode.equals(candidate.code()))
                .findFirst();
        if (tier.isEmpty()) {
            return emptySummary();
        }
        String sourceId = spawnId == null ? tierCode : spawnId + ":" + tierCode;
        return grant(playerId, SOURCE_TYPE_WORLD_BOSS, sourceId, "World boss tier reward",
                worldBossTierRewardRuleProvider.targetsForTier(template, tier.get()));
    }

    public RewardSummary grantSectTask(Long playerId, SectTaskTemplate template) {
        if (playerId == null || template == null) {
            return emptySummary();
        }
        return grant(playerId, SOURCE_TYPE_SECT_TASK, template.getCode(), "Sect task reward",
                sectTaskRewardRuleProvider.targetsForSectTask(template));
    }

    public RewardSummary grantLongTask(Long playerId, LongTaskTemplate template, PlayerLongTask task, int rewardNumerator, int rewardDenominator) {
        if (playerId == null || template == null || task == null || task.getId() == null) {
            return emptySummary();
        }
        return grant(playerId, SOURCE_TYPE_LONG_TASK, String.valueOf(task.getId()), "Long task reward",
                longTaskRewardRuleProvider.targetsForLongTask(template, rewardNumerator, rewardDenominator));
    }

    public RewardSummary grantAchievement(Long playerId, AchievementTemplate template) {
        if (playerId == null || template == null) {
            return emptySummary();
        }
        return grant(playerId, SOURCE_TYPE_ACHIEVEMENT, template.getCode(), "Achievement reward",
                achievementRewardRuleProvider.targetsForAchievement(template));
    }

    private RewardSummary grant(Long playerId, String sourceType, String sourceId, String reason, List<RewardGrantTargetCommand> targets) {
        if (targets == null || targets.isEmpty()) {
            return emptySummary();
        }
        return rewardGrantExecutor.grant(new RewardGrantCommand(playerId, sourceType, sourceId, reason, targets));
    }

    private RewardSummary emptySummary() {
        return new RewardSummary(0L, 0L, List.of(), List.of());
    }
}
