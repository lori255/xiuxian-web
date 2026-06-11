package com.xiuxian.game.reward.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.reward.entity.RewardRule;
import com.xiuxian.game.reward.entity.RewardRuleItem;
import com.xiuxian.game.reward.mapper.RewardRuleItemMapper;
import com.xiuxian.game.reward.mapper.RewardRuleMapper;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LongTaskRewardRuleProvider {

    private static final Logger log = LoggerFactory.getLogger(LongTaskRewardRuleProvider.class);
    private static final String OWNER_TYPE_LONG_TASK = "LONG_TASK";
    private static final String TARGET_TYPE_ITEM = "ITEM";
    private static final String DEFAULT_REWARD_MODE = "GRANT_ALL";

    private final RewardRuleMapper rewardRuleMapper;
    private final RewardRuleItemMapper rewardRuleItemMapper;

    public LongTaskRewardRuleProvider(RewardRuleMapper rewardRuleMapper, RewardRuleItemMapper rewardRuleItemMapper) {
        this.rewardRuleMapper = rewardRuleMapper;
        this.rewardRuleItemMapper = rewardRuleItemMapper;
    }

    public List<RewardGrantTargetCommand> targetsForLongTask(LongTaskTemplate template, int rewardNumerator, int rewardDenominator) {
        if (template == null || template.getCode() == null || template.getCode().isBlank()) {
            return List.of();
        }
        RewardRule rule = rewardRuleMapper.selectOne(new LambdaQueryWrapper<RewardRule>()
                .eq(RewardRule::getOwnerType, OWNER_TYPE_LONG_TASK)
                .eq(RewardRule::getOwnerCode, template.getCode())
                .eq(RewardRule::getEnabled, 1)
                .orderByAsc(RewardRule::getPriority)
                .orderByAsc(RewardRule::getId)
                .last("LIMIT 1"));
        if (rule == null || rule.getId() == null) {
            return List.of();
        }
        List<RewardRuleItem> items = rewardRuleItemMapper.selectList(new LambdaQueryWrapper<RewardRuleItem>()
                .eq(RewardRuleItem::getRewardRuleId, rule.getId())
                .eq(RewardRuleItem::getEnabled, 1)
                .orderByAsc(RewardRuleItem::getPriority)
                .orderByAsc(RewardRuleItem::getId));
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<RewardGrantTargetCommand> targets = new ArrayList<>();
        for (RewardRuleItem item : items) {
            RewardGrantTargetCommand target = toTarget(template, rule, item, rewardNumerator, rewardDenominator);
            if (target != null) {
                targets.add(target);
            }
        }
        return List.copyOf(targets);
    }

    private RewardGrantTargetCommand toTarget(LongTaskTemplate template, RewardRule rule, RewardRuleItem item, int rewardNumerator, int rewardDenominator) {
        if (item == null || item.getId() == null) {
            return null;
        }
        String targetType = normalize(item.getTargetType());
        String targetCode = normalize(item.getTargetCode());
        if (targetType.isBlank() || targetCode.isBlank()) {
            log.warn("Skipping long task reward rule item with blank target: ruleId={}, itemId={}", rule.getId(), item.getId());
            return null;
        }
        Integer quantity = scaledQuantity(item, targetType, rewardNumerator, rewardDenominator);
        if (quantity == null || quantity <= 0) {
            log.warn("Skipping long task reward rule item with invalid quantity: ruleId={}, itemId={}, targetCode={}, quantity={}",
                    rule.getId(), item.getId(), targetCode, quantity);
            return null;
        }
        return new RewardGrantTargetCommand(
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
                normalizeMode(rule.getRewardMode())
        );
    }

    private Integer scaledQuantity(RewardRuleItem item, String targetType, int rewardNumerator, int rewardDenominator) {
        Integer quantity = quantity(item);
        if (quantity == null) {
            return null;
        }
        int denominator = rewardDenominator <= 0 ? 1 : rewardDenominator;
        int scaled = quantity == 0 ? 0 : (int) Math.round(quantity * (double) rewardNumerator / denominator);
        if (TARGET_TYPE_ITEM.equals(targetType) && quantity > 0) {
            return Math.max(1, scaled);
        }
        return scaled;
    }

    private Integer quantity(RewardRuleItem item) {
        Integer min = item.getQuantityMin() == null ? 1 : item.getQuantityMin();
        Integer max = item.getQuantityMax() == null ? min : item.getQuantityMax();
        return max < min ? min : max;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String normalizeMode(String value) {
        String normalized = normalize(value);
        return normalized.isBlank() ? DEFAULT_REWARD_MODE : normalized;
    }
}
