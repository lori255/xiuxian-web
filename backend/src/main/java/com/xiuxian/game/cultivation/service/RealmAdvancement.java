package com.xiuxian.game.cultivation.service;

import com.xiuxian.game.player.entity.Player;

/**
 * 大境界突破的纯数据应用：与 IO/服务解耦，便于单测。
 *
 * <p>把"算出下一境界 + 取增量"与"应用到 player"分离，使数据驱动的突破链可被无 mock 单测覆盖
 * （父 spec §2.2 可扩展、§2.4 可验证）。
 */
final class RealmAdvancement {

    /** 大境界突破的四维增量。 */
    record Gains(int hp, int mp, int attack, int defense) {
    }

    private RealmAdvancement() {
    }

    /** 应用大境界突破：切到新境界、层级归 1、按 gains 抬四维上限并回满当前值。 */
    static void apply(Player player, String nextRealmCode, Gains gains) {
        player.setRealm(nextRealmCode);
        player.setRealmLevel(1);
        player.setMaxHp(player.getMaxHp() + gains.hp());
        player.setMaxMp(player.getMaxMp() + gains.mp());
        player.setAttack(player.getAttack() + gains.attack());
        player.setDefense(player.getDefense() + gains.defense());
        player.setHp(player.getMaxHp());
        player.setMp(player.getMaxMp());
    }
}
