package com.xiuxian.game.codex.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillManual;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.realm.service.RealmService;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class CodexItemService {

    private static final String ENTRY_TYPE_ITEM = "ITEM";
    private static final String TARGET_TYPE_ITEM = "ITEM";

    private final CodexEntryMapper codexEntryMapper;
    private final PlayerCodexUnlockMapper playerCodexUnlockMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final SourcePresentationAssembler presentationAssembler;
    private final RarityService rarityService;
    private final RealmService realmService;
    private final ItemEffectRuleProvider effectRuleProvider;
    private final ItemSourceAggregationService sourceAggregationService;
    private final ItemPresentationService itemPresentationService;
    private final SkillManualMapper skillManualMapper;
    private final SkillMapper skillMapper;

    public CodexItemService(
            CodexEntryMapper codexEntryMapper,
            PlayerCodexUnlockMapper playerCodexUnlockMapper,
            ItemTemplateMapper itemTemplateMapper,
            SourcePresentationAssembler presentationAssembler,
            RarityService rarityService,
            RealmService realmService,
            ItemEffectRuleProvider effectRuleProvider,
            ItemSourceAggregationService sourceAggregationService,
            ItemPresentationService itemPresentationService,
            SkillManualMapper skillManualMapper,
            SkillMapper skillMapper
    ) {
        this.codexEntryMapper = codexEntryMapper;
        this.playerCodexUnlockMapper = playerCodexUnlockMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.presentationAssembler = presentationAssembler;
        this.rarityService = rarityService;
        this.realmService = realmService;
        this.effectRuleProvider = effectRuleProvider;
        this.sourceAggregationService = sourceAggregationService;
        this.itemPresentationService = itemPresentationService;
        this.skillManualMapper = skillManualMapper;
        this.skillMapper = skillMapper;
    }

    public List<CodexItemEntryVO> items(Long playerId) {
        List<CodexEntry> entries = codexEntryMapper.selectList(new LambdaQueryWrapper<CodexEntry>()
                .eq(CodexEntry::getEntryType, ENTRY_TYPE_ITEM)
                .eq(CodexEntry::getTargetType, TARGET_TYPE_ITEM)
                .eq(CodexEntry::getVisible, 1)
                .orderByAsc(CodexEntry::getSortOrder)
                .orderByAsc(CodexEntry::getTargetCode));
        if (entries.isEmpty()) {
            return List.of();
        }

        Map<String, ItemTemplate> itemByCode = enabledItemsByCode();
        Set<Long> unlockedEntryIds = unlockedEntryIds(playerId);
        return entries.stream()
                .filter(entry -> Integer.valueOf(1).equals(entry.getVisible()))
                .map(entry -> toItem(entry, itemByCode.get(entry.getTargetCode()), unlockedEntryIds))
                .filter(item -> item != null)
                .sorted(Comparator
                        .comparing(CodexItemEntryVO::sortOrder, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(CodexItemEntryVO::name, Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    private Map<String, ItemTemplate> enabledItemsByCode() {
        Map<String, ItemTemplate> result = new LinkedHashMap<>();
        for (ItemTemplate item : itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getEnabled, 1))) {
            if (item.getCode() != null && Integer.valueOf(1).equals(item.getEnabled())) {
                result.put(item.getCode(), item);
            }
        }
        return result;
    }

    private Set<Long> unlockedEntryIds(Long playerId) {
        if (playerId == null) {
            return Set.of();
        }
        Set<Long> result = new HashSet<>();
        for (PlayerCodexUnlock unlock : playerCodexUnlockMapper.selectList(new LambdaQueryWrapper<PlayerCodexUnlock>()
                .eq(PlayerCodexUnlock::getPlayerId, playerId))) {
            if (unlock.getCodexEntryId() != null) {
                result.add(unlock.getCodexEntryId());
            }
        }
        return result;
    }

    private CodexItemEntryVO toItem(CodexEntry entry, ItemTemplate item, Set<Long> unlockedEntryIds) {
        if (entry == null || item == null || !Integer.valueOf(1).equals(item.getEnabled())) {
            return null;
        }
        List<ItemSourceVO> sources = sourceAggregationService.sourcesFor(item);
        return new CodexItemEntryVO(
                entry.getId(),
                item.getId(),
                item.getCode(),
                item.getName(),
                item.getItemType(),
                presentationAssembler.itemTypeName(item.getItemType()),
                item.getRarity(),
                rarityService.getRarityName(item.getRarity()),
                item.getRealmRequired(),
                realmService.getRealmName(item.getRealmRequired()),
                item.getDescription(),
                effectText(item),
                spiritRootRequired(item),
                itemPresentationService.pillToxinPerUse(item),
                unlockedEntryIds.contains(entry.getId()),
                sources,
                entry.getSortOrder()
        );
    }

    private String effectText(ItemTemplate item) {
        return effectRuleProvider.effectText(item);
    }

    private String spiritRootRequired(ItemTemplate item) {
        if (item == null || !"SKILL_MANUAL".equals(item.getItemType())) {
            return null;
        }
        SkillManual manual = skillManualMapper.selectOne(new LambdaQueryWrapper<SkillManual>()
                .eq(SkillManual::getItemTemplateId, item.getId())
                .eq(SkillManual::getEnabled, 1)
                .last("LIMIT 1"));
        if (manual == null || manual.getSkillId() == null) {
            return null;
        }
        Skill skill = skillMapper.selectById(manual.getSkillId());
        return skill == null ? null : skill.getElement();
    }
}
