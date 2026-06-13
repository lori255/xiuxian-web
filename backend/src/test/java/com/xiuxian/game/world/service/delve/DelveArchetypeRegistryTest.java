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

    private DelveArchetypeRegistry fullRegistry() {
        var cfg = GameConfigStub.create();
        return new DelveArchetypeRegistry(List.of(
                new SteadyArchetype(cfg), new JackpotArchetype(cfg),
                new SetCollectArchetype(cfg), new MilestoneArchetype(cfg), new DynamicArchetype(cfg)), cfg);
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

    @Test
    void nodeTypeMapsToConfiguredArchetypes() {
        assertThat(fullRegistry().resolve(node("FOREST", null)).code()).isEqualTo("JACKPOT");
        assertThat(fullRegistry().resolve(node("RUINS", null)).code()).isEqualTo("SET_COLLECT");
        assertThat(fullRegistry().resolve(node("SKY_CITY", null)).code()).isEqualTo("MILESTONE");
        assertThat(fullRegistry().resolve(node("HERB_FIELD", null)).code()).isEqualTo("STEADY");
    }

    @Test
    void explicitOverrideStillWinsInFullRegistry() {
        assertThat(fullRegistry().resolve(node("FOREST", "DYNAMIC")).code()).isEqualTo("DYNAMIC");
    }
}
