package com.xiuxian.game.inventory.source;

import com.xiuxian.game.inventory.dto.ItemUsageVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.effect.service.ItemEffectRuleProvider;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ItemUsageAggregationService {

    private final RecipeRelationProvider recipeRelationProvider;
    private final ItemEffectRuleProvider effectRuleProvider;

    public ItemUsageAggregationService(
            RecipeRelationProvider recipeRelationProvider,
            ItemEffectRuleProvider effectRuleProvider
    ) {
        this.recipeRelationProvider = recipeRelationProvider;
        this.effectRuleProvider = effectRuleProvider;
    }

    public List<ItemUsageVO> usagesFor(ItemTemplate item) {
        Map<String, ItemUsageVO> result = new LinkedHashMap<>();
        addAll(result, recipeRelationProvider.inputUsagesFor(item));
        List<ItemUsageVO> effectRuleUsages = effectRuleProvider.usagesFor(item);
        addAll(result, effectRuleUsages);
        return result.values().stream()
                .sorted(Comparator.comparing(ItemUsageVO::priority, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(ItemUsageVO::label, Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    private void addAll(Map<String, ItemUsageVO> result, List<ItemUsageVO> usages) {
        if (usages == null) {
            return;
        }
        for (ItemUsageVO usage : usages) {
            if (usage == null) {
                continue;
            }
            result.putIfAbsent(usage.usageType() + "|" + usage.targetId() + "|" + usage.targetCode() + "|" + usage.label() + "|" + usage.detail(), usage);
        }
    }
}
