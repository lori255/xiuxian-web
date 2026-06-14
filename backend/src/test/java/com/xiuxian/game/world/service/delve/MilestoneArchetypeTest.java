package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class MilestoneArchetypeTest {

    private final MilestoneArchetype archetype = new MilestoneArchetype(GameConfigStub.create());

    private DelveContext core() {
        MapNode n = new MapNode();
        n.setId(15010L);
        n.setName("金丹照影台");
        n.setNodeType("SKY_CITY");
        return new DelveContext(n, "金丹照影台", 5, 5, 100,
                List.of(new DelveDrop("DAN_LIGHT", "丹光碎片", 100)), 0, 0);
    }

    @Test
    void codeIsMilestone() {
        assertThat(archetype.code()).isEqualTo("MILESTONE");
    }

    @Test
    void coreRewardDominatesPerStep() {
        long coreStone = archetype.coreReward(core()).spiritStone();
        long stepStone = archetype.rollStep(core()).spiritStone();
        assertThat(coreStone).isGreaterThan(stepStone);
    }
}
