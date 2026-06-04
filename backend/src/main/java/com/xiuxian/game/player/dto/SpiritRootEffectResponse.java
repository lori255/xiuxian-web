package com.xiuxian.game.player.dto;

import java.util.List;

public record SpiritRootEffectResponse(
        String code,
        String name,
        Integer hpBonus,
        Integer mpBonus,
        Integer attackBonus,
        Integer defenseBonus,
        Integer cultivationRatePercent,
        Integer breakthroughRatePercent,
        Integer hpPercentBonus,
        Integer mpPercentBonus,
        Integer attackPercentBonus,
        Integer defensePercentBonus,
        Integer elementDamagePercent,
        Integer professionBonusPercent,
        Integer exploreBonusPercent,
        List<String> affinityElements,
        List<String> effectTexts
) {
}
