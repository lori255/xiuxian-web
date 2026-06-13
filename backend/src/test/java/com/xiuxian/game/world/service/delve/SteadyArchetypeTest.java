package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class SteadyArchetypeTest {

    private final SteadyArchetype archetype = new SteadyArchetype(GameConfigStub.create());

    private DelveContext ctx(int depth, int yield) {
        MapNode node = new MapNode();
        node.setId(15001L);
        node.setName("百草灵田");
        node.setNodeType("HERB_FIELD");
        return new DelveContext(node, "百草灵田", depth, 5, yield,
                List.of(new DelveDrop("SPIRIT_HERB", "凝露草", 100)), 0, 0);
    }

    @Test
    void codeIsSteady() {
        assertThat(archetype.code()).isEqualTo("STEADY");
    }

    @Test
    void yieldCurveMatchesGlobalDailyYield() {
        // world.delve.daily_yield = 100,70,50,30,30
        assertThat(archetype.yieldPercent(0)).isEqualTo(100);
        assertThat(archetype.yieldPercent(1)).isEqualTo(70);
        assertThat(archetype.yieldPercent(4)).isEqualTo(30);
        assertThat(archetype.yieldPercent(99)).isEqualTo(30); // 越界取末档
    }

    @Test
    void rollStepAlwaysProducesNonNegativeRewards() {
        for (int i = 0; i < 200; i++) {
            DelveStepResult step = archetype.rollStep(ctx(3, 100));
            assertThat(step.exp()).isGreaterThanOrEqualTo(0);
            assertThat(step.spiritStone()).isGreaterThanOrEqualTo(0);
            assertThat(step.items()).allMatch(it -> it.quantity() >= 1);
        }
    }

    @Test
    void coreRewardGrantsStoneAndUsesDisplayName() {
        DelveStepResult core = archetype.coreReward(ctx(5, 100));
        assertThat(core.spiritStone()).isGreaterThan(0);
        assertThat(core.detail()).contains("百草灵田");
    }
}
