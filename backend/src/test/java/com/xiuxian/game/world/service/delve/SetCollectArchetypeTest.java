package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class SetCollectArchetypeTest {

    private final SetCollectArchetype archetype = new SetCollectArchetype(GameConfigStub.create());

    private DelveContext ctx() {
        MapNode n = new MapNode();
        n.setId(15005L);
        n.setName("断碑遗迹");
        n.setNodeType("RUINS");
        return new DelveContext(n, "断碑遗迹", 3, 5, 100,
                List.of(new DelveDrop("RUIN_RUBBING", "残碑拓片", 100)), 0, 0);
    }

    @Test
    void codeIsSetCollect() {
        assertThat(archetype.code()).isEqualTo("SET_COLLECT");
    }

    @Test
    void mostStepsDropFragmentItem() {
        int withItem = 0;
        for (int i = 0; i < 200; i++) {
            if (!archetype.rollStep(ctx()).items().isEmpty()) {
                withItem++;
            }
        }
        assertThat(withItem).isGreaterThan(120); // 多数层稳掉碎片
    }
}
