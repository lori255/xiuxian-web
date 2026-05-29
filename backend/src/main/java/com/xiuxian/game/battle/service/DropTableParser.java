package com.xiuxian.game.battle.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DropTableParser {

    private final ObjectMapper objectMapper;
    private final ItemTemplateMapper itemTemplateMapper;

    public DropTableParser(ObjectMapper objectMapper, ItemTemplateMapper itemTemplateMapper) {
        this.objectMapper = objectMapper;
        this.itemTemplateMapper = itemTemplateMapper;
    }

    public List<DropSpec> parse(String dropTableJson) {
        JsonNode root = readRoot(dropTableJson);
        if (!root.isArray()) {
            throw new BusinessException("掉落表必须是数组");
        }

        List<DropSpec> drops = new ArrayList<>();
        for (JsonNode drop : root) {
            if (!drop.isObject()) {
                throw new BusinessException("掉落项必须是对象");
            }
            validateFields(drop);
            String item = readItem(drop);
            if ("SPIRIT_STONE".equals(item)) {
                drops.add(new DropSpec(item, 1.0D, readPositiveInt(drop.path("min"), "min"), readPositiveInt(drop.path("max"), "max"), 0));
                DropSpec spec = drops.get(drops.size() - 1);
                if (spec.max() < spec.min()) {
                    throw new BusinessException("掉落灵石 max 不能小于 min");
                }
                continue;
            }
            requireDropItem(item);
            drops.add(new DropSpec(
                    item,
                    readChance(drop.path("chance")),
                    0,
                    0,
                    readOptionalPositiveInt(drop.path("quantity"), 1, "quantity")
            ));
        }
        return drops;
    }

    private JsonNode readRoot(String dropTableJson) {
        try {
            if (dropTableJson == null || dropTableJson.isBlank()) {
                throw new BusinessException("掉落表不能为空");
            }
            return objectMapper.readTree(dropTableJson);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("掉落表格式错误");
        }
    }

    private void validateFields(JsonNode drop) {
        Set<String> allowedFields = Set.of("item", "chance", "min", "max", "quantity");
        Iterator<String> fields = drop.fieldNames();
        while (fields.hasNext()) {
            String field = fields.next();
            if (!allowedFields.contains(field)) {
                throw new BusinessException("未知掉落字段：" + field);
            }
        }
    }

    private void requireDropItem(String code) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .eq(ItemTemplate::getEnabled, 1));
        if (template == null) {
            throw new BusinessException("掉落物品不存在：" + code);
        }
    }

    private String readItem(JsonNode drop) {
        JsonNode item = drop.path("item");
        if (!item.isTextual()) {
            throw new BusinessException("掉落 item 必须是文本");
        }
        String value = normalizeDropItem(item.asText());
        if (value.isBlank()) {
            throw new BusinessException("掉落 item 不能为空");
        }
        return value;
    }

    private double readChance(JsonNode value) {
        if (value.isMissingNode()) {
            return 1.0D;
        }
        if (!value.isNumber()) {
            throw new BusinessException("掉落 chance 必须是数字");
        }
        double chance = value.doubleValue();
        if (chance < 0.0D || chance > 1.0D) {
            throw new BusinessException("掉落 chance 必须在 0 到 1 之间");
        }
        return chance;
    }

    private int readOptionalPositiveInt(JsonNode value, int defaultValue, String field) {
        if (value.isMissingNode()) {
            return defaultValue;
        }
        return readPositiveInt(value, field);
    }

    private int readPositiveInt(JsonNode value, String field) {
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new BusinessException("掉落 " + field + " 必须是整数");
        }
        int number = value.intValue();
        if (number <= 0) {
            throw new BusinessException("掉落 " + field + " 必须大于 0");
        }
        return number;
    }

    private String normalizeDropItem(String item) {
        return switch (item) {
            case "spirit_stone" -> "SPIRIT_STONE";
            case "wolf_fang" -> "WOLF_FANG";
            case "spirit_herb" -> "SPIRIT_HERB";
            case "foundation_manual_page" -> "BREAKTHROUGH_PILL";
            default -> item == null ? "" : item.toUpperCase();
        };
    }
}

record DropSpec(String item, double chance, int min, int max, int quantity) {
}
