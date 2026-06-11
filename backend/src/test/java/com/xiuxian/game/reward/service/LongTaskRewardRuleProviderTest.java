package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.reward.entity.RewardRule;
import com.xiuxian.game.reward.entity.RewardRuleItem;
import com.xiuxian.game.reward.mapper.RewardRuleItemMapper;
import com.xiuxian.game.reward.mapper.RewardRuleMapper;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.List;
import org.junit.jupiter.api.Test;

class LongTaskRewardRuleProviderTest {

    @Test
    void convertsEnabledLongTaskRewardRuleItemsToScaledGrantTargets() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        LongTaskRewardRuleProvider provider = new LongTaskRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(rewardRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(801000000000000101L, "STAT", null, "EXP", 225, 225, null, 10),
                item(801000000000000102L, "CURRENCY", null, "SPIRIT_STONE", 24, 24, null, 20),
                item(801000000000000103L, "ITEM", 6101L, "RUIN_SWORD_FRAGMENT", 1, 1, "BOUND", 30)
        ));

        List<RewardGrantTargetCommand> targets = provider.targetsForLongTask(template(), 460, 100);

        assertThat(targets).hasSize(3);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::targetType)
                .containsExactly("STAT", "CURRENCY", "ITEM");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::targetCode)
                .containsExactly("EXP", "SPIRIT_STONE", "RUIN_SWORD_FRAGMENT");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::quantity)
                .containsExactly(1035, 110, 5);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerType)
                .containsOnly("LONG_TASK");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerId)
                .containsOnly(10022L);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerCode)
                .containsOnly("MINE_SWORD_BLANK_TEMPERING_150M");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::sourceRuleId)
                .containsOnly(800000000000000001L);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::sourceDropMode)
                .containsOnly("GRANT_ALL");
    }

    @Test
    void returnsEmptyWhenNoEnabledRuleExists() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        LongTaskRewardRuleProvider provider = new LongTaskRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThat(provider.targetsForLongTask(template(), 1, 1)).isEmpty();
    }

    @Test
    void skipsInvalidRuleItemsAndKeepsItemQuantityAtLeastOne() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        LongTaskRewardRuleProvider provider = new LongTaskRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(rewardRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(801000000000000101L, "ITEM", 6101L, "RUIN_SWORD_FRAGMENT", 1, 1, "BOUND", 10),
                item(801000000000000102L, "ITEM", 6101L, "", 1, 1, null, 20),
                item(801000000000000103L, "CURRENCY", null, "SPIRIT_STONE", 0, 0, null, 30),
                item(801000000000000104L, "", null, "EXP", 10, 10, null, 40)
        ));

        List<RewardGrantTargetCommand> targets = provider.targetsForLongTask(template(), 1, 100);

        assertThat(targets).hasSize(1);
        assertThat(targets.get(0).targetType()).isEqualTo("ITEM");
        assertThat(targets.get(0).targetCode()).isEqualTo("RUIN_SWORD_FRAGMENT");
        assertThat(targets.get(0).quantity()).isEqualTo(1);
    }

    private LongTaskTemplate template() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10022L);
        template.setCode("MINE_SWORD_BLANK_TEMPERING_150M");
        template.setName("剑坯温养");
        return template;
    }

    private RewardRule rule() {
        RewardRule rule = new RewardRule();
        rule.setId(800000000000000001L);
        rule.setOwnerType("LONG_TASK");
        rule.setOwnerId(10022L);
        rule.setOwnerCode("MINE_SWORD_BLANK_TEMPERING_150M");
        rule.setName("剑坯温养长期任务奖励");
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
        item.setRewardRuleId(800000000000000001L);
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
