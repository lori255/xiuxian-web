package com.xiuxian.game.inventory.service;

import com.xiuxian.game.effect.model.ItemEffectSpec;
import com.xiuxian.game.effect.model.ItemEffectType;
import com.xiuxian.game.effect.service.ItemEffectExecutionService;

import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.meta.service.GameConfigService;
import org.springframework.stereotype.Service;

@Service
public class ItemPresentationService {

    private final ItemEffectExecutionService itemEffectExecutionService;
    private final GameConfigService gameConfigService;

    public ItemPresentationService(ItemEffectExecutionService itemEffectExecutionService, GameConfigService gameConfigService) {
        this.itemEffectExecutionService = itemEffectExecutionService;
        this.gameConfigService = gameConfigService;
    }

    public int pillToxinPerUse(ItemTemplate template) {
        if (template == null || !"PILL".equals(template.getItemType())) {
            return 0;
        }
        try {
            if (!shouldAddPillToxin(itemEffectExecutionService.usableEffects(template))) {
                return 0;
            }
        } catch (Exception ignored) {
            return 0;
        }
        return pillToxinPerPill(template.getRarity());
    }

    private boolean shouldAddPillToxin(java.util.List<ItemEffectSpec> effects) {
        for (ItemEffectSpec effect : effects) {
            if (effect.type() == ItemEffectType.CLEAR_PILL_TOXIN || effect.type() == ItemEffectType.REDUCE_PILL_TOXIN) {
                return false;
            }
        }
        return true;
    }

    private int pillToxinPerPill(String rarity) {
        String normalized = rarity == null ? "COMMON" : rarity;
        int fallback = switch (normalized) {
            case "UNCOMMON" -> 3;
            case "RARE" -> 2;
            case "EPIC" -> 1;
            case "LEGENDARY" -> 0;
            default -> 5;
        };
        return gameConfigService.intValue("pill.toxin.per_pill." + normalized.toLowerCase(), fallback);
    }
}
