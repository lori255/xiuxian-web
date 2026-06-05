package com.xiuxian.game.progression.dto;

import java.util.List;
import java.util.Map;

public record GameResultCardResponse(
        String resultType,
        String resultTypeName,
        String title,
        String summary,
        String severity,
        String sourceType,
        String sourceId,
        String sourceName,
        String routeTarget,
        List<String> highlights,
        List<String> linkedSystems,
        List<String> nextRoutes,
        Map<String, Object> effects,
        List<GameResultNextActionResponse> nextActions,
        String idempotencyKey
) {
    public GameResultCardResponse(
            String resultType,
            String resultTypeName,
            String title,
            String summary,
            String sourceType,
            String sourceId,
            String sourceName,
            String routeTarget,
            List<String> highlights,
            List<String> linkedSystems,
            List<String> nextRoutes
    ) {
        this(
                resultType,
                resultTypeName,
                title,
                summary,
                defaultSeverity(resultType),
                sourceType,
                sourceId,
                sourceName,
                routeTarget,
                highlights == null ? List.of() : highlights,
                linkedSystems == null ? List.of() : linkedSystems,
                nextRoutes == null ? List.of() : nextRoutes,
                Map.of(),
                defaultNextActions(nextRoutes),
                defaultIdempotencyKey(sourceType, sourceId, resultType)
        );
    }

    public GameResultCardResponse(
            String resultType,
            String resultTypeName,
            String title,
            String summary,
            String sourceType,
            String sourceId,
            String sourceName,
            String routeTarget,
            List<String> highlights,
            List<String> linkedSystems,
            List<String> nextRoutes,
            Map<String, Object> effects,
            String idempotencyKey
    ) {
        this(
                resultType,
                resultTypeName,
                title,
                summary,
                defaultSeverity(resultType),
                sourceType,
                sourceId,
                sourceName,
                routeTarget,
                highlights == null ? List.of() : highlights,
                linkedSystems == null ? List.of() : linkedSystems,
                nextRoutes == null ? List.of() : nextRoutes,
                effects == null ? Map.of() : effects,
                defaultNextActions(nextRoutes),
                idempotencyKey == null || idempotencyKey.isBlank()
                        ? defaultIdempotencyKey(sourceType, sourceId, resultType)
                        : idempotencyKey
        );
    }

    private static String defaultSeverity(String resultType) {
        return switch (resultType == null ? "" : resultType) {
            case "WOUND", "DEFEAT", "RETREAT" -> "RISK";
            case "SECRET_REALM", "SECT_PROGRESS", "MARKET_SIGNAL", "SOCIAL_SIGNAL" -> "IMPORTANT";
            default -> "INFO";
        };
    }

    private static List<GameResultNextActionResponse> defaultNextActions(List<String> routes) {
        if (routes == null || routes.isEmpty()) {
            return List.of();
        }
        return routes.stream()
                .filter(route -> route != null && !route.isBlank())
                .distinct()
                .map(route -> new GameResultNextActionResponse(routeActionType(route), routeLabel(route), route, false))
                .toList();
    }

    private static String routeActionType(String route) {
        if (route == null || route.isBlank() || "/".equals(route)) {
            return "HOME";
        }
        return route.replace("/", "").replace("-", "_").toUpperCase();
    }

    private static String routeLabel(String route) {
        return switch (route == null ? "" : route) {
            case "/" -> "返回洞府";
            case "/world" -> "返回世界";
            case "/world?intent=CLUE" -> "回世界找线索";
            case "/world?intent=ENCOUNTER" -> "回世界处理敌踪";
            case "/world?intent=SECRET_REALM" -> "回世界入核心";
            case "/world?intent=PREPARE" -> "回世界整备";
            case "/explore" -> "回世界找线索";
            case "/battle" -> "回世界处理敌踪";
            case "/sect" -> "进入宗门";
            case "/market" -> "查看坊市";
            case "/inventory" -> "查看背包";
            case "/records" -> "查看记录";
            case "/secret-realm" -> "回世界入核心";
            default -> "前往";
        };
    }

    private static String defaultIdempotencyKey(String sourceType, String sourceId, String resultType) {
        return String.join(":",
                normalize(sourceType, "UNKNOWN"),
                normalize(sourceId, "0"),
                normalize(resultType, "RESULT"));
    }

    private static String normalize(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
