package com.xiuxian.game.codex.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.codex.entity.CodexEntry;
import com.xiuxian.game.codex.mapper.CodexEntryMapper;
import com.xiuxian.game.codex.mapper.PlayerCodexUnlockMapper;
import com.xiuxian.game.effect.service.ItemEffectRuleProvider;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.inventory.source.ItemSourceAggregationService;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.realm.service.RealmService;
import java.util.List;
import org.junit.jupiter.api.Test;

class CodexItemServiceEffectRuleTest {

    @Test
    void codexItemsUseEffectRuleText() {
        CodexEntryMapper codexEntryMapper = mock(CodexEntryMapper.class);
        PlayerCodexUnlockMapper playerCodexUnlockMapper = mock(PlayerCodexUnlockMapper.class);
        ItemTemplateMapper itemTemplateMapper = mock(ItemTemplateMapper.class);
        ItemEffectRuleProvider effectRuleProvider = mock(ItemEffectRuleProvider.class);
        CodexItemService service = new CodexItemService(
                codexEntryMapper,
                playerCodexUnlockMapper,
                itemTemplateMapper,
                mock(SourcePresentationAssembler.class),
                mock(RarityService.class),
                mock(RealmService.class),
                effectRuleProvider,
                mock(ItemSourceAggregationService.class),
                mock(ItemPresentationService.class),
                mock(SkillManualMapper.class),
                mock(SkillMapper.class)
        );
        ItemTemplate item = item();
        when(codexEntryMapper.selectList(any(Wrapper.class))).thenReturn(List.of(entry()));
        when(itemTemplateMapper.selectList(any(Wrapper.class))).thenReturn(List.of(item));
        when(playerCodexUnlockMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(effectRuleProvider.effectText(item)).thenReturn("修为 +80");

        List<CodexItemEntryVO> items = service.items(42L);

        assertThat(items).hasSize(1);
        assertThat(items.get(0).effectText()).isEqualTo("修为 +80");
    }

    private CodexEntry entry() {
        CodexEntry entry = new CodexEntry();
        entry.setId(700000000000006002L);
        entry.setEntryType("ITEM");
        entry.setTargetType("ITEM");
        entry.setTargetId(6002L);
        entry.setTargetCode("LOW_QI_PILL");
        entry.setVisible(1);
        entry.setSortOrder(10);
        return entry;
    }

    private ItemTemplate item() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6002L);
        item.setCode("LOW_QI_PILL");
        item.setName("聚气丹");
        item.setItemType("PILL");
        item.setRarity("COMMON");
        item.setRealmRequired("QI_REFINING");
        item.setDescription("入门修行丹药");
        item.setEnabled(1);
        return item;
    }
}
