package com.xiuxian.game.inventory.source;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.effect.service.ItemEffectRuleProvider;
import com.xiuxian.game.inventory.dto.ItemUsageVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemUsageAggregationServiceTest {

    @Test
    void ignoresNullProviderResultsAndNullUsages() {
        StubRecipeRelationProvider recipeRelationProvider = new StubRecipeRelationProvider();
        StubItemEffectRuleProvider effectRuleProvider = new StubItemEffectRuleProvider();
        ItemUsageAggregationService service = new ItemUsageAggregationService(recipeRelationProvider, effectRuleProvider);
        ItemUsageVO effectUsage = new ItemUsageVO("ITEM_EFFECT", "使用效果", 6001L, "LOW_HEAL_PILL", "小还丹", "恢复气血", "/inventory", "前往背包", "", List.of("丹药"), 10, "EFFECT_RULE");
        recipeRelationProvider.usages = null;
        effectRuleProvider.usages = Arrays.asList(null, effectUsage);

        List<ItemUsageVO> usages = service.usagesFor(item());

        assertThat(usages)
                .extracting(ItemUsageVO::usageType)
                .containsExactly("ITEM_EFFECT");
    }

    private ItemTemplate item() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6001L);
        item.setCode("LOW_HEAL_PILL");
        item.setName("小还丹");
        item.setItemType("PILL");
        item.setEnabled(1);
        return item;
    }

    private static class StubRecipeRelationProvider extends RecipeRelationProvider {
        private List<ItemUsageVO> usages = List.of();

        private StubRecipeRelationProvider() {
            super(null, null, null, null, null);
        }

        @Override
        public List<ItemUsageVO> inputUsagesFor(ItemTemplate item) {
            return usages;
        }
    }

    private static class StubItemEffectRuleProvider extends ItemEffectRuleProvider {
        private List<ItemUsageVO> usages = List.of();

        private StubItemEffectRuleProvider() {
            super(null, null, null, null);
        }

        @Override
        public List<ItemUsageVO> usagesFor(ItemTemplate item) {
            return usages;
        }
    }
}
