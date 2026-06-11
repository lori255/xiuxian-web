package com.xiuxian.game.cost.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.cost.entity.CostRule;
import com.xiuxian.game.cost.entity.CostRuleItem;
import com.xiuxian.game.cost.mapper.CostRuleItemMapper;
import com.xiuxian.game.cost.mapper.CostRuleMapper;
import com.xiuxian.game.cost.model.CostConsumeTargetCommand;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LongTaskCostRuleProvider {

    private static final Logger log = LoggerFactory.getLogger(LongTaskCostRuleProvider.class);
    private static final String OWNER_TYPE_LONG_TASK = "LONG_TASK";
    private static final String DEFAULT_COST_MODE = "CONSUME_ALL";

    private final CostRuleMapper costRuleMapper;
    private final CostRuleItemMapper costRuleItemMapper;

    public LongTaskCostRuleProvider(CostRuleMapper costRuleMapper, CostRuleItemMapper costRuleItemMapper) {
        this.costRuleMapper = costRuleMapper;
        this.costRuleItemMapper = costRuleItemMapper;
    }

    public List<CostConsumeTargetCommand> targetsForLongTask(LongTaskTemplate template, int costNumerator, int costDenominator) {
        if (template == null || template.getCode() == null || template.getCode().isBlank()) {
            return List.of();
        }
        CostRule rule = costRuleMapper.selectOne(new LambdaQueryWrapper<CostRule>()
                .eq(CostRule::getOwnerType, OWNER_TYPE_LONG_TASK)
                .eq(CostRule::getOwnerCode, template.getCode())
                .eq(CostRule::getEnabled, 1)
                .orderByAsc(CostRule::getPriority)
                .orderByAsc(CostRule::getId)
                .last("LIMIT 1"));
        if (rule == null || rule.getId() == null) {
            return List.of();
        }
        List<CostRuleItem> items = costRuleItemMapper.selectList(new LambdaQueryWrapper<CostRuleItem>()
                .eq(CostRuleItem::getCostRuleId, rule.getId())
                .eq(CostRuleItem::getEnabled, 1)
                .orderByAsc(CostRuleItem::getPriority)
                .orderByAsc(CostRuleItem::getId));
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<CostConsumeTargetCommand> targets = new ArrayList<>();
        for (CostRuleItem item : items) {
            CostConsumeTargetCommand target = toTarget(template, rule, item, costNumerator, costDenominator);
            if (target != null) {
                targets.add(target);
            }
        }
        return List.copyOf(targets);
    }

    private CostConsumeTargetCommand toTarget(LongTaskTemplate template, CostRule rule, CostRuleItem item, int costNumerator, int costDenominator) {
        if (item == null || item.getId() == null) {
            return null;
        }
        String targetType = normalize(item.getTargetType());
        String targetCode = normalize(item.getTargetCode());
        if (targetType.isBlank() || targetCode.isBlank()) {
            log.warn("Skipping long task cost rule item with blank target: ruleId={}, itemId={}", rule.getId(), item.getId());
            return null;
        }
        Integer quantity = scaledQuantity(item.getQuantity(), costNumerator, costDenominator);
        if (quantity == null || quantity <= 0) {
            log.warn("Skipping long task cost rule item with invalid quantity: ruleId={}, itemId={}, targetCode={}, quantity={}",
                    rule.getId(), item.getId(), targetCode, quantity);
            return null;
        }
        return new CostConsumeTargetCommand(
                OWNER_TYPE_LONG_TASK,
                template.getId(),
                template.getCode(),
                targetType,
                item.getTargetId(),
                targetCode,
                quantity,
                item.getBindType(),
                rule.getId(),
                item.getId(),
                normalizeMode(rule.getCostMode())
        );
    }

    private Integer scaledQuantity(Integer quantity, int costNumerator, int costDenominator) {
        if (quantity == null) {
            return null;
        }
        if (quantity == 0) {
            return 0;
        }
        int denominator = costDenominator <= 0 ? 1 : costDenominator;
        return (int) Math.round(quantity * (double) costNumerator / denominator);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String normalizeMode(String value) {
        String normalized = normalize(value);
        return normalized.isBlank() ? DEFAULT_COST_MODE : normalized;
    }
}
