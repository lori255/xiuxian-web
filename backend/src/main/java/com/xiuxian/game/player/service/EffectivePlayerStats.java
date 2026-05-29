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
        int maxHp = Math.max(1, player.getMaxHp() + equipment.hpBonus());
        int maxMp = Math.max(0, player.getMaxMp() + equipment.mpBonus());
        return new EffectivePlayerStats(
                Math.min(maxHp, player.getHp()),
                maxHp,
                Math.min(maxMp, player.getMp()),
                maxMp,
                Math.max(1, player.getAttack() + equipment.attackBonus()),
                Math.max(0, player.getDefense() + equipment.defenseBonus()),
                powerScore
        );
    }
}
