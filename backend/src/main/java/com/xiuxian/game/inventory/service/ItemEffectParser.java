package com.xiuxian.game.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class ItemEffectParser {

    private final ObjectMapper objectMapper;

    public ItemEffectParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<ItemEffectSpec> parse(String effectJson) {
        JsonNode root = readRoot(effectJson);
        if (!root.isObject()) {
            throw new BusinessException("物品效果配置必须是对象");
        }
        validateFields(root, Set.of("effects"), "未知物品效果字段：");
        JsonNode effects = root.path("effects");
        if (!effects.isArray()) {
            throw new BusinessException("物品效果 effects 必须是数组");
        }

        List<ItemEffectSpec> specs = new ArrayList<>();
        for (JsonNode effect : effects) {
            if (!effect.isObject()) {
                throw new BusinessException("物品效果项必须是对象");
            }
            JsonNode typeNode = effect.path("type");
            if (!typeNode.isTextual()) {
                throw new BusinessException("物品效果 type 必须是文本");
            }
            ItemEffectType type = parseType(typeNode.asText());
            if (type == ItemEffectType.UNLOCK_SKILL) {
                validateFields(effect, Set.of("type"), "未知物品效果项字段：");
                specs.add(new ItemEffectSpec(type, 0));
            } else {
                validateFields(effect, Set.of("type", "value"), "未知物品效果项字段：");
                specs.add(new ItemEffectSpec(type, readPositiveInt(effect.path("value"))));
            }
        }
        return specs;
    }

    private JsonNode readRoot(String effectJson) {
        try {
            if (effectJson == null || effectJson.isBlank()) {
                throw new BusinessException("物品效果配置不能为空");
            }
            return objectMapper.readTree(effectJson);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("物品效果配置格式错误");
        }
    }

    private ItemEffectType parseType(String type) {
        try {
            return ItemEffectType.valueOf(type);
        } catch (Exception exception) {
            throw new BusinessException("未知物品效果类型：" + type);
        }
    }

    private int readPositiveInt(JsonNode value) {
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new BusinessException("物品效果 value 必须是整数");
        }
        int number = value.intValue();
        if (number <= 0) {
            throw new BusinessException("物品效果 value 必须大于 0");
        }
        return number;
    }

    private void validateFields(JsonNode node, Set<String> allowedFields, String messagePrefix) {
        Iterator<String> fields = node.fieldNames();
        while (fields.hasNext()) {
            String field = fields.next();
            if (!allowedFields.contains(field)) {
                throw new BusinessException(messagePrefix + field);
            }
        }
    }
}

record ItemEffectSpec(ItemEffectType type, int value) {
}

enum ItemEffectType {
    HEAL_HP,
    RESTORE_MP,
    ADD_EXP,
    CLEAR_PILL_TOXIN,
    REDUCE_PILL_TOXIN,
    UNLOCK_SKILL
}
