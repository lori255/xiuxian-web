package com.xiuxian.game.exploration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.entity.PlayerIntel;
import com.xiuxian.game.exploration.mapper.PlayerIntelMapper;
import com.xiuxian.game.meta.service.DisplayNameService;
import com.xiuxian.game.meta.service.GameConfigService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerIntelService {

    private final PlayerIntelMapper playerIntelMapper;
    private final DisplayNameService displayNameService;
    private final ObjectMapper objectMapper;
    private final GameConfigService gameConfigService;

    public PlayerIntelService(PlayerIntelMapper playerIntelMapper, DisplayNameService displayNameService,
            ObjectMapper objectMapper, GameConfigService gameConfigService) {
        this.playerIntelMapper = playerIntelMapper;
        this.displayNameService = displayNameService;
        this.objectMapper = objectMapper;
        this.gameConfigService = gameConfigService;
    }

    public List<PlayerIntelResponse> recent(Long playerId, Integer limit) {
        int count = limit == null || limit <= 0
                ? gameConfigService.requiredPositiveInt("exploration.intel.default_history_limit")
                : Math.min(limit, 20);
        LocalDateTime now = LocalDateTime.now();
        return playerIntelMapper.selectList(new LambdaQueryWrapper<PlayerIntel>()
                        .eq(PlayerIntel::getPlayerId, playerId)
                        .and(wrapper -> wrapper.isNull(PlayerIntel::getExpiresAt).or().gt(PlayerIntel::getExpiresAt, now))
                        .orderByDesc(PlayerIntel::getCreatedAt)
                        .last("LIMIT " + count))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PlayerIntelResponse record(
            Long playerId,
            String intelType,
            String sourceType,
            String sourceId,
            String title,
            String contentJson,
            String routeTarget,
            LocalDateTime expiresAt
    ) {
        if (playerId == null) {
            throw new BusinessException("角色不存在");
        }
        String normalizedType = normalize(intelType, "CLUE");
        String normalizedSourceType = normalize(sourceType, "UNKNOWN");
        String normalizedSourceId = normalize(sourceId, "");
        String normalizedTitle = normalize(title, "发现情报");
        String normalizedContent = normalizeContent(contentJson);
        String normalizedRouteTarget = normalize(routeTarget, "");
        LocalDateTime now = LocalDateTime.now();
        PlayerIntel existing = playerIntelMapper.selectOne(new LambdaQueryWrapper<PlayerIntel>()
                .eq(PlayerIntel::getPlayerId, playerId)
                .eq(PlayerIntel::getIntelType, normalizedType)
                .eq(PlayerIntel::getSourceType, normalizedSourceType)
                .eq(PlayerIntel::getSourceId, normalizedSourceId)
                .last("LIMIT 1"));
        if (existing == null) {
            existing = new PlayerIntel();
            existing.setId(IdWorker.getId());
            existing.setPlayerId(playerId);
            existing.setIntelType(normalizedType);
            existing.setSourceType(normalizedSourceType);
            existing.setSourceId(normalizedSourceId);
            existing.setVisibility("PRIVATE");
            existing.setCreatedAt(now);
            existing.setUpdatedAt(now);
            existing.setExpiresAt(expiresAt);
            playerIntelMapper.insert(fill(existing, normalizedTitle, normalizedContent, normalizedRouteTarget, expiresAt, now));
            return toResponse(existing);
        }
        existing.setTitle(normalizedTitle);
        existing.setContentJson(normalizedContent);
        existing.setRouteTarget(normalizedRouteTarget);
        existing.setExpiresAt(expiresAt);
        existing.setUpdatedAt(now);
        playerIntelMapper.updateById(existing);
        return toResponse(existing);
    }

    public PlayerIntelResponse record(
            Long playerId,
            String intelType,
            String sourceType,
            String sourceId,
            String title,
            Map<String, Object> content,
            String routeTarget,
            LocalDateTime expiresAt
    ) {
        return record(playerId, intelType, sourceType, sourceId, title, toJson(content), routeTarget, expiresAt);
    }

    private PlayerIntel fill(PlayerIntel intel, String title, String contentJson, String routeTarget, LocalDateTime expiresAt, LocalDateTime now) {
        intel.setTitle(title);
        intel.setContentJson(contentJson);
        intel.setRouteTarget(routeTarget);
        intel.setVisibility(intel.getVisibility() == null ? "PRIVATE" : intel.getVisibility());
        intel.setExpiresAt(expiresAt);
        intel.setCreatedAt(now);
        intel.setUpdatedAt(now);
        return intel;
    }

    private PlayerIntelResponse toResponse(PlayerIntel intel) {
        Map<String, Object> content = parseContent(intel.getContentJson());
        String summary = stringValue(content.get("summary"));
        if (summary.isBlank()) {
            summary = stringValue(content.get("message"));
        }
        if (summary.isBlank()) {
            summary = stringValue(content.get("clue"));
        }
        if (summary.isBlank()) {
            summary = stringValue(content.get("description"));
        }
        if (summary.isBlank() && !content.isEmpty()) {
            summary = content.values().iterator().next().toString();
        }
        return new PlayerIntelResponse(
                intel.getId(),
                intel.getIntelType(),
                intelTypeName(intel.getIntelType()),
                intel.getSourceType(),
                displayNameService.sourceTypeLabel(intel.getSourceType()),
                intel.getSourceId(),
                displayNameService.sourceLabel(intel.getSourceType(), intel.getSourceId()),
                intel.getTitle(),
                summary,
                intel.getRouteTarget(),
                intel.getVisibility(),
                intel.getExpiresAt(),
                intel.getCreatedAt()
        );
    }

    private Map<String, Object> parseContent(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            Map<String, Object> result = new LinkedHashMap<>();
            node.fields().forEachRemaining(entry -> result.put(entry.getKey(), entry.getValue().isTextual() ? entry.getValue().asText() : entry.getValue().toString()));
            return result;
        } catch (Exception exception) {
            return Map.of("summary", json);
        }
    }

    private String toJson(Map<String, Object> content) {
        try {
            return objectMapper.writeValueAsString(content == null ? Map.of() : content);
        } catch (Exception exception) {
            throw new BusinessException("情报内容生成失败");
        }
    }

    private String normalize(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String normalizeContent(String value) {
        return value == null || value.isBlank() ? "{}" : value.trim();
    }

    private String stringValue(Object value) {
        return value == null ? "" : value.toString();
    }

    private String intelTypeName(String intelType) {
        return switch (intelType == null ? "" : intelType) {
            case "RESOURCE" -> "资源情报";
            case "ENCOUNTER" -> "敌踪情报";
            case "SECRET_REALM" -> "秘境情报";
            case "MARKET" -> "行情情报";
            case "EVENT_CHAIN" -> "线索情报";
            case "SECT" -> "宗门情报";
            default -> "普通情报";
        };
    }
}
