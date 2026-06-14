package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class DynamicArchetypeTest {

    private final DynamicArchetype archetype = new DynamicArchetype(GameConfigStub.create());

    private DelveContext ctx(int skyPercent) {
        MapNode n = new MapNode();
        n.setId(15007L);
        n.setName("清溪渡口");
        n.setNodeType("FERRY");
        return new DelveContext(n, "清溪渡口", 3, 5, 100,
                List.of(new DelveDrop("TIDE_SHELL", "潮汐贝", 100)), 0, skyPercent);
    }

    @Test
    void codeIsDynamic() {
        assertThat(archetype.code()).isEqualTo("DYNAMIC");
    }

    @Test
    void favorableSkyRaisesAverageYield() {
        long calm = 0;
        long blessed = 0;
        for (int i = 0; i < 400; i++) {
            calm += archetype.rollStep(ctx(0)).exp();
            blessed += archetype.rollStep(ctx(30)).exp();
        }
        assertThat(blessed).isGreaterThan(calm);
    }
}
