package com.xiuxian.game.reward.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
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
public class SecretRealmStepRewardRuleProvider {

    private static final Logger log = LoggerFactory.getLogger(SecretRealmStepRewardRuleProvider.class);
    private static final String OWNER_TYPE_SECRET_REALM_STEP = "SECRET_REALM_STEP";
    private static final String DEFAULT_REWARD_MODE = "GRANT_ALL";

    private final RewardRuleMapper rewardRuleMapper;
    private final RewardRuleItemMapper rewardRuleItemMapper;

    public SecretRealmStepRewardRuleProvider(RewardRuleMapper rewardRuleMapper, RewardRuleItemMapper rewardRuleItemMapper) {
        this.rewardRuleMapper = rewardRuleMapper;
        this.rewardRuleItemMapper = rewardRuleItemMapper;
    }

    public List<RewardGrantTargetCommand> targetsForStep(SecretRealmTemplate template, int step) {
        if (template == null || template.getCode() == null || template.getCode().isBlank() || step <= 0) {
            return List.of();
        }
        String ownerCode = ownerCode(template, step);
        RewardRule rule = rewardRuleMapper.selectOne(new LambdaQueryWrapper<RewardRule>()
                .eq(RewardRule::getOwnerType, OWNER_TYPE_SECRET_REALM_STEP)
                .eq(RewardRule::getOwnerCode, ownerCode)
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
            RewardGrantTargetCommand target = toTarget(template, step, rule, item);
            if (target != null) {
                targets.add(target);
            }
        }
        return List.copyOf(targets);
    }

    private RewardGrantTargetCommand toTarget(SecretRealmTemplate template, int step, RewardRule rule, RewardRuleItem item) {
        if (item == null || item.getId() == null) {
            return null;
        }
        String targetCode = normalize(item.getTargetCode());
        if (targetCode.isBlank()) {
            log.warn("Skipping secret realm step reward rule item with blank targetCode: ruleId={}, itemId={}", rule.getId(), item.getId());
            return null;
        }
        int quantity = quantity(item);
        if (quantity <= 0) {
            log.warn("Skipping secret realm step reward rule item with invalid quantity: ruleId={}, itemId={}, targetCode={}, quantity={}",
                    rule.getId(), item.getId(), targetCode, quantity);
            return null;
        }
        return new RewardGrantTargetCommand(
                OWNER_TYPE_SECRET_REALM_STEP,
                template.getId(),
                ownerCode(template, step),
                normalize(item.getTargetType()),
                item.getTargetId(),
                targetCode,
                quantity,
                item.getBindType(),
                rule.getId(),
                item.getId(),
                normalizeMode(rule.getRewardMode())
        );
    }

    private int quantity(RewardRuleItem item) {
        int min = item.getQuantityMin() == null ? 1 : item.getQuantityMin();
        int max = item.getQuantityMax() == null ? min : item.getQuantityMax();
        return max < min ? min : max;
    }

    private String ownerCode(SecretRealmTemplate template, int step) {
        return template.getCode() + ":" + step;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String normalizeMode(String value) {
        String normalized = normalize(value);
        return normalized.isBlank() ? DEFAULT_REWARD_MODE : normalized;
    }
}
