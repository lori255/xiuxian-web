package com.xiuxian.game.facility.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import java.util.Iterator;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class FacilityConfigParser {

    private final ObjectMapper objectMapper;

    public FacilityConfigParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public FacilityCost costForLevel(String upgradeCostJson, int targetLevel) {
        JsonNode root = readObject(upgradeCostJson, "设施升级消耗配置格式错误");
        if (root.isEmpty()) {
            return new FacilityCost(0L);
        }
        JsonNode levelNode = root.path(String.valueOf(targetLevel));
        if (levelNode.isMissingNode()) {
            throw new BusinessException("设施升级消耗缺少等级 " + targetLevel + " 配置");
        }
        if (!levelNode.isObject()) {
            throw new BusinessException("设施升级消耗等级配置必须是对象");
        }
        validateFields(levelNode, Set.of("spiritStone"), "未知设施升级消耗字段：");
        return new FacilityCost(readNonNegativeLong(levelNode, "spiritStone", "设施升级消耗"));
    }

    public int cultivationBonusPercent(String effectJson, int level) {
        JsonNode root = readObject(effectJson, "设施效果配置格式错误");
        if (root.isEmpty()) {
            return 0;
        }
        validateFields(root, Set.of("cultivationBonusPercent", "taskRewardBonusPercent", "repairDiscountPercent"), "未知设施效果字段：");
        JsonNode values = root.path("cultivationBonusPercent");
        if (values.isMissingNode()) {
            return 0;
        }
        return readLevelValue(values, level, "cultivationBonusPercent");
    }

    private JsonNode readObject(String json, String errorMessage) {
        try {
            if (json == null || json.isBlank()) {
                return objectMapper.createObjectNode();
            }
            JsonNode root = objectMapper.readTree(json);
            if (!root.isObject()) {
                throw new BusinessException(errorMessage.replace("格式错误", "必须是对象"));
            }
            return root;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(errorMessage);
        }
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

    private int readLevelValue(JsonNode values, int level, String field) {
        if (values.isIntegralNumber() && values.canConvertToInt()) {
            int value = values.intValue();
            if (value < 0) {
                throw new BusinessException("设施效果 " + field + " 不能为负数");
            }
            return value;
        }
        if (!values.isObject()) {
            throw new BusinessException("设施效果 " + field + " 必须是整数或等级对象");
        }
        int result = 0;
        for (int current = 1; current <= level; current++) {
            JsonNode node = values.path(String.valueOf(current));
            if (!node.isMissingNode()) {
                if (!node.isIntegralNumber() || !node.canConvertToInt()) {
                    throw new BusinessException("设施效果 " + field + " 等级值必须是整数");
                }
                result = node.intValue();
            }
        }
        if (result < 0) {
            throw new BusinessException("设施效果 " + field + " 不能为负数");
        }
        return result;
    }

    private long readNonNegativeLong(JsonNode node, String field, String label) {
        JsonNode value = node.path(field);
        if (value.isMissingNode()) {
            return 0L;
        }
        if (!value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new BusinessException(label + " " + field + " 必须是整数");
        }
        long number = value.longValue();
        if (number < 0) {
            throw new BusinessException(label + " " + field + " 不能为负数");
        }
        return number;
    }
}

record FacilityCost(long spiritStone) {
}
