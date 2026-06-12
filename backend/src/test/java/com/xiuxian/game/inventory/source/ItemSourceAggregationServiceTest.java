package com.xiuxian.game.inventory.source;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.drop.source.DropRuleSourceProvider;
import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import java.util.Arrays;
import java.util.List;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;

class ItemSourceAggregationServiceTest {

    @Test
    void npcSourcesComeFromDropRuleProvider() {
        StubDropRuleSourceProvider dropRuleSourceProvider = new StubDropRuleSourceProvider();
        ItemSourceAggregationService service = service(dropRuleSourceProvider);
        dropRuleSourceProvider.npcSources = List.of(
                new ItemSourceVO("NPC_DROP", "怪物掉落", 3001L, "WILD_WOLF_DEMON", "灰鬃狼妖", "战胜后掉落，概率 12%", "/world?intent=ENCOUNTER", "前往挑战", List.of("战斗"), 10, "DROP_RULE")
        );

        List<ItemSourceVO> sources = service.sourcesFor(item());

        assertThat(sources)
                .extracting(ItemSourceVO::sourceType, ItemSourceVO::derivedFrom)
                .containsExactly(Tuple.tuple("NPC_DROP", "DROP_RULE"));
    }

    @Test
    void mapNodeSourcesComeFromDropRuleProvider() {
        StubDropRuleSourceProvider dropRuleSourceProvider = new StubDropRuleSourceProvider();
        ItemSourceAggregationService service = service(dropRuleSourceProvider);
        dropRuleSourceProvider.mapNodeSources = List.of(
                new ItemSourceVO("MAP_NODE_DROP", "地图产出", 1103L, "MIST_FOREST_NODE", "迷雾林", "采集/探幽可获得 铁木剑", "/world?nodeId=1103&intent=RESOURCE", "前往地点", List.of("地图"), 20, "DROP_RULE")
        );

        List<ItemSourceVO> sources = service.sourcesFor(item());

        assertThat(sources)
                .extracting(ItemSourceVO::sourceType, ItemSourceVO::derivedFrom)
                .containsExactly(Tuple.tuple("MAP_NODE_DROP", "DROP_RULE"));
    }

    @Test
    void returnsEmptySourcesWhenDropRuleProviderHasNone() {
        // 4.8 起无 legacy 回退：drop_rule 没有来源就是没有来源。
        StubDropRuleSourceProvider dropRuleSourceProvider = new StubDropRuleSourceProvider();
        ItemSourceAggregationService service = service(dropRuleSourceProvider);

        List<ItemSourceVO> sources = service.sourcesFor(item());

        assertThat(sources).isEmpty();
    }

    @Test
    void sortsSourcesByPriorityAndDeduplicates() {
        StubDropRuleSourceProvider dropRuleSourceProvider = new StubDropRuleSourceProvider();
        ItemSourceAggregationService service = service(dropRuleSourceProvider);
        ItemSourceVO npcSource = new ItemSourceVO("NPC_DROP", "怪物掉落", 3001L, "WILD_WOLF_DEMON", "灰鬃狼妖", "战胜后掉落，概率 12%", "/world?intent=ENCOUNTER", "前往挑战", List.of("战斗"), 10, "DROP_RULE");
        dropRuleSourceProvider.npcSources = List.of(npcSource, npcSource);
        dropRuleSourceProvider.mapNodeSources = List.of(
                new ItemSourceVO("MAP_NODE_DROP", "地图产出", 1103L, "MIST_FOREST_NODE", "迷雾林", "采集/探幽可获得 铁木剑", "/world?nodeId=1103&intent=RESOURCE", "前往地点", List.of("地图"), 20, "DROP_RULE")
        );

        List<ItemSourceVO> sources = service.sourcesFor(item());

        assertThat(sources)
                .extracting(ItemSourceVO::sourceType)
                .containsExactly("NPC_DROP", "MAP_NODE_DROP");
    }

    @Test
    void ignoresNullProviderResultsAndNullSources() {
        StubDropRuleSourceProvider dropRuleSourceProvider = new StubDropRuleSourceProvider();
        ItemSourceAggregationService service = service(dropRuleSourceProvider);
        ItemSourceVO mapSource = new ItemSourceVO("MAP_NODE_DROP", "地图产出", 1103L, "MIST_FOREST_NODE", "迷雾林", "采集/探幽可获得 铁木剑", "/world?nodeId=1103&intent=RESOURCE", "前往地点", List.of("地图"), 20, "DROP_RULE");
        dropRuleSourceProvider.npcSources = null;
        dropRuleSourceProvider.mapNodeSources = Arrays.asList(null, mapSource);

        List<ItemSourceVO> sources = service.sourcesFor(item());

        assertThat(sources)
                .extracting(ItemSourceVO::sourceType)
                .containsExactly("MAP_NODE_DROP");
    }

    private ItemSourceAggregationService service(DropRuleSourceProvider dropRuleSourceProvider) {
        return new ItemSourceAggregationService(
                dropRuleSourceProvider,
                new StubRecipeRelationProvider(),
                new StubMerchantOfferRelationProvider(),
                new StubSectShopRelationProvider()
        );
    }

    private ItemTemplate item() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6101L);
        item.setCode("IRONWOOD_SWORD");
        item.setName("铁木剑");
        item.setEnabled(1);
        return item;
    }

    private static class StubDropRuleSourceProvider extends DropRuleSourceProvider {
        private List<ItemSourceVO> npcSources = List.of();
        private List<ItemSourceVO> mapNodeSources = List.of();

        private StubDropRuleSourceProvider() {
            super(null, null);
        }

        @Override
        public List<ItemSourceVO> npcDropSourcesFor(ItemTemplate item) {
            return npcSources;
        }

        @Override
        public List<ItemSourceVO> mapNodeDropSourcesFor(ItemTemplate item) {
            return mapNodeSources;
        }
    }

    private static class StubRecipeRelationProvider extends RecipeRelationProvider {
        private StubRecipeRelationProvider() {
            super(null, null, null, null, null);
        }

        @Override
        public List<ItemSourceVO> outputSourcesFor(ItemTemplate item) {
            return List.of();
        }
    }

    private static class StubMerchantOfferRelationProvider extends MerchantOfferRelationProvider {
        private StubMerchantOfferRelationProvider() {
            super(null, null);
        }

        @Override
        public List<ItemSourceVO> sourcesFor(String itemCode) {
            return List.of();
        }
    }

    private static class StubSectShopRelationProvider extends SectShopRelationProvider {
        private StubSectShopRelationProvider() {
            super(null, null);
        }

        @Override
        public List<ItemSourceVO> sourcesFor(ItemTemplate item) {
            return List.of();
        }
    }
}
