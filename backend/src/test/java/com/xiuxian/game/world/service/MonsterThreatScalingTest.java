package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.world.service.MonsterThreatScaling.ScaledStats;
import org.junit.jupiter.api.Test;

class MonsterThreatScalingTest {

    @Test
    void combatLevelUsesRealmOrderTimesNinePlusLevel() {
        assertThat(MonsterThreatScaling.combatLevel("QI_REFINING", 1)).isEqualTo(1);
        assertThat(MonsterThreatScaling.combatLevel("GOLDEN_CORE", 2)).isEqualTo(20);
        // 两种元婴拼写都映射到序号 3
        assertThat(MonsterThreatScaling.combatLevel("NASCHANT_SOUL", 9)).isEqualTo(36);
        assertThat(MonsterThreatScaling.combatLevel("NASCENT_SOUL", 9)).isEqualTo(36);
        assertThat(MonsterThreatScaling.combatLevel(null, null)).isEqualTo(1);
    }

    @Test
    void targetCombatLevelIsLinearInDangerAndClamped() {
        assertThat(MonsterThreatScaling.targetCombatLevel(0, 2.3, 0)).isEqualTo(1);   // clamp 下限
        assertThat(MonsterThreatScaling.targetCombatLevel(4, 2.3, 0)).isEqualTo(9);   // 练气9
        assertThat(MonsterThreatScaling.targetCombatLevel(10, 2.3, 0)).isEqualTo(23); // 金丹5
        assertThat(MonsterThreatScaling.targetCombatLevel(14, 2.3, 0)).isEqualTo(32); // 元婴5
        assertThat(MonsterThreatScaling.targetCombatLevel(999, 2.3, 0)).isEqualTo(36);// clamp 上限
    }

    @Test
    void scaleKeepsTemplateWhenTargetNotHigher() {
        // 模板=金丹2层(g20)，目标 g2 → 威胁只抬不降，保持模板原值
        ScaledStats s = MonsterThreatScaling.scale(20, 2, 540, 200, 60, 34);
        assertThat(s.realm()).isEqualTo("GOLDEN_CORE");
        assertThat(s.realmLevel()).isEqualTo(2);
        assertThat(s.maxHp()).isEqualTo(540);
        assertThat(s.attack()).isEqualTo(60);
    }

    @Test
    void scaleMovesStatsAlongPlayerCurvePerStat() {
        // 模板=练气1层(g1) hp95/mp30/atk16/def5，目标金丹5层(g23)
        ScaledStats s = MonsterThreatScaling.scale(1, 23, 95, 30, 16, 5);
        assertThat(s.realm()).isEqualTo("GOLDEN_CORE");
        assertThat(s.realmLevel()).isEqualTo(5);
        // 各维按各自玩家曲线比例上升：hp 95*(300/120)=238, atk 16*(54/18)=48
        assertThat(s.maxHp()).isEqualTo(238);
        assertThat(s.attack()).isEqualTo(48);
        // 四维不再等比：HP 与攻击的成长倍率不同
        double hpRatio = s.maxHp() / 95.0;
        double atkRatio = s.attack() / 16.0;
        assertThat(hpRatio).isNotEqualTo(atkRatio);
    }

    @Test
    void scaleEqualLevelReturnsTemplateUnchanged() {
        ScaledStats s = MonsterThreatScaling.scale(20, 20, 540, 200, 60, 34);
        assertThat(s.maxHp()).isEqualTo(540);
        assertThat(s.attack()).isEqualTo(60);
        assertThat(s.realmLevel()).isEqualTo(2);
    }
}
