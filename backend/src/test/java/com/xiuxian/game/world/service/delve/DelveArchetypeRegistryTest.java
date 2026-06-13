package com.xiuxian.game.world.service.delve;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class DelveArchetypeRegistryTest {

    private DelveArchetypeRegistry steadyOnly() {
        SteadyArchetype steady = new SteadyArchetype(GameConfigStub.create());
        return new DelveArchetypeRegistry(List.of(steady), GameConfigStub.create());
    }

    private MapNode node(String nodeType, String archetypeCode) {
        MapNode n = new MapNode();
        n.setId(1L);
        n.setNodeType(nodeType);
        n.setArchetypeCode(archetypeCode);
        return n;
    }

    @Test
    void explicitOverrideWins() {
        assertThat(steadyOnly().resolve(node("FOREST", "STEADY")).code()).isEqualTo("STEADY");
    }

    @Test
    void unresolvableArchetypeFallsBackToSteady() {
        // FOREST 映射 JACKPOT,但本注册表只注册了 STEADY -> 解析不到时回退已注册的 STEADY
        assertThat(steadyOnly().resolve(node("FOREST", null)).code()).isEqualTo("STEADY");
    }

    @Test
    void unknownNodeTypeUsesDefault() {
        assertThat(steadyOnly().resolve(node("UNKNOWN_TYPE", null)).code()).isEqualTo("STEADY");
    }
}
