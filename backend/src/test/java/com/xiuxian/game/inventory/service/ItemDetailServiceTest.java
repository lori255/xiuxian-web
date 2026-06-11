package com.xiuxian.game.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.effect.service.ItemEffectRuleProvider;
import com.xiuxian.game.inventory.dto.ItemDetailVO;
import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.dto.ItemUsageVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.source.ItemSourceAggregationService;
import com.xiuxian.game.inventory.source.ItemUsageAggregationService;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import com.xiuxian.game.meta.service.MetaCodeRegistryService;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.realm.service.RealmService;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemDetailServiceTest {

    @Test
    void detailReturnsNewSourceAndUsageContractForSingleItem() {
        ItemTemplateMapper itemTemplateMapper = mock(ItemTemplateMapper.class);
        ItemSourceAggregationService sourceAggregationService = mock(ItemSourceAggregationService.class);
        ItemUsageAggregationService usageAggregationService = mock(ItemUsageAggregationService.class);
        ItemEffectRuleProvider effectRuleProvider = mock(ItemEffectRuleProvider.class);
        RarityService rarityService = mock(RarityService.class);
        RealmService realmService = mock(RealmService.class);
        MetaCodeRegistryService metaCodeRegistryService = mock(MetaCodeRegistryService.class);
        when(metaCodeRegistryService.name("ITEM_TYPE", "PILL")).thenReturn("PILL");
        SourcePresentationAssembler presentationAssembler = new SourcePresentationAssembler(metaCodeRegistryService);
        ItemDetailService itemDetailService = new ItemDetailService(
                itemTemplateMapper,
                sourceAggregationService,
                usageAggregationService,
                effectRuleProvider,
                presentationAssembler,
                rarityService,
                realmService,
                mock(SkillManualMapper.class),
                mock(SkillMapper.class)
        );
        when(itemTemplateMapper.selectOne(any(Wrapper.class))).thenReturn(item());
        when(rarityService.getRarityName("COMMON")).thenReturn("凡品");
        when(realmService.getRealmName("QI_REFINING")).thenReturn("练气");
        when(effectRuleProvider.effectText(any(ItemTemplate.class))).thenReturn("恢复气血 20%");
        when(sourceAggregationService.sourcesFor(any(ItemTemplate.class))).thenReturn(List.of(
                new ItemSourceVO("NPC_DROP", "怪物掉落", 3001L, "GREY_WOLF", "灰鬃狼妖", "战胜后概率掉落", "/world?intent=ENCOUNTER", "前往挑战", List.of("战斗"), 10, "LEGACY_NPC_DROP")
        ));
        when(usageAggregationService.usagesFor(any(ItemTemplate.class))).thenReturn(List.of(
                new ItemUsageVO("ITEM_EFFECT", "使用效果", 6001L, "LOW_HEAL_PILL", "小还丹", "恢复气血 20%", "/inventory", "前往背包", "", List.of("丹药"), 10, "LEGACY_ITEM_EFFECT")
        ));

        ItemDetailVO detail = itemDetailService.detail("LOW_HEAL_PILL");

        assertThat(detail.code()).isEqualTo("LOW_HEAL_PILL");
        assertThat(detail.type()).isEqualTo("PILL");
        assertThat(detail.typeName()).isEqualTo("丹药");
        assertThat(detail.rarityName()).isEqualTo("凡品");
        assertThat(detail.realmName()).isEqualTo("练气");
        assertThat(detail.effectText()).isEqualTo("恢复气血 20%");
        assertThat(detail.sources())
                .extracting(ItemSourceVO::sourceTypeName)
                .containsExactly("怪物掉落");
        assertThat(detail.usages())
                .extracting(ItemUsageVO::usageTypeName)
                .containsExactly("使用效果");
    }

    private ItemTemplate item() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6001L);
        item.setCode("LOW_HEAL_PILL");
        item.setName("小还丹");
        item.setItemType("PILL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");
        item.setDescription("入门疗伤丹药");
        item.setEnabled(1);
        return item;
    }
}
