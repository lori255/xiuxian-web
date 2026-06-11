package com.xiuxian.game.codex.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.codex.entity.CodexEntry;
import com.xiuxian.game.codex.entity.PlayerCodexUnlock;
import com.xiuxian.game.codex.mapper.CodexEntryMapper;
import com.xiuxian.game.codex.mapper.PlayerCodexUnlockMapper;
import com.xiuxian.game.effect.service.ItemEffectRuleProvider;
import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemPresentationService;
import com.xiuxian.game.inventory.source.ItemSourceAggregationService;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.realm.service.RealmService;
import java.util.List;
import org.junit.jupiter.api.Test;

class CodexItemServiceTest {

    @Test
    void itemsReturnsCodexItemEntriesWithNewSourceContract() {
        CodexEntryMapper codexEntryMapper = mock(CodexEntryMapper.class);
        PlayerCodexUnlockMapper playerCodexUnlockMapper = mock(PlayerCodexUnlockMapper.class);
        ItemTemplateMapper itemTemplateMapper = mock(ItemTemplateMapper.class);
        SourcePresentationAssembler presentationAssembler = mock(SourcePresentationAssembler.class);
        RarityService rarityService = mock(RarityService.class);
        RealmService realmService = mock(RealmService.class);
        ItemEffectRuleProvider effectRuleProvider = mock(ItemEffectRuleProvider.class);
        ItemSourceAggregationService sourceAggregationService = mock(ItemSourceAggregationService.class);
        ItemPresentationService itemPresentationService = mock(ItemPresentationService.class);
        SkillManualMapper skillManualMapper = mock(SkillManualMapper.class);
        SkillMapper skillMapper = mock(SkillMapper.class);
        CodexItemService service = new CodexItemService(
                codexEntryMapper,
                playerCodexUnlockMapper,
                itemTemplateMapper,
                presentationAssembler,
                rarityService,
                realmService,
                effectRuleProvider,
                sourceAggregationService,
                itemPresentationService,
                skillManualMapper,
                skillMapper
        );
        when(codexEntryMapper.selectList(any(Wrapper.class))).thenReturn(List.of(codexEntry()));
        when(itemTemplateMapper.selectList(any(Wrapper.class))).thenReturn(List.of(item()));
        when(playerCodexUnlockMapper.selectList(any(Wrapper.class))).thenReturn(List.of(unlock()));
        when(presentationAssembler.itemTypeName("PILL")).thenReturn("丹药");
        when(rarityService.getRarityName("COMMON")).thenReturn("凡品");
        when(realmService.getRealmName("QI_REFINING")).thenReturn("练气");
        when(effectRuleProvider.effectText(any(ItemTemplate.class))).thenReturn("恢复气血 20%");
        when(itemPresentationService.pillToxinPerUse(any(ItemTemplate.class))).thenReturn(5);
        when(sourceAggregationService.sourcesFor(any(ItemTemplate.class))).thenReturn(List.of(
                new ItemSourceVO("NPC_DROP", "怪物掉落", 3001L, "WILD_WOLF_DEMON", "灰鬃狼妖", "战胜后掉落", "/world?intent=ENCOUNTER", "前往挑战", List.of("战斗"), 10, "DROP_RULE")
        ));

        List<CodexItemEntryVO> items = service.items(42L);

        assertThat(items).hasSize(1);
        CodexItemEntryVO item = items.get(0);
        assertThat(item.codexEntryId()).isEqualTo(700000000000006001L);
        assertThat(item.itemId()).isEqualTo(6001L);
        assertThat(item.code()).isEqualTo("LOW_HEAL_PILL");
        assertThat(item.type()).isEqualTo("PILL");
        assertThat(item.typeName()).isEqualTo("丹药");
        assertThat(item.rarityName()).isEqualTo("凡品");
        assertThat(item.realmName()).isEqualTo("练气");
        assertThat(item.effectText()).isEqualTo("恢复气血 20%");
        assertThat(item.pillToxinPerUse()).isEqualTo(5);
        assertThat(item.unlocked()).isTrue();
        assertThat(item.sourcesPreview())
                .extracting(ItemSourceVO::sourceTypeName)
                .containsExactly("怪物掉落");
    }

    @Test
    void itemsSkipsDisabledCodexEntriesAndDisabledItems() {
        CodexEntryMapper codexEntryMapper = mock(CodexEntryMapper.class);
        PlayerCodexUnlockMapper playerCodexUnlockMapper = mock(PlayerCodexUnlockMapper.class);
        ItemTemplateMapper itemTemplateMapper = mock(ItemTemplateMapper.class);
        CodexItemService service = new CodexItemService(
                codexEntryMapper,
                playerCodexUnlockMapper,
                itemTemplateMapper,
                mock(SourcePresentationAssembler.class),
                mock(RarityService.class),
                mock(RealmService.class),
                mock(ItemEffectRuleProvider.class),
                mock(ItemSourceAggregationService.class),
                mock(ItemPresentationService.class),
                mock(SkillManualMapper.class),
                mock(SkillMapper.class)
        );
        CodexEntry visibleEntry = codexEntry();
        CodexEntry hiddenEntry = codexEntry();
        hiddenEntry.setId(700000000000006002L);
        hiddenEntry.setTargetCode("HIDDEN_ITEM");
        hiddenEntry.setVisible(0);
        ItemTemplate disabledItem = item();
        disabledItem.setCode("HIDDEN_ITEM");
        disabledItem.setEnabled(0);
        when(codexEntryMapper.selectList(any(Wrapper.class))).thenReturn(List.of(visibleEntry, hiddenEntry));
        when(itemTemplateMapper.selectList(any(Wrapper.class))).thenReturn(List.of(disabledItem));
        when(playerCodexUnlockMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        List<CodexItemEntryVO> items = service.items(42L);

        assertThat(items).isEmpty();
    }

    private CodexEntry codexEntry() {
        CodexEntry entry = new CodexEntry();
        entry.setId(700000000000006001L);
        entry.setEntryType("ITEM");
        entry.setTargetType("ITEM");
        entry.setTargetId(6001L);
        entry.setTargetCode("LOW_HEAL_PILL");
        entry.setName("小还丹");
        entry.setDescription("入门疗伤丹药");
        entry.setSortOrder(10);
        entry.setVisible(1);
        return entry;
    }

    private PlayerCodexUnlock unlock() {
        PlayerCodexUnlock unlock = new PlayerCodexUnlock();
        unlock.setId(710000000000000001L);
        unlock.setPlayerId(42L);
        unlock.setCodexEntryId(700000000000006001L);
        return unlock;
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
