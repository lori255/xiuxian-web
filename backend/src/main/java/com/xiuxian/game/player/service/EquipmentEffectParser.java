package com.xiuxian.game.player.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class EquipmentEffectParser {

    private static final Set<String> ALLOWED_SLOTS = Set.of("WEAPON", "ARMOR", "TALISMAN", "BOOTS");

    private final ObjectMapper objectMapper;

    public EquipmentEffectParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public EquipmentEffect parse(String effectJson) {
        try {
            JsonNode root = objectMapper.readTree(effectJson);
            requireObject(root, "装备效果必须是对象");
            assertAllowedFields(root, "slot", "hp", "mp", "attack", "defense", "effects");
            String slot = requiredText(root, "slot");
            if (!ALLOWED_SLOTS.contains(slot)) {
                throw new BusinessException("未知装备槽位：" + slot);
            }
            int hp = optionalNonNegativeInt(root, "hp");
            int mp = optionalNonNegativeInt(root, "mp");
            int attack = optionalNonNegativeInt(root, "attack");
            int defense = optionalNonNegativeInt(root, "defense");
            if (hp + mp + attack + defense <= 0) {
                throw new BusinessException("装备至少需要提供一项属性加成");
            }
            return new EquipmentEffect(slot, hp, mp, attack, defense);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("装备效果配置错误");
        }
    }

    private void requireObject(JsonNode node, String message) {
        if (node == null || !node.isObject()) {
            throw new BusinessException(message);
        }
    }

    private void assertAllowedFields(JsonNode root, String... allowed) {
        Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
        while (fields.hasNext()) {
            String field = fields.next().getKey();
            boolean known = false;
            for (String name : allowed) {
                if (name.equals(field)) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                throw new BusinessException("未知装备效果字段：" + field);
            }
        }
    }

    private String requiredText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isTextual() || node.asText().isBlank()) {
            throw new BusinessException("装备字段 " + field + " 必须是文本");
        }
        return node.asText();
    }

    private int optionalNonNegativeInt(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null) {
            return 0;
        }
        if (!node.isInt() || node.asInt() < 0) {
            throw new BusinessException("装备字段 " + field + " 必须是非负整数");
        }
        return node.asInt();
    }
}
