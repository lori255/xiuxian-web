package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class CaveInModifierTest {

    private final CaveInModifier modifier = new CaveInModifier(GameConfigStub.create());

    private DelveContext mineCtx() {
        MapNode n = new MapNode();
        n.setId(15008L);
        n.setName("黑石矿脉");
        n.setNodeType("MINE");
        return new DelveContext(n, "黑石矿脉", 3, 5, 100,
                List.of(new DelveDrop("BLACK_IRON", "黑铁矿", 100)), 0, 0);
    }

    @Test
    void appliesOnlyToMine() {
        assertThat(modifier.appliesTo(mineCtx())).isTrue();
        MapNode herb = new MapNode();
        herb.setNodeType("HERB_FIELD");
        assertThat(modifier.appliesTo(new DelveContext(herb, "百草灵田", 3, 5, 100, List.of(), 0, 0))).isFalse();
    }

    @Test
    void caveInSometimesAltersOutcomeOverManyRolls() {
        DelveStepResult base = new DelveStepResult("采得灵材", "x", 10, 0,
                List.of(new DelveStepItem("BLACK_IRON", "黑铁矿", 2)));
        boolean changed = false;
        for (int i = 0; i < 500; i++) {
            DelveStepResult out = modifier.apply(base, mineCtx());
            if (!out.detail().equals(base.detail()) || out.exp() != base.exp()) {
                changed = true;
                break;
            }
        }
        assertThat(changed).isTrue();
    }
}
