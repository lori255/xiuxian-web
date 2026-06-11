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
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SecretRealmEntryCostRuleProviderTest {

    @Test
    void convertsEnabledEntryCostRuleItemsToConsumeTargets() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        SecretRealmEntryCostRuleProvider provider = new SecretRealmEntryCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(costRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(761000000000000101L, "CURRENCY", null, "SPIRIT_STONE", 12, null, 10)
        ));

        List<CostConsumeTargetCommand> targets = provider.targetsForEntry(template());

        assertThat(targets).hasSize(1);
        CostConsumeTargetCommand target = targets.get(0);
        assertThat(target.costOwnerType()).isEqualTo("SECRET_REALM_ENTRY");
        assertThat(target.costOwnerId()).isEqualTo(9301L);
        assertThat(target.costOwnerCode()).isEqualTo("HERB_GARDEN_REALM");
        assertThat(target.targetType()).isEqualTo("CURRENCY");
        assertThat(target.targetCode()).isEqualTo("SPIRIT_STONE");
        assertThat(target.quantity()).isEqualTo(12);
        assertThat(target.sourceRuleId()).isEqualTo(760000000000000001L);
        assertThat(target.sourceRuleItemId()).isEqualTo(761000000000000101L);
        assertThat(target.sourceCostMode()).isEqualTo("CONSUME_ALL");
    }

    @Test
    void returnsEmptyWhenNoEnabledRuleExists() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        SecretRealmEntryCostRuleProvider provider = new SecretRealmEntryCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThat(provider.targetsForEntry(template())).isEmpty();
    }

    @Test
    void skipsInvalidRuleItems() {
        CostRuleMapper costRuleMapper = mock(CostRuleMapper.class);
        CostRuleItemMapper costRuleItemMapper = mock(CostRuleItemMapper.class);
        SecretRealmEntryCostRuleProvider provider = new SecretRealmEntryCostRuleProvider(costRuleMapper, costRuleItemMapper);
        when(costRuleMapper.selectOne(any(Wrapper.class))).thenReturn(rule());
        when(costRuleItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                item(761000000000000101L, "CURRENCY", null, "", 12, null, 10),
                item(761000000000000102L, "CURRENCY", null, "SPIRIT_STONE", 0, null, 20),
                item(761000000000000103L, "CURRENCY", null, "SPIRIT_STONE", -1, null, 30)
        ));

        assertThat(provider.targetsForEntry(template())).isEmpty();
    }

    private SecretRealmTemplate template() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9301L);
        template.setCode("HERB_GARDEN_REALM");
        template.setName("灵圃小境");
        return template;
    }

    private CostRule rule() {
        CostRule rule = new CostRule();
        rule.setId(760000000000000001L);
        rule.setOwnerType("SECRET_REALM_ENTRY");
        rule.setOwnerId(9301L);
        rule.setOwnerCode("HERB_GARDEN_REALM");
        rule.setName("灵圃小境入场成本");
        rule.setCostMode("CONSUME_ALL");
        rule.setEnabled(1);
        return rule;
    }

    private CostRuleItem item(Long id, String targetType, Long targetId, String targetCode, Integer quantity, String bindType, Integer priority) {
        CostRuleItem item = new CostRuleItem();
        item.setId(id);
        item.setCostRuleId(760000000000000001L);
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
