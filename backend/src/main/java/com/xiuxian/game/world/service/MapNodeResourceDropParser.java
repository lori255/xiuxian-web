package com.xiuxian.game.world.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;

public final class MapNodeResourceDropParser {
    private MapNodeResourceDropParser() {
    }

    public static List<ResourceDrop> parse(ObjectMapper objectMapper, String resourceDropJson) {
        try {
            JsonNode root = objectMapper.readTree(resourceDropJson == null || resourceDropJson.isBlank() ? "[]" : resourceDropJson);
            if (!root.isArray()) {
                return List.of();
            }
            List<ResourceDrop> drops = new ArrayList<>();
            for (JsonNode drop : root) {
                String code = firstText(drop, "code", "itemCode").trim();
                if (code.isBlank()) {
                    continue;
                }
                String name = firstText(drop, "name", "itemName").trim();
                int quantity = Math.max(1, drop.path("quantity").asInt(1));
                drops.add(new ResourceDrop(code, name.isBlank() ? code : name, quantity));
            }
            return drops;
        } catch (Exception exception) {
            return List.of();
        }
    }

    private static String firstText(JsonNode node, String primary, String fallback) {
        String value = node.path(primary).asText("");
        return value.isBlank() ? node.path(fallback).asText("") : value;
    }

    public record ResourceDrop(String itemCode, String itemName, int quantity) {
    }
}
