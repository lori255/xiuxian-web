package com.xiuxian.game.longtask.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import java.util.Iterator;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class LongTaskCostParser {

    private final ObjectMapper objectMapper;

    public LongTaskCostParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public LongTaskCost parse(String costJson) {
        try {
            JsonNode cost = costJson == null || costJson.isBlank()
                    ? objectMapper.createObjectNode()
                    : objectMapper.readTree(costJson);
            if (!cost.isObject()) {
                throw new BusinessException("长期任务消耗配置必须是对象");
            }
            validateFields(cost);
            return new LongTaskCost(readNonNegativeLong(cost, "spiritStone"));
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("长期任务消耗配置格式错误");
        }
    }

    private void validateFields(JsonNode cost) {
        Set<String> allowedFields = Set.of("spiritStone");
        Iterator<String> fields = cost.fieldNames();
        while (fields.hasNext()) {
            String field = fields.next();
            if (!allowedFields.contains(field)) {
                throw new BusinessException("未知长期任务消耗字段：" + field);
            }
        }
    }

    private long readNonNegativeLong(JsonNode cost, String field) {
        JsonNode value = cost.path(field);
        if (value.isMissingNode()) {
            return 0L;
        }
        if (!value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new BusinessException("长期任务消耗 " + field + " 必须是整数");
        }
        long number = value.longValue();
        if (number < 0) {
            throw new BusinessException("长期任务消耗 " + field + " 不能为负数");
        }
        return number;
    }
}

record LongTaskCost(long spiritStone) {
}
