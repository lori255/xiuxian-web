package com.xiuxian.game.drop.source;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import com.xiuxian.game.meta.service.MetaCodeRegistryService;
import java.math.BigDecimal;
import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DropRuleSourceProviderTest {

    @Test
    void returnsOnlyItemDropSourcesFromDropRules() {
        DropRuleItemMapper mapper = mapper(List.of(
                new DropRuleItemMapper.NpcItemDropSourceRow(9001L, 3001L, "WILD_WOLF_DEMON", "灰鬃狼妖", "IRONWOOD_SWORD", new BigDecimal("0.120000"), 1, 1)
        ), List.of());
        DropRuleSourceProvider provider = new DropRuleSourceProvider(mapper, assembler());
        ItemTemplate item = new ItemTemplate();
        item.setCode("IRONWOOD_SWORD");

        List<ItemSourceVO> sources = provider.npcDropSourcesFor(item);

        assertThat(sources).hasSize(1);
        assertThat(sources.get(0).sourceType()).isEqualTo("NPC_DROP");
        assertThat(sources.get(0).derivedFrom()).isEqualTo("DROP_RULE");
        assertThat(sources.get(0).detail()).contains("概率 12%");
    }

    @Test
    void returnsMapNodeItemSourcesFromDropRules() {
        DropRuleItemMapper mapper = mapper(List.of(), List.of(
                new DropRuleItemMapper.MapNodeItemDropSourceRow(9101L, 1103L, "MIST_FOREST_NODE", "迷雾林", "GATHER", "SPIRIT_HERB", "灵草", 1, 2, 100)
        ));
        DropRuleSourceProvider provider = new DropRuleSourceProvider(mapper, assembler());
        ItemTemplate item = new ItemTemplate();
        item.setCode("SPIRIT_HERB");

        List<ItemSourceVO> sources = provider.mapNodeDropSourcesFor(item);

        assertThat(sources).hasSize(1);
        assertThat(sources.get(0).sourceType()).isEqualTo("MAP_NODE_DROP");
        assertThat(sources.get(0).sourceCode()).isEqualTo("MIST_FOREST_NODE");
        assertThat(sources.get(0).derivedFrom()).isEqualTo("DROP_RULE");
        assertThat(sources.get(0).detail()).contains("采集/探幽可获得 灵草");
    }

    private DropRuleItemMapper mapper(
            List<DropRuleItemMapper.NpcItemDropSourceRow> npcRows,
            List<DropRuleItemMapper.MapNodeItemDropSourceRow> mapNodeRows
    ) {
        return (DropRuleItemMapper) Proxy.newProxyInstance(
                DropRuleItemMapper.class.getClassLoader(),
                new Class<?>[]{DropRuleItemMapper.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "selectEnabledNpcItemSourcesByItemCode" -> npcRows;
                    case "selectEnabledMapNodeItemSourcesByItemCode" -> mapNodeRows;
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    private SourcePresentationAssembler assembler() {
        MetaCodeRegistryService metaCodeRegistryService = mock(MetaCodeRegistryService.class);
        when(metaCodeRegistryService.name(anyString(), anyString())).thenAnswer(invocation -> invocation.getArgument(1));
        return new SourcePresentationAssembler(metaCodeRegistryService);
    }
}
