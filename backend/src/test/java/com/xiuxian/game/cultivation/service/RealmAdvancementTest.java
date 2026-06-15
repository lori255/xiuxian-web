package com.xiuxian.game.cultivation.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.player.entity.Player;
import org.junit.jupiter.api.Test;

/** advanceRealm 拆出的纯函数：验证大境界突破按数据应用，无需 Spring/mock。 */
class RealmAdvancementTest {

    @Test
    void appliesNextRealmAndGainsAndRefills() {
        Player p = new Player();
        p.setRealm("NASCHANT_SOUL");
        p.setRealmLevel(9);
        p.setMaxHp(440);
        p.setHp(10);
        p.setMaxMp(332);
        p.setMp(5);
        p.setAttack(82);
        p.setDefense(63);

        RealmAdvancement.apply(p, "SOUL_FORMATION", new RealmAdvancement.Gains(40, 30, 8, 5));

        assertThat(p.getRealm()).isEqualTo("SOUL_FORMATION");
        assertThat(p.getRealmLevel()).isEqualTo(1);
        assertThat(p.getMaxHp()).isEqualTo(480);
        assertThat(p.getHp()).isEqualTo(480); // 回满
        assertThat(p.getMaxMp()).isEqualTo(362);
        assertThat(p.getMp()).isEqualTo(362);
        assertThat(p.getAttack()).isEqualTo(90);
        assertThat(p.getDefense()).isEqualTo(68);
    }

    @Test
    void respectsCustomGainsPerRealm() {
        Player p = new Player();
        p.setRealm("TRIBULATION");
        p.setRealmLevel(9);
        p.setMaxHp(800);
        p.setHp(1);
        p.setMaxMp(600);
        p.setMp(1);
        p.setAttack(150);
        p.setDefense(120);

        RealmAdvancement.apply(p, "ASCENSION", new RealmAdvancement.Gains(60, 45, 12, 8));

        assertThat(p.getRealm()).isEqualTo("ASCENSION");
        assertThat(p.getMaxHp()).isEqualTo(860);
        assertThat(p.getAttack()).isEqualTo(162);
        assertThat(p.getDefense()).isEqualTo(128);
    }
}
