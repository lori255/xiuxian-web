package com.xiuxian.game.drop.service;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.drop.entity.DropRule;
import com.xiuxian.game.drop.entity.DropRuleItem;
import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.drop.model.DropRollContext;
import com.xiuxian.game.drop.model.DropRollItemResult;
import com.xiuxian.game.drop.model.DropRollResult;
import com.xiuxian.game.drop.model.DropRuleMode;
import com.xiuxian.game.drop.random.DropRandomSource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class DropService {

    private static final Logger log = LoggerFactory.getLogger(DropService.class);

    private final DropRuleMapper dropRuleMapper;
    private final DropRuleItemMapper dropRuleItemMapper;
    private final DropRandomSource defaultRandomSource;

    public DropService(DropRuleMapper dropRuleMapper, DropRuleItemMapper dropRuleItemMapper, DropRandomSource defaultRandomSource) {
        this.dropRuleMapper = dropRuleMapper;
        this.dropRuleItemMapper = dropRuleItemMapper;
        this.defaultRandomSource = defaultRandomSource;
    }

    public DropRollResult roll(String ownerType, Long ownerId, DropRollContext context) {
        if (ownerType == null || ownerType.isBlank() || ownerId == null) {
            return DropRollResult.empty(ownerType, ownerId);
        }
        DropRandomSource random = randomSource(context);
        List<DropRule> rules = enabledRules(ownerType, ownerId, context);
        if (rules == null || rules.isEmpty()) {
            return DropRollResult.empty(ownerType, ownerId);
        }

        String ownerCode = null;
        List<DropRollItemResult> rewards = new ArrayList<>();
        for (DropRule rule : rules) {
            if (!enabled(rule)) {
                continue;
            }
            Optional<DropRuleMode> mode = DropRuleMode.parse(rule.getDropMode());
            if (mode.isEmpty()) {
                log.warn("Skipping drop rule with illegal drop_mode: ruleId={}, ownerType={}, ownerId={}, dropMode={}",
                        rule.getId(), rule.getOwnerType(), rule.getOwnerId(), rule.getDropMode());
                continue;
            }
            if (ownerCode == null && rule.getOwnerCode() != null && !rule.getOwnerCode().isBlank()) {
                ownerCode = rule.getOwnerCode();
            }
            List<DropRuleItem> items = dropRuleItemMapper.selectEnabledItemsByRuleId(rule.getId()).stream()
                    .filter(this::enabled)
                    .toList();
            if (items.isEmpty()) {
                continue;
            }
            if (mode.get() == DropRuleMode.INDEPENDENT) {
                rewards.addAll(rollIndependent(rule, items, random));
            } else if (mode.get() == DropRuleMode.WEIGHTED) {
                rewards.addAll(rollWeighted(rule, items, random));
            }
        }
        return new DropRollResult(ownerType, ownerId, ownerCode, rewards);
    }

    private List<DropRollItemResult> rollIndependent(DropRule rule, List<DropRuleItem> items, DropRandomSource random) {
        List<DropRollItemResult> rewards = new ArrayList<>();
        for (DropRuleItem item : items) {
            BigDecimal probability = item.getProbability() == null ? BigDecimal.ONE : item.getProbability();
            validateProbability(rule, item, probability);
            if (probability.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            if (probability.compareTo(BigDecimal.ONE) < 0 && random.nextDouble() >= probability.doubleValue()) {
                continue;
            }
            rewards.add(toResult(rule, item, DropRuleMode.INDEPENDENT, random));
        }
        return rewards;
    }

    private void validateProbability(DropRule rule, DropRuleItem item, BigDecimal probability) {
        if (probability.compareTo(BigDecimal.ZERO) < 0 || probability.compareTo(BigDecimal.ONE) > 0) {
            log.warn("Illegal drop probability: ruleId={}, itemId={}, ownerType={}, ownerId={}, probability={}",
                    rule.getId(), item.getId(), rule.getOwnerType(), rule.getOwnerId(), probability);
            throw new BusinessException("掉落概率配置非法", "DROP_PROBABILITY_INVALID");
        }
    }

    private List<DropRollItemResult> rollWeighted(DropRule rule, List<DropRuleItem> items, DropRandomSource random) {
        List<DropRuleItem> candidates = items.stream()
                .filter(item -> item.getWeight() != null && item.getWeight() > 0)
                .toList();
        int totalWeight = candidates.stream().mapToInt(DropRuleItem::getWeight).sum();
        if (totalWeight <= 0) {
            return List.of();
        }

        int rollCount = random.nextIntInclusive(safeRollMin(rule), safeRollMax(rule));
        List<DropRollItemResult> rewards = new ArrayList<>();
        for (int i = 0; i < rollCount; i++) {
            DropRuleItem selected = selectWeighted(candidates, totalWeight, random.nextIntInclusive(1, totalWeight));
            if (selected != null) {
                rewards.add(toResult(rule, selected, DropRuleMode.WEIGHTED, random));
            }
        }
        return rewards;
    }

    private DropRuleItem selectWeighted(List<DropRuleItem> candidates, int totalWeight, int ticket) {
        int normalizedTicket = Math.max(1, Math.min(ticket, totalWeight));
        int cursor = 0;
        for (DropRuleItem candidate : candidates) {
            cursor += candidate.getWeight();
            if (cursor >= normalizedTicket) {
                return candidate;
            }
        }
        return null;
    }

    private DropRollItemResult toResult(DropRule rule, DropRuleItem item, DropRuleMode mode, DropRandomSource random) {
        return new DropRollItemResult(
                item.getTargetType(),
                item.getTargetId(),
                item.getTargetCode(),
                quantity(item, random),
                item.getBindType(),
                rule.getId(),
                item.getId(),
                mode.name()
        );
    }

    private Integer quantity(DropRuleItem item, DropRandomSource random) {
        int min = item.getQuantityMin() == null || item.getQuantityMin() < 1 ? 1 : item.getQuantityMin();
        int max = item.getQuantityMax() == null || item.getQuantityMax() < min ? min : item.getQuantityMax();
        return random.nextIntInclusive(min, max);
    }

    private int safeRollMin(DropRule rule) {
        return rule.getRollCountMin() == null || rule.getRollCountMin() < 1 ? 1 : rule.getRollCountMin();
    }

    private int safeRollMax(DropRule rule) {
        int min = safeRollMin(rule);
        return rule.getRollCountMax() == null || rule.getRollCountMax() < min ? min : rule.getRollCountMax();
    }

    private boolean enabled(DropRule rule) {
        return rule != null && Integer.valueOf(1).equals(rule.getEnabled());
    }

    private boolean enabled(DropRuleItem item) {
        return item != null && Integer.valueOf(1).equals(item.getEnabled());
    }

    private DropRandomSource randomSource(DropRollContext context) {
        if (context != null && context.randomSource() != null) {
            return context.randomSource();
        }
        return defaultRandomSource;
    }

    private List<DropRule> enabledRules(String ownerType, Long ownerId, DropRollContext context) {
        String channel = normalizedChannel(context);
        if (channel == null) {
            return dropRuleMapper.selectEnabledRulesByOwner(ownerType, ownerId);
        }
        return dropRuleMapper.selectEnabledRulesByOwnerAndChannel(ownerType, ownerId, channel);
    }

    private String normalizedChannel(DropRollContext context) {
        if (context == null || context.dropChannel() == null || context.dropChannel().isBlank()) {
            return null;
        }
        return context.dropChannel().trim().toUpperCase();
    }
}
