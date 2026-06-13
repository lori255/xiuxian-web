package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class DelveMathTest {

    @Test
    void scaleRoundsByYieldPercent() {
        assertThat(DelveMath.scale(100L, 70)).isEqualTo(70L);
        assertThat(DelveMath.scale(3, 50)).isEqualTo(2); // 1.5 -> 2 (四舍五入)
        assertThat(DelveMath.scale(0L, 100)).isEqualTo(0L);
    }

    @Test
    void weightedPickReturnsOnlyDropWhenSingle() {
        DelveDrop only = new DelveDrop("A", "甲", 100);
        assertThat(DelveMath.weightedPick(List.of(only))).isEqualTo(only);
    }

    @Test
    void weightedPickFallsBackToFirstWhenAllZeroWeight() {
        DelveDrop a = new DelveDrop("A", "甲", 0);
        DelveDrop b = new DelveDrop("B", "乙", 0);
        assertThat(DelveMath.weightedPick(List.of(a, b))).isEqualTo(a);
    }
}
