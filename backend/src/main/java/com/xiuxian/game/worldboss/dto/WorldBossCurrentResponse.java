package com.xiuxian.game.worldboss.dto;

import java.util.List;

public record WorldBossCurrentResponse(
        Long spawnId,
        String bossCode,
        String name,
        String realm,
        String status,
        long maxHp,
        long remainingHp,
        String startedAt,
        String endsAt,
        String defeatedAt,
        int attackCooldownSeconds,
        int dailyAttackCount,
        int dailyAttackLimit,
        long myDamage,
        int myAttackCount,
        String myLastAttackAt,
        long nextAttackAvailableInSeconds,
        boolean rewardClaimed,
        String claimedTier,
        WorldBossRewardTierResponse bestEligibleTier,
        List<WorldBossRewardTierResponse> rewardTiers,
        List<WorldBossContributionResponse> topContributions
) {
}
