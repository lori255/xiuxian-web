package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ElementalAffinityTest {

    @Test
    void metalRestrainsWoodLeaningQiRefiningTarget() {
        ElementalAffinity.Result result = ElementalAffinity.adjust("METAL", "QI_REFINING", "NPC", 45);

        assertThat(result.damage()).isEqualTo(52);
        assertThat(result.prefix()).isEqualTo("五行克制，");
    }

    @Test
    void fireIsRestrainedByWaterLeaningNaschantSoulTarget() {
        ElementalAffinity.Result result = ElementalAffinity.adjust("FIRE", "NASCHANT_SOUL", "PLAYER", 50);

        assertThat(result.damage()).isEqualTo(45);
        assertThat(result.prefix()).isEqualTo("五行受制，");
    }

    @Test
    void thunderSlightlySuppressesBasicFiveElementTargets() {
        ElementalAffinity.Result result = ElementalAffinity.adjust("THUNDER", "FOUNDATION", "NPC", 50);

        assertThat(result.damage()).isEqualTo(54);
        assertThat(result.prefix()).isEqualTo("雷法压制，");
    }

    @Test
    void beastSkillDoesNotUseFiveElementModifier() {
        ElementalAffinity.Result result = ElementalAffinity.adjust("BEAST", "QI_REFINING", "PLAYER", 50);

        assertThat(result.damage()).isEqualTo(50);
        assertThat(result.prefix()).isEmpty();
    }
}
