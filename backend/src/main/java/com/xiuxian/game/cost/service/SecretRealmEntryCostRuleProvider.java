package com.xiuxian.game.cost.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.cost.entity.CostRule;
import com.xiuxian.game.cost.entity.CostRuleItem;
import com.xiuxian.game.cost.mapper.CostRuleItemMapper;
import com.xiuxian.game.cost.mapper.CostRuleMapper;
import com.xiuxian.game.cost.model.CostConsumeTargetCommand;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SecretRealmEntryCostRuleProvider {

    private static final Logger log = LoggerFactory.getLogger(SecretRealmEntryCostRuleProvider.class);
    private static final String OWNER_TYPE_SECRET_REALM_ENTRY = "SECRET_REALM_ENTRY";
    private static final String DEFAULT_COST_MODE = "CONSUME_ALL";

    private final CostRuleMapper costRuleMapper;
    private final CostRuleItemMapper costRuleItemMapper;

    public SecretRealmEntryCostRuleProvider(CostRuleMapper costRuleMapper, CostRuleItemMapper costRuleItemMapper) {
        this.costRuleMapper = costRuleMapper;
        this.costRuleItemMapper = costRuleItemMapper;
    }

    public List<CostConsumeTargetCommand> targetsForEntry(SecretRealmTemplate template) {
        if (template == null || template.getCode() == null || template.getCode().isBlank()) {
            return List.of();
        }
        CostRule rule = costRuleMapper.selectOne(new LambdaQueryWrapper<CostRule>()
                .eq(CostRule::getOwnerType, OWNER_TYPE_SECRET_REALM_ENTRY)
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
            CostConsumeTargetCommand target = toTarget(template, rule, item);
            if (target != null) {
                targets.add(target);
            }
        }
        return List.copyOf(targets);
    }

    private CostConsumeTargetCommand toTarget(SecretRealmTemplate template, CostRule rule, CostRuleItem item) {
        if (item == null || item.getId() == null) {
            return null;
        }
        String targetType = normalize(item.getTargetType());
        String targetCode = normalize(item.getTargetCode());
        if (targetType.isBlank() || targetCode.isBlank()) {
            log.warn("Skipping secret realm entry cost rule item with blank target: ruleId={}, itemId={}", rule.getId(), item.getId());
            return null;
        }
        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            log.warn("Skipping secret realm entry cost rule item with invalid quantity: ruleId={}, itemId={}, targetCode={}, quantity={}",
                    rule.getId(), item.getId(), targetCode, item.getQuantity());
            return null;
        }
        return new CostConsumeTargetCommand(
                OWNER_TYPE_SECRET_REALM_ENTRY,
                template.getId(),
                template.getCode(),
                targetType,
                item.getTargetId(),
                targetCode,
                item.getQuantity(),
                item.getBindType(),
                rule.getId(),
                item.getId(),
                normalizeMode(rule.getCostMode())
        );
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String normalizeMode(String value) {
        String normalized = normalize(value);
        return normalized.isBlank() ? DEFAULT_COST_MODE : normalized;
    }
}
