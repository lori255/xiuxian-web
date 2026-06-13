package com.xiuxian.game.natal.service.dto;

import java.util.List;

/**
 * 本命法宝当前状态。未认主时 awakened=false，返回可认主的本命法宝列表。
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
        int embryoCount,
        boolean canAwaken,
        List<NatalArtifactOptionResponse> availableArtifacts,
        NatalStageCostView nextStageCost
) {
    public static NatalArtifactStatusResponse notAwakened(
            int embryoCount,
            boolean canAwaken,
            List<NatalArtifactOptionResponse> availableArtifacts
    ) {
        return new NatalArtifactStatusResponse(
                false, null, null, null, 0, 0, 0, 0, false,
                0, 0, 0, 0, 0, List.of(),
                embryoCount, canAwaken, availableArtifacts, null);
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
            int embryoCount,
            List<NatalArtifactOptionResponse> availableArtifacts,
            NatalStageCostView nextStageCost
    ) {
        return new NatalArtifactStatusResponse(
                true, artifactCode, name, description, stage, stageCap, failStreak, pityThreshold, dormant,
                hpBonus, mpBonus, attackBonus, defenseBonus, milestonePercent, preferredAuxCodes,
                embryoCount, false, availableArtifacts, nextStageCost);
    }
}
