package com.xiuxian.game.inventory.source;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.dto.ItemUsageVO;
import com.xiuxian.game.meta.service.MetaCodeRegistryService;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourcePresentationAssemblerTest {

    @Test
    void sourceTypeNameComesFromMetaCodeRegistry() {
        MetaCodeRegistryService metaCodeRegistryService = mock(MetaCodeRegistryService.class);
        when(metaCodeRegistryService.name("SOURCE_TYPE", "NPC_DROP")).thenReturn("规则怪物掉落");
        SourcePresentationAssembler assembler = new SourcePresentationAssembler(metaCodeRegistryService);

        ItemSourceVO source = assembler.source(
                "NPC_DROP",
                3001L,
                "WILD_WOLF_DEMON",
                "灰鬃狼妖",
                "战胜后掉落",
                "/world?intent=ENCOUNTER",
                "前往挑战",
                List.of("战斗"),
                10,
                "DROP_RULE"
        );

        assertThat(source.sourceTypeName()).isEqualTo("规则怪物掉落");
    }

    @Test
    void usageTypeNameComesFromMetaCodeRegistry() {
        MetaCodeRegistryService metaCodeRegistryService = mock(MetaCodeRegistryService.class);
        when(metaCodeRegistryService.name("USAGE_TYPE", "ITEM_EFFECT")).thenReturn("规则使用效果");
        SourcePresentationAssembler assembler = new SourcePresentationAssembler(metaCodeRegistryService);

        ItemUsageVO usage = assembler.usage(
                "ITEM_EFFECT",
                6001L,
                "LOW_HEAL_PILL",
                "小还丹",
                "恢复气血",
                "/inventory",
                "前往背包",
                "",
                List.of("丹药"),
                10,
                "LEGACY_ITEM_EFFECT"
        );

        assertThat(usage.usageTypeName()).isEqualTo("规则使用效果");
    }

    @Test
    void itemTypeNameComesFromMetaCodeRegistry() {
        MetaCodeRegistryService metaCodeRegistryService = mock(MetaCodeRegistryService.class);
        when(metaCodeRegistryService.name("ITEM_TYPE", "PILL")).thenReturn("规则丹药");
        SourcePresentationAssembler assembler = new SourcePresentationAssembler(metaCodeRegistryService);

        String itemTypeName = assembler.itemTypeName("PILL");

        assertThat(itemTypeName).isEqualTo("规则丹药");
    }

    @Test
    void fallsBackWhenMetaCodeRegistryHasNoDisplayName() {
        MetaCodeRegistryService metaCodeRegistryService = mock(MetaCodeRegistryService.class);
        when(metaCodeRegistryService.name("SOURCE_TYPE", "NPC_DROP")).thenReturn("NPC_DROP");
        when(metaCodeRegistryService.name("ITEM_TYPE", "PILL")).thenReturn("PILL");
        SourcePresentationAssembler assembler = new SourcePresentationAssembler(metaCodeRegistryService);

        ItemSourceVO source = assembler.source(
                "NPC_DROP",
                3001L,
                "WILD_WOLF_DEMON",
                "灰鬃狼妖",
                "战胜后掉落",
                "/world?intent=ENCOUNTER",
                "前往挑战",
                List.of("战斗"),
                10,
                "DROP_RULE"
        );

        assertThat(source.sourceTypeName()).isEqualTo("怪物掉落");
        assertThat(assembler.itemTypeName("PILL")).isEqualTo("丹药");
    }
}
