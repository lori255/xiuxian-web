package com.xiuxian.game.reward.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.reward.entity.RewardRule;
import com.xiuxian.game.reward.entity.RewardRuleItem;
import com.xiuxian.game.reward.mapper.RewardRuleItemMapper;
import com.xiuxian.game.reward.mapper.RewardRuleMapper;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.worldboss.entity.WorldBossRewardTier;
import com.xiuxian.game.worldboss.entity.WorldBossTemplate;
import com.xiuxian.game.worldboss.mapper.WorldBossRewardTierMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class WorldBossTierRewardRuleProvider {

    private static final Logger log = LoggerFactory.getLogger(WorldBossTierRewardRuleProvider.class);
    private static final String OWNER_TYPE_WORLD_BOSS_TIER = "WORLD_BOSS_TIER";
    private static final String DEFAULT_REWARD_MODE = "GRANT_ALL";

    private final WorldBossRewardTierMapper worldBossRewardTierMapper;
    private final RewardRuleMapper rewardRuleMapper;
    private final RewardRuleItemMapper rewardRuleItemMapper;

    public WorldBossTierRewardRuleProvider(
            WorldBossRewardTierMapper worldBossRewardTierMapper,
            RewardRuleMapper rewardRuleMapper,
            RewardRuleItemMapper rewardRuleItemMapper
    ) {
        this.worldBossRewardTierMapper = worldBossRewardTierMapper;
        this.rewardRuleMapper = rewardRuleMapper;
        this.rewardRuleItemMapper = rewardRuleItemMapper;
    }

    public List<TierRule> tiersForBoss(WorldBossTemplate template) {
        if (template == null || template.getCode() == null || template.getCode().isBlank()) {
            return List.of();
        }
        List<WorldBossRewardTier> tiers = worldBossRewardTierMapper.selectList(new LambdaQueryWrapper<WorldBossRewardTier>()
                .eq(WorldBossRewardTier::getBossCode, template.getCode())
                .eq(WorldBossRewardTier::getEnabled, 1)
                .orderByAsc(WorldBossRewardTier::getPriority)
                .orderByAsc(WorldBossRewardTier::getId));
        if (tiers == null || tiers.isEmpty()) {
            return List.of();
        }
        return tiers.stream()
                .filter(tier -> tier.getRewardRuleId() != null)
                .map(tier -> new TierRule(
                        tier.getBossCode(),
                        tier.getTierCode(),
                        tier.getLabel(),
                        safeLong(tier.getMinDamage()),
                        safePercent(tier.getMinPercent()),
                        tier.getRewardRuleId(),
                        safePriority(tier.getPriority())
                ))
                .toList();
    }

    public Optional<TierRule> bestEligibleTier(WorldBossTemplate template, long maxHp, long damage) {
        return tiersForBoss(template).stream()
                .filter(tier -> damage >= threshold(maxHp, tier))
                .max(Comparator.comparingLong((TierRule tier) -> threshold(maxHp, tier))
                        .thenComparingInt(TierRule::priority));
    }

    public List<RewardGrantTargetCommand> targetsForTier(WorldBossTemplate template, TierRule tier) {
        if (template == null || tier == null || tier.rewardRuleId() == null) {
            return List.of();
        }
        RewardRule rule = rewardRuleMapper.selectById(tier.rewardRuleId());
        if (rule == null || rule.getId() == null || safeInt(rule.getEnabled()) != 1) {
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
            RewardGrantTargetCommand target = toTarget(template, tier, rule, item);
            if (target != null) {
                targets.add(target);
            }
        }
        return List.copyOf(targets);
    }

    private RewardGrantTargetCommand toTarget(WorldBossTemplate template, TierRule tier, RewardRule rule, RewardRuleItem item) {
        if (item == null || item.getId() == null) {
            return null;
        }
        String targetType = normalize(item.getTargetType());
        String targetCode = normalize(item.getTargetCode());
        if (targetType.isBlank() || targetCode.isBlank()) {
            log.warn("Skipping world boss tier reward rule item with blank target: ruleId={}, itemId={}", rule.getId(), item.getId());
            return null;
        }
        int quantity = quantity(item);
        if (quantity <= 0) {
            log.warn("Skipping world boss tier reward rule item with invalid quantity: ruleId={}, itemId={}, targetCode={}, quantity={}",
                    rule.getId(), item.getId(), targetCode, quantity);
            return null;
        }
        return new RewardGrantTargetCommand(
                OWNER_TYPE_WORLD_BOSS_TIER,
                template.getId(),
                tier.bossCode() + ":" + tier.code(),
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

    private long threshold(long maxHp, TierRule tier) {
        long minDamage = safeLong(tier.minDamage());
        BigDecimal percent = safePercent(tier.minPercent());
        if (percent.compareTo(BigDecimal.ZERO) <= 0 || maxHp <= 0) {
            return minDamage;
        }
        long percentDamage = BigDecimal.valueOf(maxHp)
                .multiply(percent)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING)
                .longValue();
        return Math.max(minDamage, percentDamage);
    }

    private int quantity(RewardRuleItem item) {
        int min = item.getQuantityMin() == null ? 1 : item.getQuantityMin();
        int max = item.getQuantityMax() == null ? min : item.getQuantityMax();
        return max < min ? min : max;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String normalizeMode(String value) {
        String normalized = normalize(value);
        return normalized.isBlank() ? DEFAULT_REWARD_MODE : normalized;
    }

    private long safeLong(Long value) {
        return value == null ? 0 : value;
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private int safePriority(Integer value) {
        return value == null ? 0 : value;
    }

    private BigDecimal safePercent(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.max(BigDecimal.ZERO);
    }

    public record TierRule(
            String bossCode,
            String code,
            String label,
            Long minDamage,
            BigDecimal minPercent,
            Long rewardRuleId,
            Integer priority
    ) {
    }
}
