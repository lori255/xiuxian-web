package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xiuxian.game.meta.service.GameConfigService;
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

    private DelveContext ctx(int depth, List<DelveDrop> drops) {
        MapNode n = new MapNode();
        n.setId(15004L);
        n.setName("迷雾林");
        n.setNodeType("FOREST");
        return new DelveContext(n, "迷雾林", depth, 5, 100, drops, 0, 0);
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
    void rareJackpotUsesDedicatedRareSlotAfterBaseDrop() {
        GameConfigService config = mock(GameConfigService.class);
        when(config.requiredIntList(eq("world.delve.jackpot.yield"))).thenReturn(List.of(100));
        when(config.intValue(eq("world.delve.jackpot.rare_chance_percent"), anyInt())).thenReturn(100);
        when(config.intValue(eq("world.delve.jackpot.rare_stone_per_depth"), anyInt())).thenReturn(30);
        JackpotArchetype forcedJackpot = new JackpotArchetype(config);

        DelveStepResult result = forcedJackpot.rollStep(ctx(1, List.of(
                new DelveDrop("SPIRIT_HERB", "凝露草", 100),
                new DelveDrop("PURE_JADE_MARROW", "无垢玉髓", 0)
        )));

        assertThat(result.items()).singleElement()
                .extracting(DelveStepItem::code)
                .isEqualTo("PURE_JADE_MARROW");
    }

    @Test
    void coreRewardGrantsStoneAndItems() {
        DelveStepResult core = archetype.coreReward(ctx(5));
        assertThat(core.spiritStone()).isGreaterThan(0);
        assertThat(core.items()).isNotEmpty();
    }
}
