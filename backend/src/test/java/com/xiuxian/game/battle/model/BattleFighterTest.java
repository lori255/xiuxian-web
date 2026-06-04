package com.xiuxian.game.battle.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class BattleFighterTest {

    @Test
    void tickBuffsDecrementsAllDurationBuffsAndDropsExpiredBuffs() {
        BattleFighter fighter = new BattleFighter(
                "player:1",
                "道友",
                "PLAYER",
                1L,
                "WOOD",
                "QI_REFINING",
                1,
                100,
                120,
                60,
                80,
                20,
                10,
                List.of("SHIELD:1", "CHARGED:2", "STANCE_DEFENSE:3", "LEGACY_BUFF")
        );

        BattleFighter ticked = fighter.tickBuffs();

        assertThat(ticked.buffs()).containsExactly("CHARGED:1", "STANCE_DEFENSE:2");
    }

    @Test
    void withBuffStoresBuffsWithRoundDuration() {
        BattleFighter fighter = new BattleFighter(
                "player:1",
                "道友",
                "PLAYER",
                1L,
                "WOOD",
                "QI_REFINING",
                1,
                100,
                120,
                60,
                80,
                20,
                10,
                List.of()
        );

        assertThat(fighter.withBuff("SHIELD").buffs()).containsExactly("SHIELD:1");
        assertThat(fighter.withBuff("CHARGED", 2).buffs()).containsExactly("CHARGED:2");
    }
}
