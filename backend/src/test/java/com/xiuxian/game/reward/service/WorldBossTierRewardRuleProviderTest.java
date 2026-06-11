package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.reward.entity.RewardRule;
import com.xiuxian.game.reward.entity.RewardRuleItem;
import com.xiuxian.game.reward.mapper.RewardRuleItemMapper;
import com.xiuxian.game.reward.mapper.RewardRuleMapper;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.worldboss.entity.WorldBossRewardTier;
import com.xiuxian.game.worldboss.entity.WorldBossTemplate;
import com.xiuxian.game.worldboss.mapper.WorldBossRewardTierMapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class WorldBossTierRewardRuleProviderTest {

    @Test
    void loadsEnabledTiersAndSelectsBestEligibleTierByThreshold() {
        WorldBossRewardTierMapper tierMapper = mock(WorldBossRewardTierMapper.class);
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        WorldBossTierRewardRuleProvider provider = new WorldBossTierRewardRuleProvider(tierMapper, rewardRuleMapper, rewardRuleItemMapper);
        when(tierMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                tier("PARTICIPATE", "参与", 1L, BigDecimal.ZERO, 754000000000000001L, 10),
                tier("ASSIST", "协战", 0L, new BigDecimal("1.00"), 754000000000000002L, 20),
                tier("MAIN_FORCE", "主力", 0L, new BigDecimal("2.00"), 754000000000000003L, 30)
        ));

        List<WorldBossTierRewardRuleProvider.TierRule> tiers = provider.tiersForBoss(template());

        assertThat(tiers).hasSize(3);
        assertThat(tiers)
                .extracting(WorldBossTierRewardRuleProvider.TierRule::code)
                .containsExactly("PARTICIPATE", "ASSIST", "MAIN_FORCE");
        assertThat(provider.bestEligibleTier(template(), 100000L, 2500L))
                .map(WorldBossTierRewardRuleProvider.TierRule::code)
                .contains("MAIN_FORCE");
        assertThat(provider.bestEligibleTier(template(), 100000L, 1200L))
                .map(WorldBossTierRewardRuleProvider.TierRule::code)
                .contains("ASSIST");
    }

    @Test
    void convertsTierRewardRuleItemsToGrantTargets() {
        WorldBossRewardTierMapper tierMapper = mock(WorldBossRewardTierMapper.class);
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        WorldBossTierRewardRuleProvider provider = new WorldBossTierRewardRuleProvider(tierMapper, rewardRuleMapper, rewardRuleItemMapper);
        WorldBossTierRewardRuleProvider.TierRule tier = new WorldBossTierRewardRuleProvider.TierRule(
                "TEST_BOSS",
                "MAIN_FORCE",
                "主力",
                2000L,
                new BigDecimal("2.00"),
                754000000000000003L,
                30
        );
        when(rewardRuleMapper.selectById(754000000000000003L)).thenReturn(rule());
        when(rewardRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(756000000000000101L, "STAT", null, "EXP", 300, 300, null, 10),
                item(756000000000000102L, "CURRENCY", null, "SPIRIT_STONE", 88, 88, null, 20),
                item(756000000000000103L, "ITEM", 6001L, "BLACK_IRON_ORE", 2, 2, "BOUND", 30)
        ));

        List<RewardGrantTargetCommand> targets = provider.targetsForTier(template(), tier);

        assertThat(targets).hasSize(3);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::targetType)
                .containsExactly("STAT", "CURRENCY", "ITEM");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::targetCode)
                .containsExactly("EXP", "SPIRIT_STONE", "BLACK_IRON_ORE");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::quantity)
                .containsExactly(300, 88, 2);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerType)
                .containsOnly("WORLD_BOSS_TIER");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerId)
                .containsOnly(12001L);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerCode)
                .containsOnly("TEST_BOSS:MAIN_FORCE");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::sourceRuleId)
                .containsOnly(754000000000000003L);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::sourceDropMode)
                .containsOnly("GRANT_ALL");
    }

    @Test
    void skipsInvalidRuleItemsAndUsesQuantityMinWhenMaxIsSmaller() {
        WorldBossRewardTierMapper tierMapper = mock(WorldBossRewardTierMapper.class);
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        WorldBossTierRewardRuleProvider provider = new WorldBossTierRewardRuleProvider(tierMapper, rewardRuleMapper, rewardRuleItemMapper);
        WorldBossTierRewardRuleProvider.TierRule tier = new WorldBossTierRewardRuleProvider.TierRule(
                "TEST_BOSS",
                "MAIN_FORCE",
                "主力",
                2000L,
                new BigDecimal("2.00"),
                754000000000000003L,
                30
        );
        when(rewardRuleMapper.selectById(754000000000000003L)).thenReturn(rule());
        when(rewardRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(756000000000000101L, "STAT", null, "EXP", 300, 10, null, 10),
                item(756000000000000102L, "ITEM", 6001L, "", 1, 1, null, 20),
                item(756000000000000103L, "CURRENCY", null, "SPIRIT_STONE", 0, 0, null, 30)
        ));

        List<RewardGrantTargetCommand> targets = provider.targetsForTier(template(), tier);

        assertThat(targets).hasSize(1);
        assertThat(targets.get(0).targetCode()).isEqualTo("EXP");
        assertThat(targets.get(0).quantity()).isEqualTo(300);
    }

    private WorldBossTemplate template() {
        WorldBossTemplate template = new WorldBossTemplate();
        template.setId(12001L);
        template.setCode("TEST_BOSS");
        template.setName("试炼Boss");
        return template;
    }

    private WorldBossRewardTier tier(String code, String label, Long minDamage, BigDecimal minPercent, Long rewardRuleId, Integer priority) {
        WorldBossRewardTier tier = new WorldBossRewardTier();
        tier.setId(7550000000000000000L + priority);
        tier.setBossTemplateId(12001L);
        tier.setBossCode("TEST_BOSS");
        tier.setTierCode(code);
        tier.setLabel(label);
        tier.setMinDamage(minDamage);
        tier.setMinPercent(minPercent);
        tier.setRewardRuleId(rewardRuleId);
        tier.setPriority(priority);
        tier.setEnabled(1);
        return tier;
    }

    private RewardRule rule() {
        RewardRule rule = new RewardRule();
        rule.setId(754000000000000003L);
        rule.setOwnerType("WORLD_BOSS_TIER");
        rule.setOwnerId(12001L);
        rule.setOwnerCode("TEST_BOSS:MAIN_FORCE");
        rule.setName("试炼Boss主力奖励");
        rule.setRewardMode("GRANT_ALL");
        rule.setEnabled(1);
        return rule;
    }

    private RewardRuleItem item(
            Long id,
            String targetType,
            Long targetId,
            String targetCode,
            Integer quantityMin,
            Integer quantityMax,
            String bindType,
            Integer priority
    ) {
        RewardRuleItem item = new RewardRuleItem();
        item.setId(id);
        item.setRewardRuleId(754000000000000003L);
        item.setTargetType(targetType);
        item.setTargetId(targetId);
        item.setTargetCode(targetCode);
        item.setQuantityMin(quantityMin);
        item.setQuantityMax(quantityMax);
        item.setBindType(bindType);
        item.setPriority(priority);
        item.setEnabled(1);
        return item;
    }
}
