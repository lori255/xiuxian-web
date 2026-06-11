package com.xiuxian.game.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.effect.service.ItemEffectRuleProvider;
import com.xiuxian.game.inventory.dto.ItemDetailVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.source.ItemSourceAggregationService;
import com.xiuxian.game.inventory.source.ItemUsageAggregationService;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.realm.service.RealmService;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemDetailServiceEffectRuleTest {

    @Test
    void detailUsesEffectRuleTextBeforeLegacyEffectJson() {
        ItemTemplateMapper itemTemplateMapper = mock(ItemTemplateMapper.class);
        ItemEffectRuleProvider effectRuleProvider = mock(ItemEffectRuleProvider.class);
        ItemDetailService service = new ItemDetailService(
                itemTemplateMapper,
                mock(ItemSourceAggregationService.class),
                mock(ItemUsageAggregationService.class),
                effectRuleProvider,
                mock(SourcePresentationAssembler.class),
                mock(RarityService.class),
                mock(RealmService.class),
                mock(SkillManualMapper.class),
                mock(SkillMapper.class)
        );
        ItemTemplate item = item();
        when(itemTemplateMapper.selectOne(any(Wrapper.class))).thenReturn(item);
        when(effectRuleProvider.effectText(item)).thenReturn("恢复气血 30%");

        ItemDetailVO detail = service.detail("LOW_HEAL_PILL");

        assertThat(detail.effectText()).isEqualTo("恢复气血 30%");
    }

    @Test
    void detailFallsBackToLegacyEffectJsonWhenNoEffectRuleTextExists() {
        ItemTemplateMapper itemTemplateMapper = mock(ItemTemplateMapper.class);
        ItemEffectRuleProvider effectRuleProvider = mock(ItemEffectRuleProvider.class);
        ItemDetailService service = new ItemDetailService(
                itemTemplateMapper,
                mock(ItemSourceAggregationService.class),
                mock(ItemUsageAggregationService.class),
                effectRuleProvider,
                mock(SourcePresentationAssembler.class),
                mock(RarityService.class),
                mock(RealmService.class),
                mock(SkillManualMapper.class),
                mock(SkillMapper.class)
        );
        ItemTemplate item = item();
        when(itemTemplateMapper.selectOne(any(Wrapper.class))).thenReturn(item);
        when(effectRuleProvider.effectText(item)).thenReturn("");

        ItemDetailVO detail = service.detail("LOW_HEAL_PILL");

        assertThat(detail.effectText()).isEqualTo("");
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
