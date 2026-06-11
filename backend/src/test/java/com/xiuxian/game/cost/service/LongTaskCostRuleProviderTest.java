package com.xiuxian.game.cost.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.cost.entity.CostRule;
import com.xiuxian.game.cost.entity.CostRuleItem;
import com.xiuxian.game.cost.mapper.CostRuleItemMapper;
import com.xiuxian.game.cost.mapper.CostRuleMapper;
import com.xiuxian.game.cost.model.CostConsumeTargetCommand;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import java.util.List;
import org.junit.jupiter.api.Test;

class LongTaskCostRuleProviderTest {

    @Test
    void convertsEnabledLongTaskCostRuleItemsToConsumeTargets() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        LongTaskCostRuleProvider provider = new LongTaskCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(costRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(791000000000000101L, "CURRENCY", null, "SPIRIT_STONE", 20, null, 10)
        ));

        List<CostConsumeTargetCommand> targets = provider.targetsForLongTask(template(), 1, 1);

        assertThat(targets).hasSize(1);
        CostConsumeTargetCommand target = targets.get(0);
        assertThat(target.costOwnerType()).isEqualTo("LONG_TASK");
        assertThat(target.costOwnerId()).isEqualTo(10001L);
        assertThat(target.costOwnerCode()).isEqualTo("DEEP_CULTIVATION_2H");
        assertThat(target.targetType()).isEqualTo("CURRENCY");
        assertThat(target.targetCode()).isEqualTo("SPIRIT_STONE");
        assertThat(target.quantity()).isEqualTo(20);
        assertThat(target.sourceRuleId()).isEqualTo(790000000000000001L);
        assertThat(target.sourceRuleItemId()).isEqualTo(791000000000000101L);
        assertThat(target.sourceCostMode()).isEqualTo("CONSUME_ALL");
    }

    @Test
    void scalesQuantityUsingDurationTierCostRatio() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        LongTaskCostRuleProvider provider = new LongTaskCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(costRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(791000000000000101L, "CURRENCY", null, "SPIRIT_STONE", 48, null, 10)
        ));

        List<CostConsumeTargetCommand> targets = provider.targetsForLongTask(template(), 4, 1);

        assertThat(targets).hasSize(1);
        assertThat(targets.get(0).quantity()).isEqualTo(192);
    }

    @Test
    void returnsEmptyWhenNoEnabledRuleExists() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        LongTaskCostRuleProvider provider = new LongTaskCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThat(provider.targetsForLongTask(template(), 1, 1)).isEmpty();
    }

    @Test
    void skipsInvalidRuleItems() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        LongTaskCostRuleProvider provider = new LongTaskCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(costRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(791000000000000101L, "CURRENCY", null, "", 20, null, 10),
                item(791000000000000102L, "CURRENCY", null, "SPIRIT_STONE", 0, null, 20),
                item(791000000000000103L, "CURRENCY", null, "SPIRIT_STONE", -1, null, 30)
        ));

        assertThat(provider.targetsForLongTask(template(), 1, 1)).isEmpty();
    }

    private LongTaskTemplate template() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10001L);
        template.setCode("DEEP_CULTIVATION_2H");
        template.setName("深度闭关");
        return template;
    }

    private CostRule rule() {
        CostRule rule = new CostRule();
        rule.setId(790000000000000001L);
        rule.setOwnerType("LONG_TASK");
        rule.setOwnerId(10001L);
        rule.setOwnerCode("DEEP_CULTIVATION_2H");
        rule.setName("深度闭关长期任务成本");
        rule.setCostMode("CONSUME_ALL");
        rule.setEnabled(1);
        return rule;
    }

    private CostRuleItem item(Long id, String targetType, Long targetId, String targetCode, Integer quantity, String bindType, Integer priority) {
        CostRuleItem item = new CostRuleItem();
        item.setId(id);
        item.setCostRuleId(790000000000000001L);
        item.setTargetType(targetType);
        item.setTargetId(targetId);
        item.setTargetCode(targetCode);
        item.setQuantity(quantity);
        item.setBindType(bindType);
        item.setPriority(priority);
        item.setEnabled(1);
        return item;
    }
}
