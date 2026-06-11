package com.xiuxian.game.effect.service;

import com.xiuxian.game.effect.entity.EffectRuleItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ItemEffectTextAssembler {

    public String text(List<EffectRuleItem> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        items.stream()
                .filter(item -> item != null && Integer.valueOf(1).equals(item.getEnabled()))
                .sorted(Comparator.comparing(EffectRuleItem::getPriority, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(EffectRuleItem::getId, Comparator.nullsLast(Long::compareTo)))
                .forEach(item -> {
                    String part = text(item);
                    if (!part.isBlank()) {
                        parts.add(part);
                    }
                });
        return String.join("，", parts);
    }

    public String text(EffectRuleItem item) {
        String type = normalize(item.getEffectType());
        return switch (type) {
            case "HEAL_HP" -> "恢复气血 " + positive(item.getPercentValue(), item.getValueAmount()) + "%";
            case "RESTORE_MP" -> "恢复灵力 " + positive(item.getPercentValue(), item.getValueAmount()) + "%";
            case "ADD_EXP" -> "修为 +" + positive(item.getValueAmount(), item.getPercentValue());
            case "CLEAR_PILL_TOXIN" -> "清除丹毒";
            case "REDUCE_PILL_TOXIN" -> "化解丹毒 " + positive(item.getValueAmount(), item.getPercentValue()) + " 层";
            case "UNLOCK_SKILL" -> "领悟功法";
            case "BATTLE_SUPPLY" -> "战斗补给";
            case "EQUIPMENT_SLOT" -> "槽位：" + slotName(item.getTargetCode());
            case "STAT_BONUS" -> statName(item.getStatKey()) + " +" + positive(item.getValueAmount(), item.getPercentValue());
            default -> type;
        };
    }

    private int positive(Integer first, Integer second) {
        int value = first == null ? 0 : first;
        if (value <= 0 && second != null) {
            value = second;
        }
        return Math.max(0, value);
    }

    private String slotName(String code) {
        return switch (normalize(code)) {
            case "WEAPON" -> "武器";
            case "ARMOR" -> "防具";
            case "TALISMAN" -> "法器";
            case "BOOTS" -> "靴履";
            default -> normalize(code);
        };
    }

    private String statName(String code) {
        return switch (normalize(code)) {
            case "HP" -> "气血";
            case "MP" -> "灵力";
            case "ATTACK" -> "攻击";
            case "DEFENSE" -> "防御";
            default -> normalize(code);
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }
}
