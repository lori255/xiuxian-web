package com.xiuxian.game.exploration.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class ExploreChoiceParser {

    private final ObjectMapper objectMapper;

    public ExploreChoiceParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<ExploreChoiceSpec> parse(String choicesJson) {
        JsonNode root = readRoot(choicesJson);
        if (!root.isArray()) {
            throw new BusinessException("探索选项配置必须是数组");
        }
        List<ExploreChoiceSpec> choices = new ArrayList<>();
        for (JsonNode choice : root) {
            choices.add(parseChoice(choice));
        }
        if (choices.isEmpty()) {
            throw new BusinessException("探索选项不能为空");
        }
        return choices;
    }

    public ExploreChoiceSpec find(String choicesJson, String choiceCode) {
        if (choiceCode == null || choiceCode.isBlank()) {
            throw new BusinessException("探索选项不存在");
        }
        return parse(choicesJson).stream()
                .filter(choice -> choice.code().equals(choiceCode))
                .findFirst()
                .orElseThrow(() -> new BusinessException("探索选项不存在"));
    }

    private ExploreChoiceSpec parseChoice(JsonNode choice) {
        if (!choice.isObject()) {
            throw new BusinessException("探索选项必须是对象");
        }
        validateFields(choice);
        String code = readText(choice.path("code"), "code");
        String label = readText(choice.path("label"), "label");
        int risk = readRisk(choice.path("risk"));
        Long costSpiritStone = readOptionalNonNegativeLong(choice.path("costSpiritStone"));
        JsonNode reward = choice.path("reward");
        boolean hasReward = !reward.isMissingNode();
        if (hasReward && !reward.isObject()) {
            throw new BusinessException("探索奖励 reward 必须是对象");
        }
        return new ExploreChoiceSpec(code, label, risk, costSpiritStone, hasReward, hasReward ? reward.toString() : "{}");
    }

    private JsonNode readRoot(String choicesJson) {
        try {
            if (choicesJson == null || choicesJson.isBlank()) {
                throw new BusinessException("探索选项配置不能为空");
            }
            return objectMapper.readTree(choicesJson);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("探索选项配置格式错误");
        }
    }

    private void validateFields(JsonNode choice) {
        Set<String> allowedFields = Set.of("code", "label", "risk", "costSpiritStone", "reward");
        Iterator<String> fields = choice.fieldNames();
        while (fields.hasNext()) {
            String field = fields.next();
            if (!allowedFields.contains(field)) {
                throw new BusinessException("未知探索选项字段：" + field);
            }
        }
    }

    private String readText(JsonNode value, String field) {
        if (!value.isTextual()) {
            throw new BusinessException("探索选项 " + field + " 必须是文本");
        }
        String text = value.asText();
        if (text.isBlank()) {
            throw new BusinessException("探索选项 " + field + " 不能为空");
        }
        return text;
    }

    private int readRisk(JsonNode value) {
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new BusinessException("探索选项 risk 必须是整数");
        }
        int risk = value.intValue();
        if (risk < 0 || risk > 100) {
            throw new BusinessException("探索选项 risk 必须在 0 到 100 之间");
        }
        return risk;
    }

    private Long readOptionalNonNegativeLong(JsonNode value) {
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        if (!value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new BusinessException("探索选项 costSpiritStone 必须是整数");
        }
        long cost = value.longValue();
        if (cost < 0) {
            throw new BusinessException("探索选项 costSpiritStone 不能为负数");
        }
        return cost;
    }
}

record ExploreChoiceSpec(String code, String label, int risk, Long costSpiritStone, boolean hasReward, String rewardJson) {
}
