package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.reward.entity.RewardRule;
import com.xiuxian.game.reward.entity.RewardRuleItem;
import com.xiuxian.game.reward.mapper.RewardRuleItemMapper;
import com.xiuxian.game.reward.mapper.RewardRuleMapper;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.List;
import org.junit.jupiter.api.Test;

class SecretRealmStepRewardRuleProviderTest {

    @Test
    void convertsEnabledSecretRealmStepRewardRuleItemsToGrantTargets() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        SecretRealmStepRewardRuleProvider provider = new SecretRealmStepRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        SecretRealmTemplate template = template();
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(rewardRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(732000000000000101L, "STAT", null, "EXP", 80, 80, null, 10),
                item(732000000000000102L, "CURRENCY", null, "SPIRIT_STONE", 12, 12, null, 20),
                item(732000000000000103L, "ITEM", 6001L, "SPIRIT_HERB", 1, 1, "BOUND", 30)
        ));

        List<RewardGrantTargetCommand> targets = provider.targetsForStep(template, 3);

        assertThat(targets).hasSize(3);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::targetType)
                .containsExactly("STAT", "CURRENCY", "ITEM");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::targetCode)
                .containsExactly("EXP", "SPIRIT_STONE", "SPIRIT_HERB");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::quantity)
                .containsExactly(80, 12, 1);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerType)
                .containsOnly("SECRET_REALM_STEP");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerId)
                .containsOnly(9301L);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerCode)
                .containsOnly("HERB_GARDEN_REALM:3");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::sourceRuleId)
                .containsOnly(732000000000000001L);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::sourceDropMode)
                .containsOnly("GRANT_ALL");
    }

    @Test
    void returnsEmptyWhenNoEnabledRuleExists() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        SecretRealmStepRewardRuleProvider provider = new SecretRealmStepRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThat(provider.targetsForStep(template(), 1)).isEmpty();
    }

    @Test
    void skipsInvalidRuleItemsAndUsesQuantityMinWhenMaxIsSmaller() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        SecretRealmStepRewardRuleProvider provider = new SecretRealmStepRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(rewardRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(732000000000000101L, "STAT", null, "EXP", 80, 10, null, 10),
                item(732000000000000102L, "ITEM", 6001L, "", 1, 1, null, 20),
                item(732000000000000103L, "CURRENCY", null, "SPIRIT_STONE", 0, 0, null, 30)
        ));

        List<RewardGrantTargetCommand> targets = provider.targetsForStep(template(), 2);

        assertThat(targets).hasSize(1);
        assertThat(targets.get(0).targetCode()).isEqualTo("EXP");
        assertThat(targets.get(0).quantity()).isEqualTo(80);
    }

    private SecretRealmTemplate template() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9301L);
        template.setCode("HERB_GARDEN_REALM");
        template.setName("灵圃小境");
        return template;
    }

    private RewardRule rule() {
        RewardRule rule = new RewardRule();
        rule.setId(732000000000000001L);
        rule.setOwnerType("SECRET_REALM_STEP");
        rule.setOwnerId(9301L);
        rule.setOwnerCode("HERB_GARDEN_REALM:3");
        rule.setName("灵圃小境第3层奖励");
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
        item.setRewardRuleId(732000000000000001L);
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
