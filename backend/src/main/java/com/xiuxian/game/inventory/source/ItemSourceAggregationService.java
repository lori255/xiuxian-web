package com.xiuxian.game.inventory.source;

import com.xiuxian.game.drop.source.DropRuleSourceProvider;
import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ItemSourceAggregationService {

    private final DropRuleSourceProvider dropRuleSourceProvider;
    private final RecipeRelationProvider recipeRelationProvider;
    private final MerchantOfferRelationProvider merchantOfferRelationProvider;
    private final SectShopRelationProvider sectShopRelationProvider;

    public ItemSourceAggregationService(
            DropRuleSourceProvider dropRuleSourceProvider,
            RecipeRelationProvider recipeRelationProvider,
            MerchantOfferRelationProvider merchantOfferRelationProvider,
            SectShopRelationProvider sectShopRelationProvider
    ) {
        this.dropRuleSourceProvider = dropRuleSourceProvider;
        this.recipeRelationProvider = recipeRelationProvider;
        this.merchantOfferRelationProvider = merchantOfferRelationProvider;
        this.sectShopRelationProvider = sectShopRelationProvider;
    }

    public List<ItemSourceVO> sourcesFor(ItemTemplate item) {
        if (item == null || item.getCode() == null || item.getCode().isBlank()) {
            return List.of();
        }
        Map<String, ItemSourceVO> result = new LinkedHashMap<>();
        addAll(result, dropRuleSourceProvider.npcDropSourcesFor(item));
        addAll(result, dropRuleSourceProvider.mapNodeDropSourcesFor(item));
        addAll(result, recipeRelationProvider.outputSourcesFor(item));
        addAll(result, merchantOfferRelationProvider.sourcesFor(item.getCode()));
        addAll(result, sectShopRelationProvider.sourcesFor(item));
        return result.values().stream()
                .sorted(Comparator.comparing(ItemSourceVO::priority, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(ItemSourceVO::label, Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    public List<ItemSourceVO> sourcesFor(String itemCode) {
        ItemTemplate item = new ItemTemplate();
        item.setCode(itemCode);
        return sourcesFor(item);
    }

    private void addAll(Map<String, ItemSourceVO> result, List<ItemSourceVO> sources) {
        if (sources == null) {
            return;
        }
        for (ItemSourceVO source : sources) {
            if (source == null) {
                continue;
            }
            result.putIfAbsent(source.sourceType() + "|" + source.sourceId() + "|" + source.sourceCode() + "|" + source.label() + "|" + source.detail(), source);
        }
    }
}
