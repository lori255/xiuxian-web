package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SkillGrowthTest {

    @Test
    void activeDamageAndHealingScaleByLevel() {
        assertThat(SkillGrowth.activeValue(50, 1)).isEqualTo(50);
        assertThat(SkillGrowth.activeValue(50, 3)).isEqualTo(62);
        assertThat(SkillGrowth.activeValue(-40, 4)).isEqualTo(54);
    }

    @Test
    void shieldDurationGrowsEveryFourBonusLevels() {
        assertThat(SkillGrowth.shieldRounds(1)).isEqualTo(1);
        assertThat(SkillGrowth.shieldRounds(4)).isEqualTo(1);
        assertThat(SkillGrowth.shieldRounds(5)).isEqualTo(2);
        assertThat(SkillGrowth.shieldRounds(9)).isEqualTo(3);
    }
}
