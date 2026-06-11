package com.xiuxian.game.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.effect.service.ItemEffectRuleProvider;
import com.xiuxian.game.inventory.dto.ItemDetailVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.source.ItemSourceAggregationService;
import com.xiuxian.game.inventory.source.ItemUsageAggregationService;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillManual;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.rarity.service.RarityService;
import com.xiuxian.game.realm.service.RealmService;
import org.springframework.stereotype.Service;

@Service
public class ItemDetailService {

    private final ItemTemplateMapper itemTemplateMapper;
    private final ItemSourceAggregationService sourceAggregationService;
    private final ItemUsageAggregationService usageAggregationService;
    private final ItemEffectRuleProvider effectRuleProvider;
    private final SourcePresentationAssembler presentationAssembler;
    private final RarityService rarityService;
    private final RealmService realmService;
    private final SkillManualMapper skillManualMapper;
    private final SkillMapper skillMapper;

    public ItemDetailService(
            ItemTemplateMapper itemTemplateMapper,
            ItemSourceAggregationService sourceAggregationService,
            ItemUsageAggregationService usageAggregationService,
            ItemEffectRuleProvider effectRuleProvider,
            SourcePresentationAssembler presentationAssembler,
            RarityService rarityService,
            RealmService realmService,
            SkillManualMapper skillManualMapper,
            SkillMapper skillMapper
    ) {
        this.itemTemplateMapper = itemTemplateMapper;
        this.sourceAggregationService = sourceAggregationService;
        this.usageAggregationService = usageAggregationService;
        this.effectRuleProvider = effectRuleProvider;
        this.presentationAssembler = presentationAssembler;
        this.rarityService = rarityService;
        this.realmService = realmService;
        this.skillManualMapper = skillManualMapper;
        this.skillMapper = skillMapper;
    }

    public ItemDetailVO detail(String code) {
        if (code == null || code.isBlank()) {
            throw new BusinessException("物品不存在");
        }
        ItemTemplate item = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .eq(ItemTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (item == null) {
            throw new BusinessException("物品不存在");
        }
        return new ItemDetailVO(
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
                sourceAggregationService.sourcesFor(item),
                usageAggregationService.usagesFor(item)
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
