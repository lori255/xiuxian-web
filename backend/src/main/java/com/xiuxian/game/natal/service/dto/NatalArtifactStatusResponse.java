package com.xiuxian.game.natal.service.dto;

import java.util.List;

/**
 * 本命法宝当前状态。未认主时 awakened=false，仅返回认主条件相关字段。
 */
public record NatalArtifactStatusResponse(
        boolean awakened,
        String artifactCode,
        String name,
        String description,
        int stage,
        int stageCap,
        int failStreak,
        int pityThreshold,
        boolean dormant,
        int hpBonus,
        int mpBonus,
        int attackBonus,
        int defenseBonus,
        int milestonePercent,
        List<String> preferredAuxCodes,
        int pathLevel,
        int unlockPathLevel,
        int embryoCount,
        boolean canAwaken,
        NatalStageCostView nextStageCost
) {
    public static NatalArtifactStatusResponse notAwakened(
            String pathCode,
            int pathLevel,
            int unlockPathLevel,
            int embryoCount,
            boolean canAwaken
    ) {
        return new NatalArtifactStatusResponse(
                false, null, null, null, 0, 0, 0, 0, false,
                0, 0, 0, 0, 0, List.of(),
                pathLevel, unlockPathLevel, embryoCount, canAwaken, null);
    }

    public static NatalArtifactStatusResponse awakened(
            String artifactCode,
            String name,
            String description,
            int stage,
            int stageCap,
            int failStreak,
            int pityThreshold,
            boolean dormant,
            int hpBonus,
            int mpBonus,
            int attackBonus,
            int defenseBonus,
            int milestonePercent,
            List<String> preferredAuxCodes,
            int pathLevel,
            NatalStageCostView nextStageCost
    ) {
        return new NatalArtifactStatusResponse(
                true, artifactCode, name, description, stage, stageCap, failStreak, pityThreshold, dormant,
                hpBonus, mpBonus, attackBonus, defenseBonus, milestonePercent, preferredAuxCodes,
                pathLevel, 0, 0, true, nextStageCost);
    }
}
