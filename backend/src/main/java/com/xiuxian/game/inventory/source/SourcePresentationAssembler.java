package com.xiuxian.game.inventory.source;

import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.dto.ItemUsageVO;
import com.xiuxian.game.meta.service.MetaCodeRegistryService;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SourcePresentationAssembler {

    private final MetaCodeRegistryService metaCodeRegistryService;

    public SourcePresentationAssembler(MetaCodeRegistryService metaCodeRegistryService) {
        this.metaCodeRegistryService = metaCodeRegistryService;
    }

    public ItemSourceVO source(String sourceType, Long sourceId, String sourceCode, String label, String detail, String route, String actionText, List<String> tags, int priority, String derivedFrom) {
        return new ItemSourceVO(
                sourceType,
                sourceTypeName(sourceType),
                sourceId,
                sourceCode,
                label,
                detail,
                route,
                actionText,
                tags == null ? List.of() : List.copyOf(tags),
                priority,
                derivedFrom
        );
    }

    public ItemUsageVO usage(String usageType, Long targetId, String targetCode, String label, String detail, String route, String actionText, String quantityText, List<String> tags, int priority, String derivedFrom) {
        return new ItemUsageVO(
                usageType,
                usageTypeName(usageType),
                targetId,
                targetCode,
                label,
                detail,
                route,
                actionText,
                quantityText,
                tags == null ? List.of() : List.copyOf(tags),
                priority,
                derivedFrom
        );
    }

    public String itemTypeName(String itemType) {
        String fallback = switch (itemType == null ? "" : itemType) {
            case "PILL" -> "丹药";
            case "MATERIAL" -> "材料";
            case "SKILL_MANUAL" -> "功法书";
            case "EQUIPMENT" -> "装备";
            case "TALISMAN" -> "符箓";
            default -> itemType == null || itemType.isBlank() ? "未知" : itemType;
        };
        return metaName(MetaCodeRegistryService.CATEGORY_ITEM_TYPE, itemType, fallback);
    }

    private String sourceTypeName(String sourceType) {
        String fallback = switch (sourceType == null ? "" : sourceType) {
            case "NPC_DROP" -> "怪物掉落";
            case "MAP_NODE_DROP" -> "地图产出";
            case "RECIPE_OUTPUT" -> "合成产出";
            case "MERCHANT_OFFER" -> "商人商品";
            case "SECT_SHOP" -> "宗门商店";
            default -> sourceType == null || sourceType.isBlank() ? "来源" : sourceType;
        };
        return metaName(MetaCodeRegistryService.CATEGORY_SOURCE_TYPE, sourceType, fallback);
    }

    private String usageTypeName(String usageType) {
        String fallback = switch (usageType == null ? "" : usageType) {
            case "RECIPE_INPUT" -> "合成材料";
            case "ITEM_EFFECT" -> "使用效果";
            default -> usageType == null || usageType.isBlank() ? "用途" : usageType;
        };
        return metaName(MetaCodeRegistryService.CATEGORY_USAGE_TYPE, usageType, fallback);
    }

    private String metaName(String category, String code, String fallback) {
        String name = metaCodeRegistryService.name(category, code);
        if (name == null || name.isBlank() || name.equals(code)) {
            return fallback;
        }
        return name;
    }
}
