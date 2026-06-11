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
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SectTaskCostRuleProviderTest {

    @Test
    void convertsEnabledSectTaskCostRuleItemsToConsumeTargets() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        SectTaskCostRuleProvider provider = new SectTaskCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(costRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(771000000000000101L, "CURRENCY", null, "SPIRIT_STONE", 36, null, 10)
        ));

        List<CostConsumeTargetCommand> targets = provider.targetsForTask(template());

        assertThat(targets).hasSize(1);
        CostConsumeTargetCommand target = targets.get(0);
        assertThat(target.costOwnerType()).isEqualTo("SECT_TASK");
        assertThat(target.costOwnerId()).isEqualTo(9001L);
        assertThat(target.costOwnerCode()).isEqualTo("SECT_CORE_LIGHT_NOTES");
        assertThat(target.targetType()).isEqualTo("CURRENCY");
        assertThat(target.targetCode()).isEqualTo("SPIRIT_STONE");
        assertThat(target.quantity()).isEqualTo(36);
        assertThat(target.sourceRuleId()).isEqualTo(770000000000000001L);
        assertThat(target.sourceRuleItemId()).isEqualTo(771000000000000101L);
        assertThat(target.sourceCostMode()).isEqualTo("CONSUME_ALL");
    }

    @Test
    void returnsEmptyWhenNoEnabledRuleExists() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        SectTaskCostRuleProvider provider = new SectTaskCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThat(provider.targetsForTask(template())).isEmpty();
    }

    @Test
    void skipsInvalidRuleItems() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        SectTaskCostRuleProvider provider = new SectTaskCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(costRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(771000000000000101L, "CURRENCY", null, "", 36, null, 10),
                item(771000000000000102L, "CURRENCY", null, "SPIRIT_STONE", 0, null, 20),
                item(771000000000000103L, "CURRENCY", null, "SPIRIT_STONE", -1, null, 30)
        ));

        assertThat(provider.targetsForTask(template())).isEmpty();
    }

    private SectTaskTemplate template() {
        SectTaskTemplate template = new SectTaskTemplate();
        template.setId(9001L);
        template.setCode("SECT_CORE_LIGHT_NOTES");
        template.setName("护送丹光札记");
        return template;
    }

    private CostRule rule() {
        CostRule rule = new CostRule();
        rule.setId(770000000000000001L);
        rule.setOwnerType("SECT_TASK");
        rule.setOwnerId(9001L);
        rule.setOwnerCode("SECT_CORE_LIGHT_NOTES");
        rule.setName("护送丹光札记任务成本");
        rule.setCostMode("CONSUME_ALL");
        rule.setEnabled(1);
        return rule;
    }

    private CostRuleItem item(Long id, String targetType, Long targetId, String targetCode, Integer quantity, String bindType, Integer priority) {
        CostRuleItem item = new CostRuleItem();
        item.setId(id);
        item.setCostRuleId(770000000000000001L);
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
