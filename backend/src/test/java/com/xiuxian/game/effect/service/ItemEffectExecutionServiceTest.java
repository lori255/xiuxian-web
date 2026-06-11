package com.xiuxian.game.effect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.effect.entity.EffectRuleItem;
import com.xiuxian.game.effect.mapper.EffectRuleItemMapper;
import com.xiuxian.game.effect.mapper.EffectRuleMapper;
import com.xiuxian.game.effect.model.EffectPreviewItem;
import com.xiuxian.game.effect.model.ItemEffectSpec;
import com.xiuxian.game.effect.model.ItemEffectType;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.player.service.EquipmentEffect;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ItemEffectExecutionServiceTest {

    private ItemEffectExecutionService service;
    private ItemEffectRuleProvider provider;
    private ItemEffectTextAssembler textAssembler;

    @BeforeEach
    void setUp() {
        provider = mock(ItemEffectRuleProvider.class);
        textAssembler = mock(ItemEffectTextAssembler.class);
        service = new ItemEffectExecutionService(
                provider,
                textAssembler,
                mock(EffectRuleMapper.class),
                mock(EffectRuleItemMapper.class)
        );
    }

    @Test
    void usableEffects_sixTypes() {
        ItemTemplate item = new ItemTemplate();
        when(provider.ruleItemsFor(item)).thenReturn(List.of(
                rule("HEAL_HP", 50, null),
                rule("RESTORE_MP", null, 35),
                rule("ADD_EXP", 100, null),
                rule("REDUCE_PILL_TOXIN", 10, null),
                rule("CLEAR_PILL_TOXIN", null, null),
                rule("UNLOCK_SKILL", null, null)
        ));
        assertThat(service.usableEffects(item)).containsExactly(
                new ItemEffectSpec(ItemEffectType.HEAL_HP, 50),
                new ItemEffectSpec(ItemEffectType.RESTORE_MP, 35),
                new ItemEffectSpec(ItemEffectType.ADD_EXP, 100),
                new ItemEffectSpec(ItemEffectType.REDUCE_PILL_TOXIN, 10),
                new ItemEffectSpec(ItemEffectType.CLEAR_PILL_TOXIN, 0),
                new ItemEffectSpec(ItemEffectType.UNLOCK_SKILL, 0)
        );
    }

    @Test
    void usableEffects_ignoresEquipmentRules() {
        ItemTemplate item = new ItemTemplate();
        when(provider.ruleItemsFor(item)).thenReturn(List.of(
                rule("EQUIPMENT_SLOT", null, null),
                rule("STAT_BONUS", 10, null)
        ));
        assertThat(service.usableEffects(item)).isEmpty();
    }

    @Test
    void equipmentEffect_fourStats() {
        ItemTemplate item = new ItemTemplate();
        when(provider.ruleItemsFor(item)).thenReturn(List.of(
                slot("WEAPON"),
                stat("HP", 100),
                stat("MP", 50),
                stat("ATTACK", 30),
                stat("DEFENSE", 20)
        ));
        EquipmentEffect effect = service.equipmentEffect(item);
        assertThat(effect.slot()).isEqualTo("WEAPON");
        assertThat(effect.hpBonus()).isEqualTo(100);
        assertThat(effect.mpBonus()).isEqualTo(50);
        assertThat(effect.attackBonus()).isEqualTo(30);
        assertThat(effect.defenseBonus()).isEqualTo(20);
    }

    @Test
    void equipmentEffect_rejectsNoSlot() {
        ItemTemplate item = new ItemTemplate();
        when(provider.ruleItemsFor(item)).thenReturn(List.of(stat("HP", 10)));
        assertThatThrownBy(() -> service.equipmentEffect(item))
                .isInstanceOf(BusinessException.class)
                .hasMessage("装备槽位未配置");
    }

    @Test
    void equipmentEffect_rejectsInvalidSlot() {
        ItemTemplate item = new ItemTemplate();
        when(provider.ruleItemsFor(item)).thenReturn(List.of(
                slot("RING"),
                stat("HP", 10)
        ));
        assertThatThrownBy(() -> service.equipmentEffect(item))
                .isInstanceOf(BusinessException.class)
                .hasMessage("未知装备槽位：RING");
    }

    @Test
    void equipmentEffect_rejectsNoStats() {
        ItemTemplate item = new ItemTemplate();
        when(provider.ruleItemsFor(item)).thenReturn(List.of(slot("ARMOR")));
        assertThatThrownBy(() -> service.equipmentEffect(item))
                .isInstanceOf(BusinessException.class)
                .hasMessage("装备至少需要提供一项属性加成");
    }

    @Test
    void previewFor_assemblesLabels() {
        ItemTemplate item = new ItemTemplate();
        EffectRuleItem r1 = rule("HEAL_HP", 50, null);
        EffectRuleItem r2 = stat("ATTACK", 20);
        when(provider.ruleItemsFor(item)).thenReturn(List.of(r1, r2));
        when(textAssembler.text((EffectRuleItem) any())).thenReturn("恢复50%生命").thenReturn("攻击+20");
        List<EffectPreviewItem> preview = service.previewFor(item);
        assertThat(preview).hasSize(2);
        assertThat(preview.get(0).label()).isEqualTo("恢复50%生命");
        assertThat(preview.get(1).label()).isEqualTo("攻击+20");
    }

    @Test
    void previewFor_skipsBlankLabels() {
        ItemTemplate item = new ItemTemplate();
        EffectRuleItem r = rule("HEAL_HP", 50, null);
        when(provider.ruleItemsFor(item)).thenReturn(List.of(r));
        when(textAssembler.text((EffectRuleItem) any())).thenReturn("");
        assertThat(service.previewFor(item)).isEmpty();
    }

    private EffectRuleItem rule(String type, Integer percentValue, Integer valueAmount) {
        EffectRuleItem r = new EffectRuleItem();
        r.setEffectType(type);
        r.setPercentValue(percentValue);
        r.setValueAmount(valueAmount);
        return r;
    }

    private EffectRuleItem slot(String slotCode) {
        EffectRuleItem r = new EffectRuleItem();
        r.setEffectType("EQUIPMENT_SLOT");
        r.setTargetCode(slotCode);
        return r;
    }

    private EffectRuleItem stat(String statKey, int value) {
        EffectRuleItem r = new EffectRuleItem();
        r.setEffectType("STAT_BONUS");
        r.setStatKey(statKey);
        r.setValueAmount(value);
        return r;
    }
}
