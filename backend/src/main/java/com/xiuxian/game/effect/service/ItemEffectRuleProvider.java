package com.xiuxian.game.effect.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.effect.entity.EffectRule;
import com.xiuxian.game.effect.entity.EffectRuleItem;
import com.xiuxian.game.effect.mapper.EffectRuleItemMapper;
import com.xiuxian.game.effect.mapper.EffectRuleMapper;
import com.xiuxian.game.inventory.dto.ItemUsageVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import java.util.ArrayList;
import java.util.List;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class ItemEffectRuleProvider {

    private static final String OWNER_TYPE_ITEM = "ITEM";
    private static final String USAGE_TYPE_ITEM_EFFECT = "ITEM_EFFECT";
    private static final String DERIVED_FROM_EFFECT_RULE = "EFFECT_RULE";

    private final EffectRuleMapper effectRuleMapper;
    private final EffectRuleItemMapper effectRuleItemMapper;
    private final ItemEffectTextAssembler textAssembler;
    private final SourcePresentationAssembler presentationAssembler;

    public ItemEffectRuleProvider(
            EffectRuleMapper effectRuleMapper,
            EffectRuleItemMapper effectRuleItemMapper,
            ItemEffectTextAssembler textAssembler,
            SourcePresentationAssembler presentationAssembler
    ) {
        this.effectRuleMapper = effectRuleMapper;
        this.effectRuleItemMapper = effectRuleItemMapper;
        this.textAssembler = textAssembler;
        this.presentationAssembler = presentationAssembler;
    }

    public String effectText(ItemTemplate item) {
        return textAssembler.text(ruleItemsFor(item));
    }

    public List<ItemUsageVO> usagesFor(ItemTemplate item) {
        String detail = effectText(item);
        if (item == null || detail.isBlank()) {
            return List.of();
        }
        return List.of(presentationAssembler.usage(
                USAGE_TYPE_ITEM_EFFECT,
                item.getId(),
                item.getCode(),
                item.getName(),
                detail,
                "/inventory",
                "前往背包",
                "",
                List.of(item.getItemType()),
                10,
                DERIVED_FROM_EFFECT_RULE
        ));
    }

    /** 单物品启用规则项（配置静态数据，按 code 缓存；规则变更需失效 itemEffectRules 缓存）。 */
    @Cacheable(value = "itemEffectRules", key = "#item == null || #item.code == null ? '' : #item.code")
    public List<EffectRuleItem> ruleItemsFor(ItemTemplate item) {
        if (item == null || item.getCode() == null || item.getCode().isBlank()) {
            return List.of();
        }
        List<EffectRule> rules = effectRuleMapper.selectList(new LambdaQueryWrapper<EffectRule>()
                .eq(EffectRule::getOwnerType, OWNER_TYPE_ITEM)
                .eq(EffectRule::getOwnerCode, item.getCode())
                .eq(EffectRule::getEnabled, 1)
                .orderByAsc(EffectRule::getPriority)
                .orderByAsc(EffectRule::getId));
        if (rules == null || rules.isEmpty()) {
            return List.of();
        }
        List<EffectRuleItem> result = new ArrayList<>();
        for (EffectRule rule : rules) {
            if (rule == null || rule.getId() == null) {
                continue;
            }
            List<EffectRuleItem> items = effectRuleItemMapper.selectList(new LambdaQueryWrapper<EffectRuleItem>()
                    .eq(EffectRuleItem::getEffectRuleId, rule.getId())
                    .eq(EffectRuleItem::getEnabled, 1)
                    .orderByAsc(EffectRuleItem::getPriority)
                    .orderByAsc(EffectRuleItem::getId));
            if (items != null) {
                result.addAll(items);
            }
        }
        return List.copyOf(result);
    }
}
