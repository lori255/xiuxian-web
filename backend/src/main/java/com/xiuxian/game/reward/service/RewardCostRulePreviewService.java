package com.xiuxian.game.reward.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.cost.entity.CostRule;
import com.xiuxian.game.cost.entity.CostRuleItem;
import com.xiuxian.game.cost.mapper.CostRuleItemMapper;
import com.xiuxian.game.cost.mapper.CostRuleMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.RewardRecordTarget;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordTargetMapper;
import com.xiuxian.game.reward.entity.RewardRule;
import com.xiuxian.game.reward.entity.RewardRuleItem;
import com.xiuxian.game.reward.mapper.RewardRuleItemMapper;
import com.xiuxian.game.reward.mapper.RewardRuleMapper;
import com.xiuxian.game.reward.model.RulePreviewItem;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * 规则预览：把 reward_rule_item / cost_rule_item 渲染成展示项，
 * 替代旧模板 JSON（reward_json / cost_json）透传给前端的展示方式。
 * 预览数量与发放口径一致：取 quantity_max（与 provider 的发放数量一致），
 * 长期任务按 durationTier 分子/分母缩放。
 */
@Service
public class RewardCostRulePreviewService {

    private static final String TARGET_TYPE_ITEM = "ITEM";
    private static final String TARGET_TYPE_CURRENCY = "CURRENCY";
    private static final String TARGET_TYPE_STAT = "STAT";
    private static final String CURRENCY_SPIRIT_STONE = "SPIRIT_STONE";
    private static final String STAT_EXP = "EXP";

    private final RewardRuleMapper rewardRuleMapper;
    private final RewardRuleItemMapper rewardRuleItemMapper;
    private final CostRuleMapper costRuleMapper;
    private final CostRuleItemMapper costRuleItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final RewardRecordTargetMapper rewardRecordTargetMapper;

    public RewardCostRulePreviewService(
            RewardRuleMapper rewardRuleMapper,
            RewardRuleItemMapper rewardRuleItemMapper,
            CostRuleMapper costRuleMapper,
            CostRuleItemMapper costRuleItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            RewardRecordTargetMapper rewardRecordTargetMapper
    ) {
        this.rewardRuleMapper = rewardRuleMapper;
        this.rewardRuleItemMapper = rewardRuleItemMapper;
        this.costRuleMapper = costRuleMapper;
        this.costRuleItemMapper = costRuleItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.rewardRecordTargetMapper = rewardRecordTargetMapper;
    }

    public List<RulePreviewItem> rewardPreview(String ownerType, String ownerCode) {
        return rewardPreview(ownerType, ownerCode, 1, 1);
    }

    public List<RulePreviewItem> rewardPreview(String ownerType, String ownerCode, int numerator, int denominator) {
        if (ownerCode == null || ownerCode.isBlank()) {
            return List.of();
        }
        return rewardPreviewByOwnerCodes(ownerType, List.of(ownerCode), numerator, denominator)
                .getOrDefault(ownerCode, List.of());
    }

    public Map<String, List<RulePreviewItem>> rewardPreviewByOwnerCodes(String ownerType, Collection<String> ownerCodes) {
        return rewardPreviewByOwnerCodes(ownerType, ownerCodes, 1, 1);
    }

    public Map<String, List<RulePreviewItem>> rewardPreviewByOwnerCodes(
            String ownerType,
            Collection<String> ownerCodes,
            int numerator,
            int denominator
    ) {
        if (ownerType == null || ownerType.isBlank() || ownerCodes == null || ownerCodes.isEmpty()) {
            return Map.of();
        }
        List<RewardRule> rules = rewardRuleMapper.selectList(new LambdaQueryWrapper<RewardRule>()
                .eq(RewardRule::getOwnerType, ownerType)
                .in(RewardRule::getOwnerCode, ownerCodes)
                .eq(RewardRule::getEnabled, 1)
                .orderByAsc(RewardRule::getPriority)
                .orderByAsc(RewardRule::getId));
        if (rules.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> ownerCodeByRuleId = new LinkedHashMap<>();
        for (RewardRule rule : rules) {
            // 与 provider 一致：每个 owner 只取 priority/id 最靠前的一条规则。
            if (!ownerCodeByRuleId.containsValue(rule.getOwnerCode())) {
                ownerCodeByRuleId.put(rule.getId(), rule.getOwnerCode());
            }
        }
        List<RewardRuleItem> items = rewardRuleItemMapper.selectList(new LambdaQueryWrapper<RewardRuleItem>()
                .in(RewardRuleItem::getRewardRuleId, ownerCodeByRuleId.keySet())
                .eq(RewardRuleItem::getEnabled, 1)
                .orderByAsc(RewardRuleItem::getPriority)
                .orderByAsc(RewardRuleItem::getId));
        Map<String, String> itemNames = itemNamesFor(items.stream()
                .filter(item -> TARGET_TYPE_ITEM.equals(normalize(item.getTargetType())))
                .map(RewardRuleItem::getTargetCode)
                .toList());
        Map<String, List<RulePreviewItem>> previews = new HashMap<>();
        for (RewardRuleItem item : items) {
            String ownerCode = ownerCodeByRuleId.get(item.getRewardRuleId());
            if (ownerCode == null) {
                continue;
            }
            int quantity = scaledQuantity(grantQuantity(item.getQuantityMin(), item.getQuantityMax()),
                    normalize(item.getTargetType()), numerator, denominator);
            RulePreviewItem preview = toPreview(item.getTargetType(), item.getTargetCode(), quantity, itemNames, false);
            if (preview != null) {
                previews.computeIfAbsent(ownerCode, key -> new ArrayList<>()).add(preview);
            }
        }
        return previews;
    }

    public List<RulePreviewItem> rewardPreviewByRuleId(Long ruleId) {
        if (ruleId == null) {
            return List.of();
        }
        List<RewardRuleItem> items = rewardRuleItemMapper.selectList(new LambdaQueryWrapper<RewardRuleItem>()
                .eq(RewardRuleItem::getRewardRuleId, ruleId)
                .eq(RewardRuleItem::getEnabled, 1)
                .orderByAsc(RewardRuleItem::getPriority)
                .orderByAsc(RewardRuleItem::getId));
        Map<String, String> itemNames = itemNamesFor(items.stream()
                .filter(item -> TARGET_TYPE_ITEM.equals(normalize(item.getTargetType())))
                .map(RewardRuleItem::getTargetCode)
                .toList());
        List<RulePreviewItem> previews = new ArrayList<>();
        for (RewardRuleItem item : items) {
            RulePreviewItem preview = toPreview(item.getTargetType(), item.getTargetCode(),
                    grantQuantity(item.getQuantityMin(), item.getQuantityMax()), itemNames, false);
            if (preview != null) {
                previews.add(preview);
            }
        }
        return previews;
    }

    public List<RulePreviewItem> costPreview(String ownerType, String ownerCode) {
        return costPreview(ownerType, ownerCode, 1, 1);
    }

    public List<RulePreviewItem> costPreview(String ownerType, String ownerCode, int numerator, int denominator) {
        if (ownerCode == null || ownerCode.isBlank()) {
            return List.of();
        }
        return costPreviewByOwnerCodes(ownerType, List.of(ownerCode), numerator, denominator)
                .getOrDefault(ownerCode, List.of());
    }

    public Map<String, List<RulePreviewItem>> costPreviewByOwnerCodes(String ownerType, Collection<String> ownerCodes) {
        return costPreviewByOwnerCodes(ownerType, ownerCodes, 1, 1);
    }

    public Map<String, List<RulePreviewItem>> costPreviewByOwnerCodes(
            String ownerType,
            Collection<String> ownerCodes,
            int numerator,
            int denominator
    ) {
        if (ownerType == null || ownerType.isBlank() || ownerCodes == null || ownerCodes.isEmpty()) {
            return Map.of();
        }
        List<CostRule> rules = costRuleMapper.selectList(new LambdaQueryWrapper<CostRule>()
                .eq(CostRule::getOwnerType, ownerType)
                .in(CostRule::getOwnerCode, ownerCodes)
                .eq(CostRule::getEnabled, 1)
                .orderByAsc(CostRule::getPriority)
                .orderByAsc(CostRule::getId));
        if (rules.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> ownerCodeByRuleId = new LinkedHashMap<>();
        for (CostRule rule : rules) {
            if (!ownerCodeByRuleId.containsValue(rule.getOwnerCode())) {
                ownerCodeByRuleId.put(rule.getId(), rule.getOwnerCode());
            }
        }
        List<CostRuleItem> items = costRuleItemMapper.selectList(new LambdaQueryWrapper<CostRuleItem>()
                .in(CostRuleItem::getCostRuleId, ownerCodeByRuleId.keySet())
                .eq(CostRuleItem::getEnabled, 1)
                .orderByAsc(CostRuleItem::getPriority)
                .orderByAsc(CostRuleItem::getId));
        Map<String, String> itemNames = itemNamesFor(items.stream()
                .filter(item -> TARGET_TYPE_ITEM.equals(normalize(item.getTargetType())))
                .map(CostRuleItem::getTargetCode)
                .toList());
        Map<String, List<RulePreviewItem>> previews = new HashMap<>();
        for (CostRuleItem item : items) {
            String ownerCode = ownerCodeByRuleId.get(item.getCostRuleId());
            if (ownerCode == null) {
                continue;
            }
            int quantity = scaledQuantity(item.getQuantity() == null ? 0 : item.getQuantity(),
                    normalize(item.getTargetType()), numerator, denominator);
            RulePreviewItem preview = toPreview(item.getTargetType(), item.getTargetCode(), quantity, itemNames, true);
            if (preview != null) {
                previews.computeIfAbsent(ownerCode, key -> new ArrayList<>()).add(preview);
            }
        }
        return previews;
    }

    /** reward_record_target 的展示形态：按记录 id 分组渲染（记录页/奖励历史用）。 */
    public Map<Long, List<RulePreviewItem>> rewardRecordTargetPreviews(Collection<Long> recordIds) {
        if (recordIds == null || recordIds.isEmpty()) {
            return Map.of();
        }
        List<RewardRecordTarget> targets = rewardRecordTargetMapper.selectList(new LambdaQueryWrapper<RewardRecordTarget>()
                .in(RewardRecordTarget::getRewardRecordId, recordIds)
                .orderByAsc(RewardRecordTarget::getId));
        Map<String, String> itemNames = itemNamesFor(targets.stream()
                .filter(target -> TARGET_TYPE_ITEM.equals(normalize(target.getTargetType())))
                .map(RewardRecordTarget::getTargetCode)
                .toList());
        Map<Long, List<RulePreviewItem>> previews = new LinkedHashMap<>();
        for (RewardRecordTarget target : targets) {
            int quantity = target.getQuantity() == null ? 0 : target.getQuantity();
            RulePreviewItem preview = toPreview(target.getTargetType(), target.getTargetCode(), quantity, itemNames, false);
            if (preview != null) {
                previews.computeIfAbsent(target.getRewardRecordId(), ignored -> new ArrayList<>()).add(preview);
            }
        }
        return previews;
    }

    /** 在已查出的基础预览上做档位缩放（避免列表场景按档位重复查库），重建数量与 label。 */
    public List<RulePreviewItem> scaled(List<RulePreviewItem> base, int numerator, int denominator, boolean isCost) {
        if (base == null || base.isEmpty() || (numerator == denominator)) {
            return base == null ? List.of() : base;
        }
        List<RulePreviewItem> result = new ArrayList<>();
        for (RulePreviewItem item : base) {
            int quantity = scaledQuantity(item.quantity(), item.targetType(), numerator, denominator);
            if (quantity <= 0) {
                continue;
            }
            result.add(rebuild(item, quantity, isCost));
        }
        return List.copyOf(result);
    }

    private RulePreviewItem rebuild(RulePreviewItem item, int quantity, boolean isCost) {
        String sign = isCost ? "-" : "+";
        String label;
        if (TARGET_TYPE_ITEM.equals(item.targetType())) {
            label = item.name() + " x" + quantity;
        } else if (TARGET_TYPE_STAT.equals(item.targetType()) || TARGET_TYPE_CURRENCY.equals(item.targetType())) {
            label = item.name() + " " + sign + quantity;
        } else {
            label = item.name() + " x" + quantity;
        }
        return new RulePreviewItem(item.targetType(), item.targetCode(), item.name(), quantity, label);
    }

    private RulePreviewItem toPreview(String targetType, String targetCode, int quantity, Map<String, String> itemNames, boolean isCost) {
        String type = normalize(targetType);
        String code = normalize(targetCode);
        if (type.isBlank() || code.isBlank() || quantity <= 0) {
            return null;
        }
        String sign = isCost ? "-" : "+";
        if (TARGET_TYPE_STAT.equals(type) && STAT_EXP.equals(code)) {
            return new RulePreviewItem(type, code, "修为", quantity, "修为 " + sign + quantity);
        }
        if (TARGET_TYPE_CURRENCY.equals(type) && CURRENCY_SPIRIT_STONE.equals(code)) {
            return new RulePreviewItem(type, code, "灵石", quantity, "灵石 " + sign + quantity);
        }
        if (TARGET_TYPE_ITEM.equals(type)) {
            String name = itemNames.getOrDefault(code, code);
            return new RulePreviewItem(type, code, name, quantity, name + " x" + quantity);
        }
        return new RulePreviewItem(type, code, code, quantity, code + " x" + quantity);
    }

    private Map<String, String> itemNamesFor(Collection<String> itemCodes) {
        Set<String> codes = new HashSet<>();
        for (String code : itemCodes) {
            if (code != null && !code.isBlank()) {
                codes.add(code);
            }
        }
        if (codes.isEmpty()) {
            return Map.of();
        }
        Map<String, String> names = new HashMap<>();
        // 与 RewardGrantExecutor.grantItem 一致：只查询 enabled=1 的物品，避免预览显示已禁用物品
        for (ItemTemplate template : itemTemplateMapper.selectList(new LambdaQueryWrapper<ItemTemplate>()
                .in(ItemTemplate::getCode, codes)
                .eq(ItemTemplate::getEnabled, 1))) {
            if (template.getCode() != null && template.getName() != null) {
                names.put(template.getCode(), template.getName());
            }
        }
        return names;
    }

    /** 与发放口径一致：取 quantity_max（max < min 时取 min）。 */
    private int grantQuantity(Integer quantityMin, Integer quantityMax) {
        int min = quantityMin == null ? 1 : quantityMin;
        int max = quantityMax == null ? min : quantityMax;
        return Math.max(min, max);
    }

    /** 与 LongTask provider 一致的档位缩放：ITEM 至少 1。 */
    private int scaledQuantity(int quantity, String targetType, int numerator, int denominator) {
        if (numerator == denominator || quantity == 0) {
            return quantity;
        }
        int safeDenominator = denominator <= 0 ? 1 : denominator;
        int scaled = (int) Math.round(quantity * (double) numerator / safeDenominator);
        if (TARGET_TYPE_ITEM.equals(targetType) && quantity > 0) {
            return Math.max(1, scaled);
        }
        return scaled;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}
