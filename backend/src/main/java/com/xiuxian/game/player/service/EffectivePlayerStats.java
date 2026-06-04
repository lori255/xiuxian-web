package com.xiuxian.game.player.service;

import com.xiuxian.game.player.entity.Player;

public record EffectivePlayerStats(
        int hp,
        int maxHp,
        int mp,
        int maxMp,
        int attack,
        int defense,
        int powerScore
) {
    public static EffectivePlayerStats from(Player player, EquipmentEffect equipment, int powerScore) {
        return from(player, equipment, powerScore, 0, 0, 0, 0);
    }

    public static EffectivePlayerStats from(
            Player player,
            EquipmentEffect equipment,
            int powerScore,
            int hpPercentBonus,
            int mpPercentBonus,
            int attackPercentBonus,
            int defensePercentBonus
    ) {
        int maxHp = percent(Math.max(1, player.getMaxHp() + equipment.hpBonus()), hpPercentBonus);
        int maxMp = percent(Math.max(0, player.getMaxMp() + equipment.mpBonus()), mpPercentBonus);
        return new EffectivePlayerStats(
                Math.min(maxHp, player.getHp()),
                maxHp,
                Math.min(maxMp, player.getMp()),
                maxMp,
                percent(Math.max(1, player.getAttack() + equipment.attackBonus()), attackPercentBonus),
                percent(Math.max(0, player.getDefense() + equipment.defenseBonus()), defensePercentBonus),
                powerScore
        );
    }

    private static int percent(int value, int percentBonus) {
        return Math.max(0, Math.round(value * (1.0f + Math.max(0, percentBonus) / 100.0f)));
    }
}
