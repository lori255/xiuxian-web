package com.xiuxian.game.effect.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.effect.entity.EffectRule;
import com.xiuxian.game.effect.entity.EffectRuleItem;
import com.xiuxian.game.effect.mapper.EffectRuleItemMapper;
import com.xiuxian.game.effect.mapper.EffectRuleMapper;
import com.xiuxian.game.effect.model.EffectPreviewItem;
import com.xiuxian.game.effect.model.ItemEffectSpec;
import com.xiuxian.game.effect.model.ItemEffectType;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.player.service.EquipmentEffect;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * effect_rule 执行读取入口：物品使用效果与装备效果的唯一数据源
 * （替代旧 ItemEffectParser / EquipmentEffectParser 对 item_template.effect_json 的解析）。
 * 单物品读取经 ItemEffectRuleProvider 的 itemEffectRules 缓存；列表预览走批量查询。
 */
@Service
public class ItemEffectExecutionService {

    private static final Set<String> ALLOWED_SLOTS = Set.of("WEAPON", "ARMOR", "TALISMAN", "BOOTS");

    private final ItemEffectRuleProvider itemEffectRuleProvider;
    private final ItemEffectTextAssembler textAssembler;
    private final EffectRuleMapper effectRuleMapper;
    private final EffectRuleItemMapper effectRuleItemMapper;

    public ItemEffectExecutionService(
            ItemEffectRuleProvider itemEffectRuleProvider,
            ItemEffectTextAssembler textAssembler,
            EffectRuleMapper effectRuleMapper,
            EffectRuleItemMapper effectRuleItemMapper
    ) {
        this.itemEffectRuleProvider = itemEffectRuleProvider;
        this.textAssembler = textAssembler;
        this.effectRuleMapper = effectRuleMapper;
        this.effectRuleItemMapper = effectRuleItemMapper;
    }

    /** 可用物品（丹药/功法书等）使用效果。无规则即无效果。 */
    public List<ItemEffectSpec> usableEffects(ItemTemplate item) {
        List<ItemEffectSpec> specs = new ArrayList<>();
        for (EffectRuleItem ruleItem : itemEffectRuleProvider.ruleItemsFor(item)) {
            ItemEffectSpec spec = toUsableSpec(ruleItem);
            if (spec != null) {
                specs.add(spec);
            }
        }
        return List.copyOf(specs);
    }

    /**
     * 装备效果（槽位 + 属性加成）。与旧 EquipmentEffectParser 同语义：
     * 无槽位 / 槽位非法 / 无任何属性加成时抛业务异常。
     */
    public EquipmentEffect equipmentEffect(ItemTemplate item) {
        String slot = null;
        int hp = 0;
        int mp = 0;
        int attack = 0;
        int defense = 0;
        for (EffectRuleItem ruleItem : itemEffectRuleProvider.ruleItemsFor(item)) {
            String type = normalize(ruleItem.getEffectType());
            if ("EQUIPMENT_SLOT".equals(type)) {
                slot = normalize(ruleItem.getTargetCode());
            } else if ("STAT_BONUS".equals(type)) {
                int amount = positive(ruleItem.getValueAmount(), ruleItem.getPercentValue());
                switch (normalize(ruleItem.getStatKey())) {
                    case "HP" -> hp += amount;
                    case "MP" -> mp += amount;
                    case "ATTACK" -> attack += amount;
                    case "DEFENSE" -> defense += amount;
                    default -> {
                    }
                }
            }
        }
        if (slot == null || slot.isBlank()) {
            throw new BusinessException("装备槽位未配置");
        }
        if (!ALLOWED_SLOTS.contains(slot)) {
            throw new BusinessException("未知装备槽位：" + slot);
        }
        if (hp + mp + attack + defense <= 0) {
            throw new BusinessException("装备至少需要提供一项属性加成");
        }
        return new EquipmentEffect(slot, hp, mp, attack, defense);
    }

    /** 单物品结构化效果预览（详情页等）。 */
    public List<EffectPreviewItem> previewFor(ItemTemplate item) {
        return toPreview(itemEffectRuleProvider.ruleItemsFor(item));
    }

    /** 批量结构化效果预览（背包/坊市/商人/宗门商店等列表，防 N+1）。 */
    public Map<String, List<EffectPreviewItem>> previewByCodes(Collection<String> itemCodes) {
        Set<String> codes = new LinkedHashSet<>();
        if (itemCodes != null) {
            for (String code : itemCodes) {
                if (code != null && !code.isBlank()) {
                    codes.add(code);
                }
            }
        }
        if (codes.isEmpty()) {
            return Map.of();
        }
        List<EffectRule> rules = effectRuleMapper.selectList(new LambdaQueryWrapper<EffectRule>()
                .eq(EffectRule::getOwnerType, "ITEM")
                .in(EffectRule::getOwnerCode, codes)
                .eq(EffectRule::getEnabled, 1)
                .orderByAsc(EffectRule::getPriority)
                .orderByAsc(EffectRule::getId));
        if (rules.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> ownerCodeByRuleId = new LinkedHashMap<>();
        for (EffectRule rule : rules) {
            ownerCodeByRuleId.put(rule.getId(), rule.getOwnerCode());
        }
        List<EffectRuleItem> items = effectRuleItemMapper.selectList(new LambdaQueryWrapper<EffectRuleItem>()
                .in(EffectRuleItem::getEffectRuleId, ownerCodeByRuleId.keySet())
                .eq(EffectRuleItem::getEnabled, 1)
                .orderByAsc(EffectRuleItem::getPriority)
                .orderByAsc(EffectRuleItem::getId));
        Map<String, List<EffectRuleItem>> byOwnerCode = new LinkedHashMap<>();
        for (EffectRuleItem item : items) {
            String ownerCode = ownerCodeByRuleId.get(item.getEffectRuleId());
            if (ownerCode != null) {
                byOwnerCode.computeIfAbsent(ownerCode, ignored -> new ArrayList<>()).add(item);
            }
        }
        Map<String, List<EffectPreviewItem>> previews = new LinkedHashMap<>();
        for (Map.Entry<String, List<EffectRuleItem>> entry : byOwnerCode.entrySet()) {
            previews.put(entry.getKey(), toPreview(entry.getValue()));
        }
        return previews;
    }

    private List<EffectPreviewItem> toPreview(List<EffectRuleItem> ruleItems) {
        List<EffectPreviewItem> previews = new ArrayList<>();
        for (EffectRuleItem ruleItem : ruleItems) {
            String label = textAssembler.text(ruleItem);
            if (label.isBlank()) {
                continue;
            }
            String type = normalize(ruleItem.getEffectType());
            boolean percent = "HEAL_HP".equals(type) || "RESTORE_MP".equals(type)
                    || "PERCENT".equals(normalize(ruleItem.getValueType()));
            int value = "HEAL_HP".equals(type) || "RESTORE_MP".equals(type)
                    ? positive(ruleItem.getPercentValue(), ruleItem.getValueAmount())
                    : positive(ruleItem.getValueAmount(), ruleItem.getPercentValue());
            previews.add(new EffectPreviewItem(
                    type,
                    normalize(ruleItem.getStatKey()),
                    normalize(ruleItem.getTargetCode()),
                    value,
                    percent,
                    label
            ));
        }
        return List.copyOf(previews);
    }

    private ItemEffectSpec toUsableSpec(EffectRuleItem ruleItem) {
        String type = normalize(ruleItem.getEffectType());
        return switch (type) {
            case "HEAL_HP" -> new ItemEffectSpec(ItemEffectType.HEAL_HP, positive(ruleItem.getPercentValue(), ruleItem.getValueAmount()));
            case "RESTORE_MP" -> new ItemEffectSpec(ItemEffectType.RESTORE_MP, positive(ruleItem.getPercentValue(), ruleItem.getValueAmount()));
            case "ADD_EXP" -> new ItemEffectSpec(ItemEffectType.ADD_EXP, positive(ruleItem.getValueAmount(), ruleItem.getPercentValue()));
            case "REDUCE_PILL_TOXIN" -> new ItemEffectSpec(ItemEffectType.REDUCE_PILL_TOXIN, positive(ruleItem.getValueAmount(), ruleItem.getPercentValue()));
            case "CLEAR_PILL_TOXIN" -> new ItemEffectSpec(ItemEffectType.CLEAR_PILL_TOXIN, 0);
            case "UNLOCK_SKILL" -> new ItemEffectSpec(ItemEffectType.UNLOCK_SKILL, 0);
            default -> null;
        };
    }

    private int positive(Integer first, Integer second) {
        if (first != null && first > 0) {
            return first;
        }
        return second == null || second < 0 ? 0 : second;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}
