package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class JackpotArchetypeTest {

    private final JackpotArchetype archetype = new JackpotArchetype(GameConfigStub.create());

    private DelveContext ctx(int depth) {
        MapNode n = new MapNode();
        n.setId(15004L);
        n.setName("迷雾林");
        n.setNodeType("FOREST");
        return new DelveContext(n, "迷雾林", depth, 5, 100,
                List.of(new DelveDrop("BEAST_CORE", "妖核", 100)), 0, 0);
    }

    @Test
    void codeIsJackpot() {
        assertThat(archetype.code()).isEqualTo("JACKPOT");
    }

    @Test
    void yieldDecaysSlowerThanSteady() {
        // 第 4 次仍 >= 90,远高于 STEADY 的 30
        assertThat(archetype.yieldPercent(4)).isGreaterThanOrEqualTo(90);
    }

    @Test
    void deepLayersCanProduceRareStoneJackpot() {
        boolean sawJackpot = false;
        for (int i = 0; i < 500; i++) {
            if (archetype.rollStep(ctx(5)).spiritStone() > 0) {
                sawJackpot = true;
                break;
            }
        }
        assertThat(sawJackpot).isTrue();
    }

    @Test
    void coreRewardGrantsStoneAndItems() {
        DelveStepResult core = archetype.coreReward(ctx(5));
        assertThat(core.spiritStone()).isGreaterThan(0);
        assertThat(core.items()).isNotEmpty();
    }
}
