package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.progression.entity.DailyTaskTemplate;
import com.xiuxian.game.reward.entity.RewardRule;
import com.xiuxian.game.reward.entity.RewardRuleItem;
import com.xiuxian.game.reward.mapper.RewardRuleItemMapper;
import com.xiuxian.game.reward.mapper.RewardRuleMapper;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.util.List;
import org.junit.jupiter.api.Test;

class DailyTaskRewardRuleProviderTest {

    @Test
    void convertsEnabledDailyTaskRewardRuleItemsToGrantTargets() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        DailyTaskRewardRuleProvider provider = new DailyTaskRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        DailyTaskTemplate template = dailyTask();
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(rewardRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(720000000000000101L, "STAT", null, "EXP", 80, 80, null, 10),
                item(720000000000000102L, "CURRENCY", null, "SPIRIT_STONE", 20, 20, null, 20),
                item(720000000000000103L, "ITEM", 6001L, "LOW_HEAL_PILL", 1, 1, "BOUND", 30)
        ));

        List<RewardGrantTargetCommand> targets = provider.targetsForDailyTask(template);

        assertThat(targets).hasSize(3);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::targetType)
                .containsExactly("STAT", "CURRENCY", "ITEM");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::targetCode)
                .containsExactly("EXP", "SPIRIT_STONE", "LOW_HEAL_PILL");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::quantity)
                .containsExactly(80, 20, 1);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerType)
                .containsOnly("DAILY_TASK");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerId)
                .containsOnly(5001L);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::dropOwnerCode)
                .containsOnly("DAILY_EXPLORE_1");
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::sourceRuleId)
                .containsOnly(720000000000000001L);
        assertThat(targets)
                .extracting(RewardGrantTargetCommand::sourceDropMode)
                .containsOnly("GRANT_ALL");
    }

    @Test
    void returnsEmptyWhenNoEnabledRuleExists() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        DailyTaskRewardRuleProvider provider = new DailyTaskRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThat(provider.targetsForDailyTask(dailyTask())).isEmpty();
    }

    @Test
    void skipsInvalidRuleItemsAndUsesQuantityMinWhenMaxIsSmaller() {
        RewardRuleMapper rewardRuleMapper = mock(RewardRuleMapper.class);
        RewardRuleItemMapper rewardRuleItemMapper = mock(RewardRuleItemMapper.class);
        DailyTaskRewardRuleProvider provider = new DailyTaskRewardRuleProvider(rewardRuleMapper, rewardRuleItemMapper);
        when(rewardRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(rewardRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(720000000000000101L, "STAT", null, "EXP", 80, 10, null, 10),
                item(720000000000000102L, "ITEM", 6001L, "", 1, 1, null, 20),
                item(720000000000000103L, "CURRENCY", null, "SPIRIT_STONE", 0, 0, null, 30)
        ));

        List<RewardGrantTargetCommand> targets = provider.targetsForDailyTask(dailyTask());

        assertThat(targets).hasSize(1);
        assertThat(targets.get(0).targetCode()).isEqualTo("EXP");
        assertThat(targets.get(0).quantity()).isEqualTo(80);
    }

    private DailyTaskTemplate dailyTask() {
        DailyTaskTemplate template = new DailyTaskTemplate();
        template.setId(5001L);
        template.setCode("DAILY_EXPLORE_1");
        template.setName("完成一次区域探索");
        return template;
    }

    private RewardRule rule() {
        RewardRule rule = new RewardRule();
        rule.setId(720000000000000001L);
        rule.setOwnerType("DAILY_TASK");
        rule.setOwnerId(5001L);
        rule.setOwnerCode("DAILY_EXPLORE_1");
        rule.setName("完成一次区域探索奖励");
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
        item.setRewardRuleId(720000000000000001L);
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
