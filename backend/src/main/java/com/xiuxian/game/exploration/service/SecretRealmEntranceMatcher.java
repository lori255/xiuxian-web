package com.xiuxian.game.exploration.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.world.entity.MapNode;
import org.springframework.stereotype.Component;

/**
 * 秘境入口匹配：判断某秘境模板的 entrance_tile_rule_json 是否匹配给定地图节点。
 * 从 SecretRealmService 提取，供秘境开启与掉落分渠道展示共用，保证两处判定一致。
 */
@Component
public class SecretRealmEntranceMatcher {

    private static final int SECRET_CAPABILITY_BIT = 4;

    private final ObjectMapper objectMapper;

    public SecretRealmEntranceMatcher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean matches(SecretRealmTemplate template, MapNode node) {
        if (template == null || node == null || !isSecretNode(node)) {
            return false;
        }
        try {
            JsonNode rule = objectMapper.readTree(template.getEntranceRuleJson());
            String terrain = rule.path("terrain").asText("");
            if (!terrain.isBlank() && !terrainMatches(terrain, node)) {
                return false;
            }
            String specialLocation = rule.path("specialLocation").asText("");
            return specialLocation.isBlank() || specialMatches(specialLocation, node);
        } catch (Exception exception) {
            return false;
        }
    }

    public boolean isSecretNode(MapNode node) {
        return node != null && node.getCapabilities() != null
                && (node.getCapabilities() & SECRET_CAPABILITY_BIT) != 0;
    }

    private boolean terrainMatches(String terrain, MapNode node) {
        String nodeType = node.getNodeType() == null ? "" : node.getNodeType();
        return switch (terrain) {
            case "ruins" -> "RUINS".equals(nodeType);
            case "forest" -> "FOREST".equals(nodeType) || "HERB_FIELD".equals(nodeType);
            case "mountain" -> "MINE".equals(nodeType);
            case "water" -> "FERRY".equals(nodeType) || "PORT".equals(nodeType) || "MARSH".equals(nodeType) || "REEF".equals(nodeType);
            case "wasteland" -> "WASTELAND".equals(nodeType) || "VOLCANO".equals(nodeType);
            case "town" -> "MARKET".equals(nodeType) || "PORT".equals(nodeType);
            case "plain" -> "FIELD".equals(nodeType) || "CAVE".equals(nodeType);
            default -> false;
        };
    }

    private boolean specialMatches(String specialLocation, MapNode node) {
        String nodeType = node.getNodeType() == null ? "" : node.getNodeType();
        return switch (specialLocation) {
            case "HERB_FIELD" -> "HERB_FIELD".equals(nodeType);
            case "RUINS" -> "RUINS".equals(nodeType);
            case "CAVE" -> "CAVE".equals(nodeType);
            case "MINE" -> "MINE".equals(nodeType);
            case "TOWN", "MARKET_TOWN" -> "MARKET".equals(nodeType) || "PORT".equals(nodeType);
            case "SECRET_REALM" -> "RUINS".equals(nodeType) || "CAVE".equals(nodeType) || "VOLCANO".equals(nodeType);
            default -> specialLocation.equals(nodeType);
        };
    }
}
