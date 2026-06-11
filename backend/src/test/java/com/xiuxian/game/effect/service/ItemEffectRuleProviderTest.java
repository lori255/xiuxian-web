package com.xiuxian.game.effect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.effect.entity.EffectRule;
import com.xiuxian.game.effect.entity.EffectRuleItem;
import com.xiuxian.game.effect.mapper.EffectRuleItemMapper;
import com.xiuxian.game.effect.mapper.EffectRuleMapper;
import com.xiuxian.game.inventory.dto.ItemUsageVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.source.SourcePresentationAssembler;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemEffectRuleProviderTest {

    @Test
    void effectTextUsesEnabledEffectRuleItemsInPriorityOrder() {
        EffectRuleMapper ruleMapper = mock(EffectRuleMapper.class);
        EffectRuleItemMapper itemMapper = mock(EffectRuleItemMapper.class);
        ItemEffectRuleProvider provider = new ItemEffectRuleProvider(
                ruleMapper,
                itemMapper,
                new ItemEffectTextAssembler(),
                mock(SourcePresentationAssembler.class)
        );
        when(ruleMapper.selectList(any(Wrapper.class))).thenReturn(List.of(rule(7201L, "USABLE_ITEM")));
        when(itemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                effectItem(7302L, "ADD_EXP", null, "FLAT", 80, null, null, null, 20),
                effectItem(7301L, "HEAL_HP", null, "PERCENT", null, 30, null, null, 10),
                effectItem(7303L, "REDUCE_PILL_TOXIN", null, "FLAT", 3, null, null, null, 30)
        ));

        String text = provider.effectText(item("LOW_HEAL_PILL", "PILL"));

        assertThat(text).isEqualTo("恢复气血 30%，修为 +80，化解丹毒 3 层");
    }

    @Test
    void effectTextReturnsBlankWhenNoEnabledRuleExists() {
        EffectRuleMapper ruleMapper = mock(EffectRuleMapper.class);
        ItemEffectRuleProvider provider = new ItemEffectRuleProvider(
                ruleMapper,
                mock(EffectRuleItemMapper.class),
                new ItemEffectTextAssembler(),
                mock(SourcePresentationAssembler.class)
        );
        when(ruleMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        assertThat(provider.effectText(item("LOW_HEAL_PILL", "PILL"))).isBlank();
    }

    @Test
    void usagesForReturnsEffectRuleUsageWithPresentationContract() {
        EffectRuleMapper ruleMapper = mock(EffectRuleMapper.class);
        EffectRuleItemMapper itemMapper = mock(EffectRuleItemMapper.class);
        SourcePresentationAssembler assembler = mock(SourcePresentationAssembler.class);
        ItemEffectRuleProvider provider = new ItemEffectRuleProvider(
                ruleMapper,
                itemMapper,
                new ItemEffectTextAssembler(),
                assembler
        );
        ItemTemplate item = item("IRONWOOD_SWORD", "EQUIPMENT");
        when(ruleMapper.selectList(any(Wrapper.class))).thenReturn(List.of(rule(7202L, "EQUIPMENT")));
        when(itemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                effectItem(7310L, "EQUIPMENT_SLOT", null, "CODE", null, null, null, "WEAPON", 10),
                effectItem(7311L, "STAT_BONUS", "ATTACK", "FLAT", 8, null, null, null, 20)
        ));
        when(assembler.usage(
                "ITEM_EFFECT",
                item.getId(),
                item.getCode(),
                item.getName(),
                "槽位：武器，攻击 +8",
                "/inventory",
                "前往背包",
                "",
                List.of("EQUIPMENT"),
                10,
                "EFFECT_RULE"
        )).thenReturn(new ItemUsageVO(
                "ITEM_EFFECT",
                "使用效果",
                item.getId(),
                item.getCode(),
                item.getName(),
                "槽位：武器，攻击 +8",
                "/inventory",
                "前往背包",
                "",
                List.of("EQUIPMENT"),
                10,
                "EFFECT_RULE"
        ));

        List<ItemUsageVO> usages = provider.usagesFor(item);

        assertThat(usages).hasSize(1);
        assertThat(usages.get(0).detail()).isEqualTo("槽位：武器，攻击 +8");
        assertThat(usages.get(0).derivedFrom()).isEqualTo("EFFECT_RULE");
    }

    private EffectRule rule(Long id, String scope) {
        EffectRule rule = new EffectRule();
        rule.setId(id);
        rule.setOwnerType("ITEM");
        rule.setOwnerId(6001L);
        rule.setOwnerCode("LOW_HEAL_PILL");
        rule.setName("小还丹效果");
        rule.setEffectScope(scope);
        rule.setEffectMode("APPLY_ALL");
        rule.setPriority(10);
        rule.setEnabled(1);
        return rule;
    }

    private EffectRuleItem effectItem(
            Long id,
            String effectType,
            String statKey,
            String valueType,
            Integer valueAmount,
            Integer percentValue,
            Integer durationRounds,
            String targetCode,
            Integer priority
    ) {
        EffectRuleItem item = new EffectRuleItem();
        item.setId(id);
        item.setEffectRuleId(7201L);
        item.setEffectType(effectType);
        item.setStatKey(statKey);
        item.setValueType(valueType);
        item.setValueAmount(valueAmount);
        item.setPercentValue(percentValue);
        item.setDurationRounds(durationRounds);
        item.setTargetCode(targetCode);
        item.setPriority(priority);
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate item(String code, String itemType) {
        ItemTemplate item = new ItemTemplate();
        item.setId(6001L);
        item.setCode(code);
        item.setName("小还丹");
        item.setItemType(itemType);
        item.setEnabled(1);
        return item;
    }
}
