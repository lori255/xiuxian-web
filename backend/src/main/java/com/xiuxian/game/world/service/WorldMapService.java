package com.xiuxian.game.world.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.dto.CultivationPathResponse;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.CultivationPathService;
import com.xiuxian.game.progression.entity.PlayerActionLog;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.progression.dto.GameResultCardResponse;
import com.xiuxian.game.sect.service.SectResourcePointService;
import com.xiuxian.game.world.dto.MapNodeResponse;
import com.xiuxian.game.world.dto.NodeWorldMapResponse;
import com.xiuxian.game.world.dto.TileActionResponse;
import com.xiuxian.game.world.dto.WorldMapResponse;
import com.xiuxian.game.world.dto.WorldTileResponse;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.entity.MapRoute;
import com.xiuxian.game.world.entity.PlayerNodeDiscovery;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.PlayerWorldTile;
import com.xiuxian.game.world.entity.WorldTile;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.MapRouteMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDiscoveryMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.PlayerWorldTileMapper;
import com.xiuxian.game.world.mapper.WorldTileMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorldMapService {
    private static final int WORLD_WIDTH = 20;
    private static final int WORLD_HEIGHT = 20;
    private static final int VIEW_RADIUS = 2;
    private static final DateTimeFormatter RESPONSE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };

    private final WorldTileMapper worldTileMapper;
    private final MapNodeMapper mapNodeMapper;
    private final MapRouteMapper mapRouteMapper;
    private final PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper;
    private final PlayerWorldTileMapper playerWorldTileMapper;
    private final PlayerPositionMapper playerPositionMapper;
    private final MapRegionMapper mapRegionMapper;
    private final PlayerMapper playerMapper;
    private final WorldService worldService;
    private final GoalService goalService;
    private final RewardService rewardService;
    private final PlayerActionLogMapper playerActionLogMapper;
    private final PlayerIntelService playerIntelService;
    private final SectResourcePointService sectResourcePointService;
    private final CultivationPathService cultivationPathService;
    private final ObjectMapper objectMapper;

    public WorldMapService(
            WorldTileMapper worldTileMapper,
            MapNodeMapper mapNodeMapper,
            MapRouteMapper mapRouteMapper,
            PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper,
            PlayerWorldTileMapper playerWorldTileMapper,
            PlayerPositionMapper playerPositionMapper,
            MapRegionMapper mapRegionMapper,
            PlayerMapper playerMapper,
            WorldService worldService,
            GoalService goalService,
            RewardService rewardService,
            PlayerActionLogMapper playerActionLogMapper,
            PlayerIntelService playerIntelService,
            SectResourcePointService sectResourcePointService,
            CultivationPathService cultivationPathService,
            ObjectMapper objectMapper
    ) {
        this.worldTileMapper = worldTileMapper;
        this.mapNodeMapper = mapNodeMapper;
        this.mapRouteMapper = mapRouteMapper;
        this.playerNodeDiscoveryMapper = playerNodeDiscoveryMapper;
        this.playerWorldTileMapper = playerWorldTileMapper;
        this.playerPositionMapper = playerPositionMapper;
        this.mapRegionMapper = mapRegionMapper;
        this.playerMapper = playerMapper;
        this.worldService = worldService;
        this.goalService = goalService;
        this.rewardService = rewardService;
        this.playerActionLogMapper = playerActionLogMapper;
        this.playerIntelService = playerIntelService;
        this.sectResourcePointService = sectResourcePointService;
        this.cultivationPathService = cultivationPathService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public WorldMapResponse map(Long playerId) {
        ensureWorldGenerated();
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        revealAround(playerId, position.getTileId());
        return buildMap(playerId, position, List.of(), null);
    }

    @Transactional
    public NodeWorldMapResponse nodeMap(Long playerId) {
        ensureWorldGenerated();
        PlayerPosition position = ensurePlayerPosition(playerId);
        Optional<String> settlementMessage = settleCompletedTravel(playerId, position);
        MapNode currentNode = ensurePlayerNodePosition(playerId, position);
        revealAround(playerId, position.getTileId());
        return buildNodeMap(playerId, position, currentNode, settlementMessage.map(message -> List.of(message)).orElseGet(List::of), null);
    }

    @Transactional
    public NodeWorldMapResponse travel(Long playerId, Long nodeId) {
        ensureWorldGenerated();
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        MapNode currentNode = ensurePlayerNodePosition(playerId, position);
        TravelStatus activeTravel = travelStatus(position);
        if (activeTravel.traveling()) {
            throw new BusinessException("正在赶往" + activeTravel.destinationName() + "，尚余 " + activeTravel.remainingSeconds() + " 秒", "MAP_NODE_TRAVEL_IN_PROGRESS");
        }
        MapNode targetNode = requireNode(nodeId);
        if (targetNode.getId().equals(currentNode.getId())) {
            return buildNodeMap(playerId, position, currentNode, List.of("你仍驻足于" + currentNode.getName() + "。"), null);
        }
        MapRoute route = routeBetween(currentNode.getId(), targetNode.getId())
                .orElseThrow(() -> new BusinessException("尚未发现通往" + targetNode.getName() + "的路线", "MAP_NODE_ROUTE_LOCKED"));
        if (!Integer.valueOf(1).equals(route.getEnabled())) {
            throw new BusinessException("这条路线暂不可通行", "MAP_NODE_ROUTE_DISABLED");
        }
        Player player = playerMapper.selectById(playerId);
        if (player == null) {
            throw new BusinessException("角色不存在", "PLAYER_NOT_FOUND");
        }
        String routeDisabledReason = routeDisabledReason(route, player);
        if (!routeDisabledReason.isBlank()) {
            throw new BusinessException(routeDisabledReason, "MAP_NODE_REALM_LOCKED");
        }
        if (route.getSpiritStoneCost() != null && route.getSpiritStoneCost() > 0) {
            int spent = playerMapper.spendSpiritStone(playerId, route.getSpiritStoneCost().longValue());
            if (spent != 1) {
                throw new BusinessException("灵石不足，无法启程", "MAP_NODE_TRAVEL_STONE_NOT_ENOUGH");
            }
        }
        WorldTile anchorTile = anchorTileForNode(targetNode).orElseGet(() -> requireTile(position.getTileId()));
        LocalDateTime now = LocalDateTime.now();
        int travelSeconds = Math.max(0, route.getTravelSeconds() == null ? 0 : route.getTravelSeconds());
        if (travelSeconds == 0) {
            completeTravel(playerId, position, targetNode, anchorTile, now);
            String message = arrivalMessage(currentNode, targetNode, route);
            return buildNodeMap(playerId, position, targetNode, List.of(message), null);
        }
        position.setDestinationNodeId(targetNode.getId());
        position.setDestinationTileId(anchorTile.getId());
        position.setTravelStartedAt(now);
        position.setTravelArriveAt(now.plusSeconds(travelSeconds));
        position.setUpdatedAt(now);
        playerPositionMapper.updateById(position);
        String message = departureMessage(currentNode, targetNode, route, position.getTravelArriveAt());
        return buildNodeMap(playerId, position, currentNode, List.of(message), null);
    }

    @Transactional
    public WorldMapResponse move(Long playerId, String direction) {
        ensureWorldGenerated();
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        if (nodeMapEnabled()) {
            throw new BusinessException("世界移动已切换为地标路线，请通过世界地图选择地标前往", "WORLD_GRID_MOVE_DEPRECATED");
        }
        ensureNotTraveling(position);
        WorldTile current = requireTile(position.getTileId());
        int[] delta = directionDelta(direction);
        int targetX = current.getX() + delta[0];
        int targetY = current.getY() + delta[1];
        if (targetX < 0 || targetX >= WORLD_WIDTH || targetY < 0 || targetY >= WORLD_HEIGHT) {
            throw new BusinessException("此方向已到世界边界", "WORLD_MAP_OUT_OF_BOUNDS");
        }
        WorldTile target = tileAt(targetX, targetY)
                .orElseThrow(() -> new BusinessException("目标地块尚未生成", "WORLD_TILE_MISSING"));
        Player player = playerMapper.selectById(playerId);
        if (player == null) {
            throw new BusinessException("角色不存在", "PLAYER_NOT_FOUND");
        }
        player.setCurrentRegionId(target.getRegionId());
        playerMapper.updateById(player);

        LocalDateTime now = LocalDateTime.now();
        position.setTileId(target.getId());
        position.setCurrentNodeId(null);
        position.setLastMovedAt(now);
        position.setUpdatedAt(now);
        playerPositionMapper.updateById(position);
        revealAround(playerId, target.getId());
        markDiscovered(target, playerId);

        String message = "抵达" + terrainName(target.getTerrainType()) + "地块，周围迷雾稍稍散开。";
        return buildMap(playerId, position, List.of(message), null);
    }

    @Transactional
    public WorldMapResponse act(Long playerId, String actionCode) {
        ensureWorldGenerated();
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        ensureNotTraveling(position);
        revealAround(playerId, position.getTileId());
        WorldTile tile = requireTile(position.getTileId());
        String normalizedAction = normalizeAction(actionCode);
        return executeAction(playerId, position, tile, normalizedAction);
    }

    @Transactional
    public WorldMapResponse actIntent(Long playerId, String intent) {
        ensureWorldGenerated();
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        ensureNotTraveling(position);
        revealAround(playerId, position.getTileId());
        WorldTile tile = requireTile(position.getTileId());
        IntentActionSelection selection = actionSelectionForIntent(playerId, tile, normalizeIntent(intent));
        if (selection.actionCode() == null || selection.actionCode().isBlank()) {
            return buildMap(playerId, position, List.of(selection.message()), null);
        }
        return executeAction(playerId, position, tile, selection.actionCode());
    }

    private WorldMapResponse executeAction(Long playerId, PlayerPosition position, WorldTile tile, String normalizedAction) {
        String disabledReason = actionDisabledReason(tile, normalizedAction);
        if (disabledReason != null) {
            throw new BusinessException(disabledReason, "WORLD_ACTION_DISABLED");
        }
        if (actedToday(playerId, tile.getId(), normalizedAction)) {
            return buildMap(playerId, position, List.of(repeatedActionMessage(normalizedAction)), null);
        }

        ActionOutcome outcome = actionOutcome(tile, normalizedAction);
        if (outcome.rewardJson() != null && !outcome.rewardJson().isBlank()) {
            RewardSummary reward = rewardService.grant(playerId, outcome.rewardJson(), "WORLD_TILE_ACTION", tile.getId() + ":" + normalizedAction);
            if (!reward.messages().isEmpty()) {
                outcome = outcome.withMessages(appendMessages(outcome.messages(), reward.messages()));
            }
        }
        List<String> sectMessages = sectResourcePointService.registerFromWorldAction(playerId, tile, normalizedAction, parseTags(tile.getResourceTagsJson()));
        if (!sectMessages.isEmpty()) {
            outcome = outcome.withMessages(appendMessages(outcome.messages(), sectMessages));
        }
        String detailJson = actionDetailJson(tile, normalizedAction, outcome);
        goalService.recordAction(playerId, outcome.goalActionType(), 1, detailJson);
        recordIntelIfAny(playerId, tile, normalizedAction, outcome);
        if (outcome.chronicleTitle() != null && !outcome.chronicleTitle().isBlank()) {
            worldService.recordChronicle(playerId, "WORLD_TILE_ACTION", outcome.chronicleTitle(), outcome.chronicleSummary(), detailJson);
        }
        return buildMap(playerId, position, outcome.messages(), resultCard(tile, normalizedAction, outcome));
    }

    private WorldMapResponse buildMap(Long playerId, PlayerPosition position, List<String> messages, GameResultCardResponse resultCard) {
        WorldTile current = requireTile(position.getTileId());
        List<PlayerWorldTile> fogRows = playerWorldTileMapper.selectList(new LambdaQueryWrapper<PlayerWorldTile>()
                .eq(PlayerWorldTile::getPlayerId, playerId));
        Map<Long, PlayerWorldTile> fogByTile = new HashMap<>();
        for (PlayerWorldTile row : fogRows) {
            fogByTile.put(row.getTileId(), row);
        }
        Map<Long, MapRegion> regionById = regionsById();
        CultivationPathResponse currentPath = cultivationPathService.current(playerId).orElse(null);
        List<WorldTileResponse> tiles = worldTileMapper.selectList(null).stream()
                .filter(tile -> Math.abs(tile.getX() - current.getX()) <= VIEW_RADIUS && Math.abs(tile.getY() - current.getY()) <= VIEW_RADIUS)
                .sorted(Comparator.comparing(WorldTile::getY).thenComparing(WorldTile::getX))
                .map(tile -> toResponse(tile, fogByTile.get(tile.getId()), regionById.get(tile.getRegionId()), Objects.equals(tile.getId(), current.getId()), currentPath, playerId))
                .toList();
        WorldTileResponse currentResponse = toResponse(current, fogByTile.get(current.getId()), regionById.get(current.getRegionId()), true, currentPath, playerId);
        return new WorldMapResponse(WORLD_WIDTH, WORLD_HEIGHT, currentResponse, tiles, messages, resultCard);
    }

    private NodeWorldMapResponse buildNodeMap(Long playerId, PlayerPosition position, MapNode currentNode, List<String> messages, GameResultCardResponse resultCard) {
        WorldTile current = requireTile(position.getTileId());
        PlayerWorldTile currentFog = playerWorldTileMapper.selectOne(new LambdaQueryWrapper<PlayerWorldTile>()
                .eq(PlayerWorldTile::getPlayerId, playerId)
                .eq(PlayerWorldTile::getTileId, current.getId())
                .last("LIMIT 1"));
        Map<Long, MapRegion> regionById = regionsById();
        CultivationPathResponse currentPath = cultivationPathService.current(playerId).orElse(null);
        WorldTileResponse currentTile = toResponse(current, currentFog, regionById.get(current.getRegionId()), true, currentPath, playerId);
        Map<Long, PlayerNodeDiscovery> discoveryByNode = nodeDiscoveryByNode(playerId);
        List<MapRoute> routes = enabledRoutesFrom(currentNode.getId());
        Map<Long, MapRoute> routeByTarget = new HashMap<>();
        for (MapRoute route : routes) {
            routeByTarget.put(route.getToNodeId(), route);
        }
        Player player = playerMapper.selectById(playerId);
        List<MapNode> nodes = mapNodeMapper.selectList(new LambdaQueryWrapper<MapNode>()
                        .eq(MapNode::getEnabled, 1)
                        .orderByAsc(MapNode::getSortOrder)
                        .orderByAsc(MapNode::getId))
                .stream()
                .filter(node -> node.getId().equals(currentNode.getId())
                        || discoveryByNode.containsKey(node.getId())
                        || routeByTarget.containsKey(node.getId()))
                .toList();
        List<MapNodeResponse> responses = nodes.stream()
                .map(node -> toNodeResponse(node, discoveryByNode.get(node.getId()), routeByTarget.get(node.getId()), node.getId().equals(currentNode.getId()), currentTile, player))
                .toList();
        List<String> continents = responses.stream().map(MapNodeResponse::continentName).distinct().toList();
        List<String> zones = responses.stream().map(MapNodeResponse::zoneName).distinct().toList();
        MapNodeResponse currentResponse = responses.stream()
                .filter(MapNodeResponse::current)
                .findFirst()
                .orElseGet(() -> toNodeResponse(currentNode, discoveryByNode.get(currentNode.getId()), null, true, currentTile, player));
        TravelStatus travelStatus = travelStatus(position);
        return new NodeWorldMapResponse(
                currentResponse,
                currentTile,
                responses,
                continents,
                zones,
                messages,
                travelStatus.traveling(),
                travelStatus.destinationNodeId(),
                travelStatus.destinationName(),
                travelStatus.arriveAt(),
                travelStatus.remainingSeconds(),
                resultCard
        );
    }

    private WorldTileResponse toResponse(WorldTile tile, PlayerWorldTile fog, MapRegion region, boolean current, CultivationPathResponse currentPath, Long playerId) {
        String fogLevel = fog == null ? "UNKNOWN" : fog.getFogLevel();
        boolean visible = !"UNKNOWN".equals(fogLevel);
        List<String> resourceTags = visible ? parseTags(tile.getResourceTagsJson()) : List.of();
        List<String> encounterTags = visible ? parseTags(tile.getEncounterTagsJson()) : List.of();
        Set<String> completedActionCodes = current && playerId != null ? actedActionCodesToday(playerId, tile.getId()) : Set.of();
        return new WorldTileResponse(
                tile.getId(),
                tile.getX(),
                tile.getY(),
                visible ? tile.getRegionId() : null,
                visible && region != null ? region.getName() : "",
                visible ? tile.getTerrainType() : "UNKNOWN",
                visible ? terrainName(tile.getTerrainType()) : "未知",
                visible ? tile.getSpiritDensity() : 0,
                visible ? tile.getRiskLevel() : 0,
                fogLevel,
                current,
                visible ? tile.getControllingSectId() : null,
                visible ? tile.getDiscoveredByPlayerId() : null,
                visible ? tile.getSpecialLocationType() : "",
                visible ? specialLocationName(tile.getSpecialLocationType()) : "",
                resourceTags,
                encounterTags,
                current ? actions(tile, resourceTags, encounterTags, currentPath, completedActionCodes) : List.of()
        );
    }

    private MapNodeResponse toNodeResponse(MapNode node, PlayerNodeDiscovery discovery, MapRoute route, boolean current, WorldTileResponse currentTile, Player player) {
        String disabledReason = routeDisabledReason(route, player);
        boolean reachable = current || (route != null && disabledReason.isBlank());
        String discoveryLevel = current ? "EXPLORED" : discovery == null ? "DISCOVERED" : discovery.getDiscoveryLevel();
        List<TileActionResponse> actions = current ? currentTile.actions() : List.of();
        return new MapNodeResponse(
                node.getId(),
                node.getCode(),
                node.getRegionId(),
                node.getAnchorTileId(),
                node.getName(),
                node.getNodeType(),
                nodeTypeName(node.getNodeType()),
                node.getContinentName(),
                node.getZoneName(),
                node.getDangerLevel(),
                node.getSpiritDensity(),
                node.getDescription(),
                parseTags(node.getResourceTagsJson()),
                parseTags(node.getEncounterTagsJson()),
                discoveryLevel,
                discovery == null ? 0 : Math.max(0, discovery.getExploreDepth() == null ? 0 : discovery.getExploreDepth()),
                current,
                reachable,
                reachable ? "" : disabledReason.isBlank() ? "尚未发现通往此地的路线" : disabledReason,
                route == null ? 0 : route.getTravelSeconds(),
                route == null ? 0 : route.getSpiritStoneCost(),
                actions
        );
    }

    private String routeDisabledReason(MapRoute route, Player player) {
        if (route == null || player == null) {
            return "";
        }
        String minRealm = route.getMinRealm() == null || route.getMinRealm().isBlank() ? "QI_REFINING" : route.getMinRealm();
        if (realmIndex(player.getRealm()) < realmIndex(minRealm)) {
            return "境界不足，需要" + realmName(minRealm) + "后通行";
        }
        return "";
    }

    private String nodeTypeName(String nodeType) {
        return switch (nodeType == null ? "" : nodeType) {
            case "MARKET" -> "坊市";
            case "FERRY" -> "渡口";
            case "PORT" -> "港口";
            case "FIELD" -> "野外";
            case "HERB_FIELD" -> "灵田";
            case "FOREST" -> "险地";
            case "MARSH" -> "沼泽";
            case "REEF" -> "礁海";
            case "MINE" -> "矿脉";
            case "WASTELAND" -> "荒原";
            case "BEAST_DEN" -> "兽巢";
            case "ICE_FIELD" -> "冰原";
            case "VOLCANO" -> "火山";
            case "THUNDER" -> "雷域";
            case "SKY_CITY" -> "天城";
            case "STAR_SEA" -> "星海";
            case "VOID_RIFT" -> "虚空裂隙";
            case "ABYSS" -> "深渊";
            case "NECROPOLIS" -> "旧都";
            case "RUINS" -> "遗迹";
            case "CAVE" -> "洞府";
            case "SECT" -> "宗门";
            default -> "地标";
        };
    }

    private List<TileActionResponse> actions(WorldTile tile, List<String> resourceTags, List<String> encounterTags, CultivationPathResponse currentPath, Set<String> completedActionCodes) {
        List<TileActionResponse> actions = new ArrayList<>();
        actions.add(actionResponse(
                tile,
                "SCOUT",
                "侦查",
                "观察地势、灵气和潜在遭遇，降低下一次行动的不确定性。",
                riskLabel(tile.getRiskLevel() - 1),
                Math.max(0, tile.getRiskLevel() - 1),
                "消耗少量时间",
                "可能获得情报",
                routeHint(tile),
                "",
                true,
                "",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "GATHER",
                "采集",
                "采集当前地形孕育的材料，后续可用于炼丹、炼器或制符。",
                riskLabel(tile.getRiskLevel()),
                tile.getRiskLevel(),
                "消耗 1 次探索",
                resourceTags.isEmpty() ? "暂无明确材料" : "可能获得：" + String.join("、", resourceTags.stream().map(this::tagName).toList()),
                routeHint(tile),
                "",
                !resourceTags.isEmpty(),
                resourceTags.isEmpty() ? "此地暂未发现可采集资源" : "",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "SEARCH",
                "搜索",
                "寻找隐藏事件、秘境入口或过路 NPC。",
                riskLabel(tile.getRiskLevel()),
                tile.getRiskLevel(),
                "消耗 1 次探索",
                "可能触发事件链",
                routeHint(tile),
                "",
                true,
                "",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "TRACK",
                "追踪",
                "沿敌踪反查活动范围，把模糊遭遇转成可准备的斗法目标。",
                riskLabel(tile.getRiskLevel() + 1),
                tile.getRiskLevel() + 1,
                "消耗情报与体力",
                encounterTags.isEmpty() ? "暂无可追踪敌踪" : "追踪：" + String.join("、", encounterTags.stream().map(this::tagName).toList()),
                routeHint(tile),
                encounterTags.isEmpty() ? "" : "/battle?npc=" + npcTemplateIdForTile(tile),
                !encounterTags.isEmpty(),
                encounterTags.isEmpty() ? "此地暂未发现可追踪敌踪" : "",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "BREAK_ARRAY",
                "破阵",
                "尝试破解遗迹、秘境或灵脉阵纹，优先打开非战斗入口。",
                riskLabel(tile.getRiskLevel()),
                tile.getRiskLevel(),
                "消耗灵力或符箓",
                canBreakArray(tile) ? "可能开启秘境、遗迹或隐藏通路" : "暂无明显阵纹",
                routeHint(tile),
                canBreakArray(tile) ? locationRouteTarget(tile) : "",
                canBreakArray(tile),
                canBreakArray(tile) ? "" : "此地没有可破解阵纹",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "IDENTIFY_HERB",
                "辨药",
                "辨认草脉药性，提升材料品质判断，并可能形成炼丹或坊市情报。",
                riskLabel(Math.max(0, tile.getRiskLevel() - 1)),
                Math.max(0, tile.getRiskLevel() - 1),
                "消耗少量时间",
                canIdentifyHerb(tile, resourceTags) ? "可能获得药性情报" : "暂无可辨药材",
                routeHint(tile),
                "/market",
                canIdentifyHerb(tile, resourceTags),
                canIdentifyHerb(tile, resourceTags) ? "" : "此地暂无可辨认药材",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "NEGOTIATE",
                "交涉",
                "与城镇、商旅或守地修士交涉，可能转为交易、委托或避免战斗。",
                riskLabel(Math.max(0, tile.getRiskLevel() - 1)),
                Math.max(0, tile.getRiskLevel() - 1),
                "可能消耗灵石或声望",
                canNegotiate(tile) ? "可能获得交易和委托线索" : "暂无可交涉对象",
                routeHint(tile),
                canNegotiate(tile) ? "/market" : "",
                canNegotiate(tile),
                canNegotiate(tile) ? "" : "此地没有稳定交涉对象",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "CHALLENGE",
                "挑战",
                "处理此地潜伏的敌人或资源守卫，战利品可进入背包、坊市和拍卖。",
                riskLabel(tile.getRiskLevel() + 1),
                tile.getRiskLevel() + 1,
                "消耗气血与灵力",
                encounterTags.isEmpty() ? "暂无明确敌踪" : "可能遭遇：" + String.join("、", encounterTags.stream().map(this::tagName).toList()),
                routeHint(tile),
                encounterTags.isEmpty() ? "" : "/battle?npc=" + npcTemplateIdForTile(tile),
                !encounterTags.isEmpty(),
                encounterTags.isEmpty() ? "此地暂未发现可挑战目标" : "",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "CAMP",
                "扎营",
                "整理伤势、记录地形和补给情况，为下一次探索或战斗做准备。",
                "低风险",
                Math.max(0, tile.getRiskLevel() - 2),
                "消耗少量时间",
                "获得少量修为并记录地点日志",
                routeHint(tile),
                "",
                true,
                "",
                currentPath,
                completedActionCodes
        ));
        actions.add(actionResponse(
                tile,
                "REGISTER",
                "登记",
                "把资源点、敌踪或入口整理成宗门/社交/市场可消费的情报。",
                "低风险",
                Math.max(0, tile.getRiskLevel() - 2),
                "消耗少量时间",
                canRegister(tile, resourceTags, encounterTags) ? "登记后可进入宗门、情报或行情循环" : "暂无可登记发现",
                routeHint(tile),
                "/sect",
                canRegister(tile, resourceTags, encounterTags),
                canRegister(tile, resourceTags, encounterTags) ? "" : "此地暂无可登记发现",
                currentPath,
                completedActionCodes
        ));
        if (tile.getSpecialLocationType() != null && !tile.getSpecialLocationType().isBlank()) {
            actions.add(actionResponse(
                    tile,
                    "ENTER_LOCATION",
                    "进入地点",
                    "进入" + specialLocationName(tile.getSpecialLocationType()) + "，可能开启秘境、城镇功能或宗门委托。",
                    riskLabel(tile.getRiskLevel()),
                    tile.getRiskLevel(),
                    "视地点而定",
                    specialLocationName(tile.getSpecialLocationType()),
                    routeHint(tile),
                    locationRouteTarget(tile),
                    true,
                    "",
                    currentPath,
                    completedActionCodes
            ));
        }
        return actions;
    }

    private TileActionResponse actionResponse(
            WorldTile tile,
            String code,
            String name,
            String description,
            String riskLabel,
            Integer riskLevel,
            String costText,
            String rewardHint,
            String routeHint,
            String routeTarget,
            Boolean enabled,
            String disabledReason,
            CultivationPathResponse currentPath,
            Set<String> completedActionCodes
    ) {
        String repeatedReason = completedActionCodes.contains(code) ? repeatedActionMessage(code) : "";
        boolean actionEnabled = Boolean.TRUE.equals(enabled) && repeatedReason.isBlank();
        String actionDisabledReason = repeatedReason.isBlank() ? (disabledReason == null ? "" : disabledReason) : repeatedReason;
        return new TileActionResponse(
                code,
                name,
                description,
                riskLabel,
                riskLevel,
                costText,
                rewardHint,
                routeHint,
                routeTarget,
                actionEnabled,
                actionDisabledReason,
                preparationHints(tile, code, currentPath),
                linkedSystems(tile, code),
                failureRisks(tile, code),
                followUpRoutes(tile, code, routeTarget)
        );
    }

    private List<String> preparationHints(WorldTile tile, String actionCode, CultivationPathResponse currentPath) {
        List<String> hints = new ArrayList<>();
        switch (actionCode) {
            case "SCOUT" -> {
                hints.add("带罗盘或地图残片可提高线索质量");
                hints.add("优先确认敌踪，再决定是否挑战");
            }
            case "GATHER" -> {
                hints.add("药锄、矿镐或采集工具可减少损耗");
                hints.add("材料可进入炼丹、炼器、制符或坊市求购");
            }
            case "SEARCH" -> {
                hints.add("保留一次探索次数，避免线索过期");
                hints.add("发现事件链后可先整理补给再继续");
            }
            case "TRACK" -> {
                hints.add("先查看敌踪情报，再决定是否进入斗法");
                hints.add("追踪会把模糊遭遇整理成战斗准备入口");
            }
            case "BREAK_ARRAY" -> {
                hints.add("法修、阵盘和破阵符可以降低失败损耗");
                hints.add("破阵优先打开秘境、遗迹或非战斗分支");
            }
            case "IDENTIFY_HERB" -> {
                hints.add("丹修和药锄更容易辨认药性");
                hints.add("药性情报可用于炼丹、坊市求购和宗门灵田");
            }
            case "NEGOTIATE" -> {
                hints.add("交涉前预留灵石或宗门身份更稳");
                hints.add("交涉可转成交易、护送、委托或避免战斗");
            }
            case "CHALLENGE" -> {
                hints.add("检查气血、灵力、丹药和装备耐久");
                hints.add("先侦查可把敌踪沉淀为情报");
            }
            case "CAMP" -> {
                hints.add("适合在高风险地块行动前整理状态");
                hints.add("扎营会记录地点，方便后续回看");
            }
            case "REGISTER" -> {
                hints.add("登记会把发现转成宗门、情报或市场可消费线索");
                hints.add("适合在采集、侦查或进入地点后补充公共进度");
            }
            case "ENTER_LOCATION" -> {
                hints.add("进入前确认灵石、补给和可撤退路线");
                hints.add("地点入口可沉淀为秘境或市场情报");
            }
            default -> hints.add("按当前状态行动");
        }
        if (tile.getRiskLevel() >= 5) {
            hints.add("当前地块风险较高，建议准备恢复丹药");
        }
        hints.addAll(cultivationPathService.worldActionHints(currentPath, actionCode));
        return hints;
    }

    private List<String> linkedSystems(WorldTile tile, String actionCode) {
        List<String> systems = new ArrayList<>();
        switch (actionCode) {
            case "SCOUT" -> systems.addAll(List.of("情报", "战斗准备", "记录"));
            case "GATHER" -> systems.addAll(List.of("背包", "副业", "坊市"));
            case "SEARCH" -> systems.addAll(List.of("事件链", "秘境", "纪事"));
            case "TRACK" -> systems.addAll(List.of("斗法准备", "情报", "记录"));
            case "BREAK_ARRAY" -> systems.addAll(List.of("秘境", "路线", "事件链"));
            case "IDENTIFY_HERB" -> systems.addAll(List.of("炼丹", "坊市", "情报"));
            case "NEGOTIATE" -> systems.addAll(List.of("坊市", "委托", "社交"));
            case "CHALLENGE" -> systems.addAll(List.of("斗法", "战利品", "记录"));
            case "CAMP" -> systems.addAll(List.of("洞府", "状态", "地点日志"));
            case "REGISTER" -> systems.addAll(List.of("宗门", "情报", "市场"));
            case "ENTER_LOCATION" -> systems.addAll(List.of(locationSystem(tile), "情报", "纪事"));
            default -> systems.add("世界");
        }
        return systems;
    }

    private List<String> failureRisks(WorldTile tile, String actionCode) {
        List<String> risks = new ArrayList<>();
        switch (actionCode) {
            case "GATHER" -> risks.add("可能只获得少量材料或消耗探索次数");
            case "SEARCH" -> risks.add("可能触发敌踪或得到不完整线索");
            case "TRACK" -> risks.add("追踪失败可能暴露行踪并提高战斗风险");
            case "BREAK_ARRAY" -> risks.add("破阵失败可能损耗灵力、符箓或打开危险分支");
            case "IDENTIFY_HERB" -> risks.add("辨药失败可能得到低品质材料或假药性");
            case "NEGOTIATE" -> risks.add("交涉失败可能提高价格或触发敌意");
            case "CHALLENGE" -> {
                risks.add("失败可能产生伤势和耐久损耗");
                risks.add("战斗奖励只由真实斗法结算");
            }
            case "REGISTER" -> risks.add("登记本身风险低，但会公开部分发现信息");
            case "ENTER_LOCATION" -> risks.add("入口可能需要灵石或境界条件");
            default -> risks.add("失败损失较低，主要消耗时间");
        }
        if (tile.getRiskLevel() >= 5) {
            risks.add("高风险地块可能放大失败损失");
        }
        return risks;
    }

    private List<String> followUpRoutes(WorldTile tile, String actionCode, String routeTarget) {
        List<String> routes = new ArrayList<>();
        routes.add("/inventory");
        if ("GATHER".equals(actionCode) || "IDENTIFY_HERB".equals(actionCode)) {
            routes.add("/professions");
        }
        if ("GATHER".equals(actionCode) || "SEARCH".equals(actionCode)) {
            routes.add("/market");
        }
        if ("CHALLENGE".equals(actionCode) || "SCOUT".equals(actionCode) || "TRACK".equals(actionCode)) {
            routes.add(routeTarget == null || routeTarget.isBlank() ? "/battle" : routeTarget);
        }
        if ("BREAK_ARRAY".equals(actionCode)) {
            routes.add(routeTarget == null || routeTarget.isBlank() ? "/secret-realm" : routeTarget);
        }
        if ("IDENTIFY_HERB".equals(actionCode) || "NEGOTIATE".equals(actionCode)) {
            routes.add("/market");
        }
        if ("REGISTER".equals(actionCode)) {
            routes.add("/sect");
            routes.add("/social");
        }
        if ("ENTER_LOCATION".equals(actionCode) && routeTarget != null && !routeTarget.isBlank()) {
            routes.add(routeTarget);
        }
        if ("CAMP".equals(actionCode)) {
            routes.add("/facilities");
        }
        return routes.stream().distinct().toList();
    }

    private String locationSystem(WorldTile tile) {
        return switch (tile.getSpecialLocationType() == null ? "" : tile.getSpecialLocationType()) {
            case "TOWN" -> "坊市";
            case "FERRY" -> "坊市";
            case "HERB_FIELD", "SECRET_REALM", "RUINS", "MINE" -> "秘境";
            default -> "地点";
        };
    }

    private boolean canBreakArray(WorldTile tile) {
        String location = tile.getSpecialLocationType() == null ? "" : tile.getSpecialLocationType();
        return "ruins".equals(tile.getTerrainType())
                || "RUINS".equals(location)
                || "SECRET_REALM".equals(location)
                || "HERB_FIELD".equals(location)
                || "MINE".equals(location);
    }

    private boolean canIdentifyHerb(WorldTile tile, List<String> resourceTags) {
        if ("forest".equals(tile.getTerrainType()) || "HERB_FIELD".equals(tile.getSpecialLocationType())) {
            return true;
        }
        return resourceTags.stream().anyMatch(tag -> tag.contains("草") || tag.contains("药") || tag.contains("木"));
    }

    private boolean canNegotiate(WorldTile tile) {
        String location = tile.getSpecialLocationType() == null ? "" : tile.getSpecialLocationType();
        return "TOWN".equals(location) || "plain".equals(tile.getTerrainType()) || "water".equals(tile.getTerrainType());
    }

    private boolean canRegister(WorldTile tile, List<String> resourceTags, List<String> encounterTags) {
        return !resourceTags.isEmpty()
                || !encounterTags.isEmpty()
                || (tile.getSpecialLocationType() != null && !tile.getSpecialLocationType().isBlank());
    }

    private String normalizeAction(String actionCode) {
        String value = actionCode == null ? "" : actionCode.trim().toUpperCase();
        return switch (value) {
            case "SCOUT", "GATHER", "SEARCH", "TRACK", "BREAK_ARRAY", "IDENTIFY_HERB", "NEGOTIATE", "CHALLENGE", "CAMP", "REGISTER", "ENTER_LOCATION" -> value;
            default -> throw new BusinessException("未知地块行动", "WORLD_ACTION_UNKNOWN");
        };
    }

    private String normalizeIntent(String intent) {
        String value = intent == null ? "" : intent.trim().toUpperCase();
        return switch (value) {
            case "RESOURCE", "CLUE", "ENCOUNTER", "PREPARE" -> value;
            default -> throw new BusinessException("未知行动意图", "WORLD_ACTION_INTENT_UNKNOWN");
        };
    }

    private IntentActionSelection actionSelectionForIntent(Long playerId, WorldTile tile, String intent) {
        List<String> candidates = switch (intent) {
            case "RESOURCE" -> List.of("GATHER", "IDENTIFY_HERB", "REGISTER", "SEARCH");
            case "CLUE" -> List.of("SEARCH", "BREAK_ARRAY", "ENTER_LOCATION", "SCOUT");
            case "ENCOUNTER" -> List.of("TRACK", "CHALLENGE", "SCOUT");
            case "PREPARE" -> List.of("NEGOTIATE", "CAMP", "REGISTER", "SCOUT");
            default -> List.of("SCOUT");
        };
        List<String> enabledCandidates = new ArrayList<>();
        for (String candidate : candidates) {
            if (actionDisabledReason(tile, candidate) != null) {
                continue;
            }
            enabledCandidates.add(candidate);
            if (!actedToday(playerId, tile.getId(), candidate)) {
                return new IntentActionSelection(candidate, "");
            }
        }
        if (!enabledCandidates.isEmpty()) {
            return new IntentActionSelection("", "今日此类地点行动已处理完毕，地点日志保留结果，明日可再次获取收益。");
        }
        return new IntentActionSelection("", "当前地点没有可执行的" + intentName(intent) + "行动。");
    }

    private String intentName(String intent) {
        return switch (intent) {
            case "RESOURCE" -> "资源";
            case "CLUE" -> "线索";
            case "ENCOUNTER" -> "敌踪";
            case "PREPARE" -> "整备";
            default -> "地点";
        };
    }

    private String actionDisabledReason(WorldTile tile, String actionCode) {
        List<String> resourceTags = parseTags(tile.getResourceTagsJson());
        List<String> encounterTags = parseTags(tile.getEncounterTagsJson());
        if ("GATHER".equals(actionCode) && resourceTags.isEmpty()) {
            return "此地暂未发现可采集资源";
        }
        if ("TRACK".equals(actionCode) && encounterTags.isEmpty()) {
            return "此地暂未发现可追踪敌踪";
        }
        if ("BREAK_ARRAY".equals(actionCode) && !canBreakArray(tile)) {
            return "此地没有可破解阵纹";
        }
        if ("IDENTIFY_HERB".equals(actionCode) && !canIdentifyHerb(tile, resourceTags)) {
            return "此地暂无可辨认药材";
        }
        if ("NEGOTIATE".equals(actionCode) && !canNegotiate(tile)) {
            return "此地没有稳定交涉对象";
        }
        if ("CHALLENGE".equals(actionCode) && encounterTags.isEmpty()) {
            return "此地暂未发现可挑战目标";
        }
        if ("REGISTER".equals(actionCode) && !canRegister(tile, resourceTags, encounterTags)) {
            return "此地暂无可登记发现";
        }
        if ("ENTER_LOCATION".equals(actionCode) && (tile.getSpecialLocationType() == null || tile.getSpecialLocationType().isBlank())) {
            return "此地没有可进入的特殊地点";
        }
        return null;
    }

    private boolean actedToday(Long playerId, Long tileId, String actionCode) {
        Long count = playerActionLogMapper.selectCount(new LambdaQueryWrapper<PlayerActionLog>()
                .eq(PlayerActionLog::getPlayerId, playerId)
                .ge(PlayerActionLog::getCreatedAt, LocalDateTime.now().toLocalDate().atStartOfDay())
                .apply("JSON_UNQUOTE(JSON_EXTRACT(detail_json, '$.tileId')) = {0}", String.valueOf(tileId))
                .apply("JSON_UNQUOTE(JSON_EXTRACT(detail_json, '$.action')) = {0}", actionCode));
        return count != null && count > 0;
    }

    private Set<String> actedActionCodesToday(Long playerId, Long tileId) {
        List<PlayerActionLog> rows = playerActionLogMapper.selectList(new LambdaQueryWrapper<PlayerActionLog>()
                .eq(PlayerActionLog::getPlayerId, playerId)
                .ge(PlayerActionLog::getCreatedAt, LocalDateTime.now().toLocalDate().atStartOfDay())
                .apply("JSON_UNQUOTE(JSON_EXTRACT(detail_json, '$.tileId')) = {0}", String.valueOf(tileId)));
        if (rows == null || rows.isEmpty()) {
            return Set.of();
        }
        Set<String> actionCodes = new HashSet<>();
        for (PlayerActionLog row : rows) {
            String detailJson = row.getDetailJson();
            if (detailJson == null || detailJson.isBlank()) {
                continue;
            }
            try {
                Map<String, Object> detail = objectMapper.readValue(detailJson, new TypeReference<Map<String, Object>>() {
                });
                Object action = detail.get("action");
                if (action != null) {
                    actionCodes.add(String.valueOf(action));
                }
            } catch (Exception ignored) {
                // Ignore malformed historical logs; they should not hide current actions.
            }
        }
        return actionCodes;
    }

    private ActionOutcome actionOutcome(WorldTile tile, String actionCode) {
        return switch (actionCode) {
            case "SCOUT" -> scoutOutcome(tile);
            case "GATHER" -> gatherOutcome(tile);
            case "SEARCH" -> searchOutcome(tile);
            case "TRACK" -> trackOutcome(tile);
            case "BREAK_ARRAY" -> breakArrayOutcome(tile);
            case "IDENTIFY_HERB" -> identifyHerbOutcome(tile);
            case "NEGOTIATE" -> negotiateOutcome(tile);
            case "CHALLENGE" -> challengeOutcome(tile);
            case "CAMP" -> campOutcome(tile);
            case "REGISTER" -> registerOutcome(tile);
            case "ENTER_LOCATION" -> enterLocationOutcome(tile);
            default -> throw new BusinessException("未知地块行动", "WORLD_ACTION_UNKNOWN");
        };
    }

    private ActionOutcome scoutOutcome(WorldTile tile) {
        List<String> messages = new ArrayList<>();
        messages.add("你沿着" + terrainName(tile.getTerrainType()) + "边缘侦查，确认此地风险约为 " + tile.getRiskLevel() + "。");
        List<String> encounterTags = parseTags(tile.getEncounterTagsJson());
        if (!encounterTags.isEmpty()) {
            messages.add("敌踪：" + String.join("、", encounterTags) + "。建议先检查丹药、装备耐久和主修技能。");
        }
        String routeTarget = encounterTags.isEmpty() ? "" : "/battle?npc=" + npcTemplateIdForTile(tile);
        return new ActionOutcome(messages, JsonText.of("exp", Math.max(4, tile.getSpiritDensity() / 12)), "EXPLORE", "", "", routeTarget);
    }

    private ActionOutcome gatherOutcome(WorldTile tile) {
        GatherReward reward = gatherReward(tile);
        long exp = 8L + tile.getSpiritDensity() / 10L;
        List<String> messages = List.of("你在" + terrainName(tile.getTerrainType()) + "采得" + reward.itemName() + " x" + reward.quantity() + "，已收入背包，可用于炼制、交易或宗门登记。");
        return new ActionOutcome(
                messages,
                JsonText.of("exp", exp, "items", List.of(itemReward(reward.itemCode(), reward.quantity()))),
                "EXPLORE",
                "",
                "",
                ""
        );
    }

    private GatherReward gatherReward(WorldTile tile) {
        List<String> resourceTags = parseTags(tile.getResourceTagsJson());
        String terrain = tile.getTerrainType() == null ? "" : tile.getTerrainType();
        String location = tile.getSpecialLocationType() == null ? "" : tile.getSpecialLocationType();
        int bonusQuantity = ("HERB_FIELD".equals(location) || "MINE".equals(location)) ? 2 : 1;
        if ("HERB_FIELD".equals(location) || "forest".equals(terrain) || hasResourceTag(resourceTags, "灵草", "木", "药")) {
            return new GatherReward("SPIRIT_HERB", "凝露草", bonusQuantity);
        }
        if ("MINE".equals(location) || "mountain".equals(terrain) || hasResourceTag(resourceTags, "矿", "炼器")) {
            return new GatherReward("BLACK_IRON_ORE", "黑铁矿", bonusQuantity);
        }
        if ("FERRY".equals(location) || "water".equals(terrain) || hasResourceTag(resourceTags, "水系", "灵贝")) {
            return new GatherReward("WATER_SPIRIT_SHELL", "水灵贝", 1);
        }
        if ("RUINS".equals(location) || "ruins".equals(terrain) || hasResourceTag(resourceTags, "残页", "遗迹", "剑片")) {
            return new GatherReward("RUIN_SWORD_FRAGMENT", "遗迹剑片", 1);
        }
        if ("wasteland".equals(terrain) || hasResourceTag(resourceTags, "火系", "兽骨", "炎")) {
            return new GatherReward("FIRE_BONE_CHIP", "炎骨片", 1);
        }
        if (hasResourceTag(resourceTags, "行商", "墨", "符")) {
            return new GatherReward("BRINE_SPIRIT_INK", "咸灵墨", 1);
        }
        return new GatherReward("SPIRIT_HERB", "凝露草", 1);
    }

    private Map<String, Object> itemReward(String code, int quantity) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("code", code);
        item.put("quantity", quantity);
        return item;
    }

    private boolean hasResourceTag(List<String> tags, String... fragments) {
        return tags.stream().anyMatch(tag -> {
            for (String fragment : fragments) {
                if (tag.contains(fragment)) {
                    return true;
                }
            }
            return false;
        });
    }

    private ActionOutcome searchOutcome(WorldTile tile) {
        String location = specialLocationName(tile.getSpecialLocationType());
        List<String> messages = new ArrayList<>();
        if (location.isBlank()) {
            messages.add("你细搜" + terrainName(tile.getTerrainType()) + "，记录了一条适合后续事件链使用的地脉线索。");
        } else {
            messages.add("你在" + terrainName(tile.getTerrainType()) + "重新确认了" + location + "的位置，后续可从此处展开秘境或委托。");
        }
        return new ActionOutcome(messages, JsonText.of("exp", 10L + tile.getRiskLevel() * 2L), "EXPLORE", "", "", "");
    }

    private ActionOutcome trackOutcome(WorldTile tile) {
        List<String> encounterTags = parseTags(tile.getEncounterTagsJson());
        String enemy = encounterTags.isEmpty() ? "敌踪" : encounterTags.get(0);
        Long npcTemplateId = npcTemplateIdForTile(tile);
        List<String> messages = List.of(
                "你沿着" + enemy + "留下的痕迹追踪，确认了可备战的遭遇位置。",
                "敌踪已转成斗法准备入口，建议先检查补给和撤退代价。"
        );
        return new ActionOutcome(messages, "", "BATTLE", "", "", "/battle?npc=" + npcTemplateId);
    }

    private ActionOutcome breakArrayOutcome(WorldTile tile) {
        String location = specialLocationName(tile.getSpecialLocationType());
        String target = location.isBlank() ? terrainName(tile.getTerrainType()) + "阵纹" : location;
        List<String> messages = List.of(
                "你推演" + target + "的灵力流向，找到了可避开正面冲突的入口。",
                "破阵结果已记录，可继续进入秘境、事件链或地点入口。"
        );
        return new ActionOutcome(messages, JsonText.of("exp", 14L + tile.getRiskLevel() * 2L), "EXPLORE", "破阵发现", "有修士在" + terrainName(tile.getTerrainType()) + "破解了" + target + "。", locationRouteTarget(tile));
    }

    private ActionOutcome identifyHerbOutcome(WorldTile tile) {
        List<String> resourceTags = parseTags(tile.getResourceTagsJson());
        String herb = resourceTags.stream()
                .filter(tag -> tag.contains("草") || tag.contains("药") || tag.contains("木"))
                .findFirst()
                .orElse(resourceTags.isEmpty() ? "灵草" : resourceTags.get(0));
        List<String> messages = List.of(
                "你辨清了" + herb + "的药性和采摘时机。",
                "药性情报可用于炼丹准备、坊市求购和宗门灵田记录。"
        );
        return new ActionOutcome(messages, JsonText.of("exp", 9L + tile.getSpiritDensity() / 12L), "EXPLORE", "", "", "/market");
    }

    private ActionOutcome negotiateOutcome(WorldTile tile) {
        String location = specialLocationName(tile.getSpecialLocationType());
        String target = location.isBlank() ? "过路修士" : location;
        List<String> messages = List.of(
                "你与" + target + "周旋，换到了一条交易或委托线索。",
                "交涉结果已指向坊市，后续可扩展为护送、议价或揭穿假货事件链。"
        );
        return new ActionOutcome(messages, JsonText.of("exp", 7L + Math.max(0, tile.getSpiritDensity() / 20L)), "EXPLORE", "", "", "/market");
    }

    private ActionOutcome challengeOutcome(WorldTile tile) {
        List<String> encounterTags = parseTags(tile.getEncounterTagsJson());
        String enemy = encounterTags.isEmpty() ? "拦路敌人" : encounterTags.get(0);
        Long npcTemplateId = npcTemplateIdForTile(tile);
        List<String> messages = List.of(
                "你锁定了" + enemy + "的活动范围。",
                "已为你标记战斗目标，进入斗法页后会直接遭遇对应敌人。"
        );
        String title = tile.getRiskLevel() >= 5 ? "高危地块出现敌踪" : "";
        String summary = title.isBlank() ? "" : "有修士在" + terrainName(tile.getTerrainType()) + "锁定了" + enemy + "。";
        return new ActionOutcome(messages, "", "BATTLE", title, summary, "/battle?npc=" + npcTemplateId);
    }

    private ActionOutcome campOutcome(WorldTile tile) {
        List<String> messages = List.of("你在" + terrainName(tile.getTerrainType()) + "扎营整备，补齐地图标记并记录补给缺口。");
        return new ActionOutcome(messages, JsonText.of("exp", Math.max(3, tile.getSpiritDensity() / 15)), "EXPLORE", "", "", "");
    }

    private ActionOutcome registerOutcome(WorldTile tile) {
        List<String> parts = new ArrayList<>();
        List<String> resourceTags = parseTags(tile.getResourceTagsJson());
        List<String> encounterTags = parseTags(tile.getEncounterTagsJson());
        if (!resourceTags.isEmpty()) {
            parts.add("资源：" + String.join("、", resourceTags));
        }
        if (!encounterTags.isEmpty()) {
            parts.add("敌踪：" + String.join("、", encounterTags));
        }
        if (tile.getSpecialLocationType() != null && !tile.getSpecialLocationType().isBlank()) {
            parts.add("地点：" + specialLocationName(tile.getSpecialLocationType()));
        }
        List<String> messages = List.of(
                "你把" + terrainName(tile.getTerrainType()) + "的发现整理成可共享记录。",
                parts.isEmpty() ? "暂无明确发现，记录仅作为地点复盘。" : "登记内容：" + String.join("；", parts) + "。"
        );
        return new ActionOutcome(messages, "", "EXPLORE", "", "", "/sect");
    }

    private ActionOutcome enterLocationOutcome(WorldTile tile) {
        String location = specialLocationName(tile.getSpecialLocationType());
        List<String> messages = List.of("你进入" + location + "外围，记录了可供秘境、副业或城镇功能继续接入的入口。");
        String title = "进入" + location;
        String summary = "有修士抵达" + terrainName(tile.getTerrainType()) + "中的" + location + "。";
        return new ActionOutcome(messages, JsonText.of("exp", 12L + tile.getRiskLevel() * 3L), "EXPLORE", title, summary, locationRouteTarget(tile));
    }

    private String repeatedActionMessage(String actionCode) {
        return "今日已在此地执行过" + actionName(actionCode) + "，地点日志保留结果，明日可再次获取收益。";
    }

    private String actionDetailJson(WorldTile tile, String actionCode, ActionOutcome outcome) {
        try {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("tileId", String.valueOf(tile.getId()));
            detail.put("x", tile.getX());
            detail.put("y", tile.getY());
            detail.put("terrain", tile.getTerrainType());
            detail.put("action", actionCode);
            detail.put("actionName", actionName(actionCode));
            detail.put("riskLevel", tile.getRiskLevel());
            detail.put("specialLocation", tile.getSpecialLocationType());
            detail.put("routeTarget", outcome.routeTarget());
            detail.put("messages", outcome.messages());
            return objectMapper.writeValueAsString(detail);
        } catch (Exception exception) {
            throw new BusinessException("地块行动记录生成失败", "WORLD_ACTION_DETAIL_INVALID");
        }
    }

    private GameResultCardResponse resultCard(WorldTile tile, String actionCode, ActionOutcome outcome) {
        String resultType = switch (actionCode) {
            case "SCOUT" -> "ENCOUNTER";
            case "GATHER" -> "RESOURCE";
            case "SEARCH" -> "CLUE";
            case "TRACK" -> "ENCOUNTER";
            case "BREAK_ARRAY" -> "SECRET_REALM";
            case "IDENTIFY_HERB" -> "RESOURCE";
            case "NEGOTIATE" -> "MARKET_SIGNAL";
            case "CHALLENGE" -> "ENCOUNTER";
            case "CAMP" -> "WOUND";
            case "REGISTER" -> "SECT_PROGRESS";
            case "ENTER_LOCATION" -> "SECRET_REALM";
            default -> "NOTHING";
        };
        String title = switch (actionCode) {
            case "SCOUT" -> "侦查结果";
            case "GATHER" -> "采集结果";
            case "SEARCH" -> "搜索结果";
            case "TRACK" -> "追踪结果";
            case "BREAK_ARRAY" -> "破阵结果";
            case "IDENTIFY_HERB" -> "辨药结果";
            case "NEGOTIATE" -> "交涉结果";
            case "CHALLENGE" -> "战斗准备";
            case "CAMP" -> "扎营记录";
            case "REGISTER" -> "登记结果";
            case "ENTER_LOCATION" -> "地点入口";
            default -> "行动结果";
        };
        String summary = String.join("；", outcome.messages());
        List<String> highlights = new ArrayList<>(outcome.messages());
        List<String> nextRoutes = followUpRoutes(tile, actionCode, outcome.routeTarget());
        Map<String, Object> effects = new LinkedHashMap<>();
        effects.put("tileId", tile.getId());
        effects.put("actionCode", actionCode);
        effects.put("riskLevel", tile.getRiskLevel());
        effects.put("terrainType", tile.getTerrainType());
        effects.put("routeTarget", outcome.routeTarget());
        effects.put("rewardJson", outcome.rewardJson());
        effects.put("messages", outcome.messages());
        return new GameResultCardResponse(
                resultType,
                resultTypeName(resultType),
                title,
                summary,
                "WORLD_TILE",
                String.valueOf(tile.getId()),
                terrainName(tile.getTerrainType()) + " (" + tile.getX() + "," + tile.getY() + ")",
                outcome.routeTarget(),
                highlights,
                linkedSystems(tile, actionCode),
                nextRoutes,
                effects,
                "WORLD_TILE:" + tile.getId() + ":" + actionCode
        );
    }

    private String resultTypeName(String resultType) {
        return switch (resultType == null ? "" : resultType) {
            case "RESOURCE" -> "资源结果";
            case "CLUE" -> "线索结果";
            case "ENCOUNTER" -> "遭遇结果";
            case "SECRET_REALM" -> "秘境结果";
            case "SECT_PROGRESS" -> "宗门结果";
            case "MARKET_SIGNAL" -> "行情结果";
            case "WOUND" -> "伤势结果";
            default -> "普通结果";
        };
    }

    private void recordIntelIfAny(Long playerId, WorldTile tile, String actionCode, ActionOutcome outcome) {
        String terrain = terrainName(tile.getTerrainType());
        String tileName = terrain + " (" + tile.getX() + "," + tile.getY() + ")";
        List<String> resourceTags = parseTags(tile.getResourceTagsJson());
        List<String> encounterTags = parseTags(tile.getEncounterTagsJson());
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("tileId", tile.getId());
        content.put("tileName", tileName);
        content.put("terrainName", terrain);
        content.put("riskLevel", tile.getRiskLevel());
        content.put("summary", String.join("；", outcome.messages()));
        content.put("routeTarget", outcome.routeTarget());

        if (("SCOUT".equals(actionCode) || "TRACK".equals(actionCode)) && !encounterTags.isEmpty()) {
            content.put("encounters", String.join("、", encounterTags));
            content.put("npcTemplateId", npcTemplateIdForTile(tile));
            playerIntelService.record(
                    playerId,
                    "ENCOUNTER",
                    "WORLD_TILE",
                    tile.getId() + ":" + actionCode,
                    "发现敌踪：" + encounterTags.get(0),
                    content,
                    outcome.routeTarget(),
                    LocalDateTime.now().plusDays(3)
            );
            return;
        }
        if (("GATHER".equals(actionCode) || "IDENTIFY_HERB".equals(actionCode) || "REGISTER".equals(actionCode)) && !resourceTags.isEmpty()) {
            content.put("resources", String.join("、", resourceTags));
            playerIntelService.record(
                    playerId,
                    "IDENTIFY_HERB".equals(actionCode) ? "PROFESSION" : "RESOURCE",
                    "WORLD_TILE",
                    tile.getId() + ":" + actionCode,
                    "IDENTIFY_HERB".equals(actionCode) ? "辨明药性：" + resourceTags.get(0) : "发现资源：" + resourceTags.get(0),
                    content,
                    "IDENTIFY_HERB".equals(actionCode) ? "/market" : "/world",
                    LocalDateTime.now().plusDays(3)
            );
            return;
        }
        if (("SEARCH".equals(actionCode) || "BREAK_ARRAY".equals(actionCode) || "NEGOTIATE".equals(actionCode) || "ENTER_LOCATION".equals(actionCode)) && tile.getSpecialLocationType() != null && !tile.getSpecialLocationType().isBlank()) {
            String location = specialLocationName(tile.getSpecialLocationType());
            content.put("specialLocation", location);
            playerIntelService.record(
                    playerId,
                    "NEGOTIATE".equals(actionCode) ? "MARKET" : isSecretLocation(tile.getSpecialLocationType()) ? "SECRET_REALM" : "CLUE",
                    "WORLD_TILE",
                    tile.getId() + ":" + actionCode,
                    "NEGOTIATE".equals(actionCode) ? "交涉线索：" + location : "发现地点：" + location,
                    content,
                    "NEGOTIATE".equals(actionCode) ? "/market" : locationRouteTarget(tile).isBlank() ? "/world" : locationRouteTarget(tile),
                    LocalDateTime.now().plusDays(3)
            );
        }
    }

    private boolean isSecretLocation(String specialLocationType) {
        return switch (specialLocationType == null ? "" : specialLocationType) {
            case "SECRET_REALM", "HERB_FIELD", "RUINS", "MINE" -> true;
            default -> false;
        };
    }

    private List<String> appendMessages(List<String> messages, List<String> append) {
        List<String> next = new ArrayList<>(messages);
        next.addAll(append);
        return next;
    }

    private String actionName(String actionCode) {
        return switch (actionCode) {
            case "SCOUT" -> "侦查";
            case "GATHER" -> "采集";
            case "SEARCH" -> "搜索";
            case "TRACK" -> "追踪";
            case "BREAK_ARRAY" -> "破阵";
            case "IDENTIFY_HERB" -> "辨药";
            case "NEGOTIATE" -> "交涉";
            case "CHALLENGE" -> "挑战";
            case "CAMP" -> "扎营";
            case "REGISTER" -> "登记";
            case "ENTER_LOCATION" -> "进入地点";
            default -> "行动";
        };
    }

    private Long npcTemplateIdForTile(WorldTile tile) {
        if ("ruins".equals(tile.getTerrainType()) || "RUINS".equals(tile.getSpecialLocationType())) {
            return 3005L;
        }
        if ("mountain".equals(tile.getTerrainType())) {
            return 3004L;
        }
        if ("forest".equals(tile.getTerrainType()) || "HERB_FIELD".equals(tile.getSpecialLocationType())) {
            return tile.getRiskLevel() >= 4 ? 3002L : 3001L;
        }
        if ("wasteland".equals(tile.getTerrainType()) || tile.getRiskLevel() >= 5) {
            return 3003L;
        }
        return 3001L;
    }

    private String locationRouteTarget(WorldTile tile) {
        return switch (tile.getSpecialLocationType() == null ? "" : tile.getSpecialLocationType()) {
            case "TOWN" -> "/market";
            case "FERRY" -> "/market";
            case "MINE", "HERB_FIELD", "SECRET_REALM", "RUINS" -> "/secret-realm";
            default -> "";
        };
    }

    private void ensureWorldGenerated() {
        Long count = worldTileMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        List<MapRegion> regions = mapRegionMapper.selectList(null).stream()
                .filter(region -> !"CONTINENT".equals(region.getHierarchyType()))
                .sorted(Comparator.comparing(MapRegion::getRiskLevel).thenComparing(MapRegion::getId))
                .toList();
        if (regions.isEmpty()) {
            throw new BusinessException("地图区域未配置", "WORLD_REGION_MISSING");
        }
        LocalDateTime now = LocalDateTime.now();
        for (int y = 0; y < WORLD_HEIGHT; y++) {
            for (int x = 0; x < WORLD_WIDTH; x++) {
                TerrainProfile terrain = terrainAt(x, y);
                MapRegion region = regionForTile(regions, x, y, terrain);
                WorldTile tile = new WorldTile();
                tile.setId(IdWorker.getId());
                tile.setX(x);
                tile.setY(y);
                tile.setRegionId(region.getId());
                tile.setTerrainType(terrain.type());
                tile.setSpiritDensity(Math.max(10, Math.min(100, terrain.baseSpiritDensity() + ((x * 7 + y * 11) % 19) - 9)));
                tile.setRiskLevel(Math.max(1, Math.min(9, region.getRiskLevel() + terrain.riskOffset())));
                tile.setControllingSectId(null);
                tile.setDiscoveredByPlayerId(null);
                tile.setSpecialLocationType(specialLocationAt(x, y, terrain.type()));
                tile.setSpecialLocationCode(tile.getSpecialLocationType() == null ? "" : tile.getSpecialLocationType() + "_" + x + "_" + y);
                tile.setResourceTagsJson(writeTags(resourceTags(terrain.type(), x, y)));
                tile.setEncounterTagsJson(writeTags(encounterTags(terrain.type(), tile.getRiskLevel(), x, y)));
                tile.setGeneratedAt(now);
                tile.setCreatedAt(now);
                tile.setUpdatedAt(now);
                worldTileMapper.insert(tile);
            }
        }
    }

    private PlayerPosition ensurePlayerPosition(Long playerId) {
        PlayerPosition existing = playerPositionMapper.selectById(playerId);
        if (existing != null) {
            return existing;
        }
        WorldTile spawn = tileAt(10, 10)
                .or(() -> worldTileMapper.selectList(null).stream()
                        .filter(tile -> tile.getRiskLevel() <= 3)
                        .min(Comparator.comparing(WorldTile::getRiskLevel).thenComparing(WorldTile::getId)))
                .orElseThrow(() -> new BusinessException("出生地尚未生成", "WORLD_SPAWN_MISSING"));
        LocalDateTime now = LocalDateTime.now();
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(playerId);
        position.setTileId(spawn.getId());
        position.setLastMovedAt(now);
        position.setCreatedAt(now);
        position.setUpdatedAt(now);
        playerPositionMapper.insert(position);
        markDiscovered(spawn, playerId);
        Player player = playerMapper.selectById(playerId);
        if (player != null) {
            player.setCurrentRegionId(spawn.getRegionId());
            playerMapper.updateById(player);
        }
        return position;
    }

    private MapNode ensurePlayerNodePosition(Long playerId, PlayerPosition position) {
        MapNode current = position.getCurrentNodeId() == null ? null : mapNodeMapper.selectById(position.getCurrentNodeId());
        if (current == null) {
            current = defaultNodeForPosition(position)
                    .orElseThrow(() -> new BusinessException("世界地标尚未配置", "MAP_NODE_MISSING"));
            position.setCurrentNodeId(current.getId());
            playerPositionMapper.updateById(position);
        }
        playerNodeDiscoveryMapper.upsertDiscovery(playerId, current.getId(), "EXPLORED", 1, "POSITION");
        return current;
    }

    private Optional<String> settleCompletedTravel(Long playerId, PlayerPosition position) {
        if (position.getDestinationNodeId() == null || position.getTravelArriveAt() == null) {
            return Optional.empty();
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(position.getTravelArriveAt())) {
            return Optional.empty();
        }
        MapNode destination = requireNode(position.getDestinationNodeId());
        WorldTile destinationTile = position.getDestinationTileId() == null
                ? anchorTileForNode(destination).orElseGet(() -> requireTile(position.getTileId()))
                : requireTile(position.getDestinationTileId());
        completeTravel(playerId, position, destination, destinationTile, now);
        return Optional.of("你抵达" + destination.getName() + "，此地灵机与地图记录已更新。");
    }

    private void completeTravel(Long playerId, PlayerPosition position, MapNode destination, WorldTile destinationTile, LocalDateTime now) {
        position.setCurrentNodeId(destination.getId());
        position.setTileId(destinationTile.getId());
        position.setDestinationNodeId(null);
        position.setDestinationTileId(null);
        position.setTravelStartedAt(null);
        position.setTravelArriveAt(null);
        position.setLastMovedAt(now);
        position.setUpdatedAt(now);
        playerPositionMapper.updateById(position);
        Player player = playerMapper.selectById(playerId);
        if (player != null) {
            player.setCurrentRegionId(destination.getRegionId());
            playerMapper.updateById(player);
        }
        playerNodeDiscoveryMapper.upsertDiscovery(playerId, destination.getId(), "EXPLORED", 1, "TRAVEL");
        revealAround(playerId, destinationTile.getId());
        markDiscovered(destinationTile, playerId);
    }

    private void ensureNotTraveling(PlayerPosition position) {
        TravelStatus status = travelStatus(position);
        if (status.traveling()) {
            throw new BusinessException("正在赶往" + status.destinationName() + "，尚余 " + status.remainingSeconds() + " 秒", "MAP_NODE_TRAVEL_IN_PROGRESS");
        }
    }

    private TravelStatus travelStatus(PlayerPosition position) {
        if (position.getDestinationNodeId() == null || position.getTravelArriveAt() == null) {
            return TravelStatus.none();
        }
        MapNode destination = mapNodeMapper.selectById(position.getDestinationNodeId());
        String destinationName = destination == null ? "目标地标" : destination.getName();
        LocalDateTime now = LocalDateTime.now();
        long millis = Duration.between(now, position.getTravelArriveAt()).toMillis();
        int remainingSeconds = Math.max(0, (int) Math.ceil(millis / 1000.0));
        return new TravelStatus(
                remainingSeconds > 0,
                position.getDestinationNodeId(),
                destinationName,
                RESPONSE_TIME_FORMATTER.format(position.getTravelArriveAt()),
                remainingSeconds
        );
    }

    private Optional<MapNode> defaultNodeForPosition(PlayerPosition position) {
        WorldTile tile = requireTile(position.getTileId());
        List<MapNode> nodes = mapNodeMapper.selectList(new LambdaQueryWrapper<MapNode>()
                .eq(MapNode::getEnabled, 1)
                .orderByAsc(MapNode::getSortOrder)
                .orderByAsc(MapNode::getId));
        Optional<MapNode> byRegion = nodes.stream()
                .filter(node -> node.getRegionId() != null && node.getRegionId().equals(tile.getRegionId()))
                .findFirst();
        if (byRegion.isPresent()) {
            return byRegion;
        }
        return nodes.stream().findFirst();
    }

    private MapNode requireNode(Long nodeId) {
        if (nodeId == null) {
            throw new BusinessException("缺少目标地标", "MAP_NODE_REQUIRED");
        }
        MapNode node = mapNodeMapper.selectById(nodeId);
        if (node == null || !Integer.valueOf(1).equals(node.getEnabled())) {
            throw new BusinessException("世界地标不存在", "MAP_NODE_NOT_FOUND");
        }
        return node;
    }

    private Optional<MapRoute> routeBetween(Long fromNodeId, Long toNodeId) {
        return Optional.ofNullable(mapRouteMapper.selectOne(new LambdaQueryWrapper<MapRoute>()
                .eq(MapRoute::getFromNodeId, fromNodeId)
                .eq(MapRoute::getToNodeId, toNodeId)
                .eq(MapRoute::getEnabled, 1)
                .last("LIMIT 1")));
    }

    private List<MapRoute> enabledRoutesFrom(Long nodeId) {
        return mapRouteMapper.selectList(new LambdaQueryWrapper<MapRoute>()
                .eq(MapRoute::getFromNodeId, nodeId)
                .eq(MapRoute::getEnabled, 1));
    }

    private boolean nodeMapEnabled() {
        Long count = mapNodeMapper.selectCount(new LambdaQueryWrapper<MapNode>()
                .eq(MapNode::getEnabled, 1));
        return count != null && count > 0;
    }

    private Map<Long, PlayerNodeDiscovery> nodeDiscoveryByNode(Long playerId) {
        Map<Long, PlayerNodeDiscovery> result = new HashMap<>();
        for (PlayerNodeDiscovery discovery : playerNodeDiscoveryMapper.selectList(new LambdaQueryWrapper<PlayerNodeDiscovery>()
                .eq(PlayerNodeDiscovery::getPlayerId, playerId))) {
            result.put(discovery.getNodeId(), discovery);
        }
        return result;
    }

    private Optional<WorldTile> anchorTileForNode(MapNode node) {
        if (node.getAnchorTileId() != null) {
            WorldTile tile = worldTileMapper.selectById(node.getAnchorTileId());
            if (tile != null) {
                return Optional.of(tile);
            }
        }
        List<WorldTile> candidates = worldTileMapper.selectList(new LambdaQueryWrapper<WorldTile>()
                .eq(WorldTile::getRegionId, node.getRegionId()));
        return candidates.stream()
                .filter(tile -> nodeMatchesTile(node, tile))
                .min(Comparator.comparing(WorldTile::getRiskLevel).thenComparing(WorldTile::getId))
                .or(() -> candidates.stream().min(Comparator.comparing(WorldTile::getRiskLevel).thenComparing(WorldTile::getId)));
    }

    private boolean nodeMatchesTile(MapNode node, WorldTile tile) {
        String type = node.getNodeType() == null ? "" : node.getNodeType();
        String location = tile.getSpecialLocationType() == null ? "" : tile.getSpecialLocationType();
        return switch (type) {
            case "MARKET" -> "TOWN".equals(location) || "plain".equals(tile.getTerrainType());
            case "FERRY" -> "water".equals(tile.getTerrainType()) || parseTags(tile.getResourceTagsJson()).stream().anyMatch(tag -> tag.contains("水") || tag.contains("贝"));
            case "HERB_FIELD" -> "HERB_FIELD".equals(location) || parseTags(tile.getResourceTagsJson()).stream().anyMatch(tag -> tag.contains("草"));
            case "FOREST" -> "forest".equals(tile.getTerrainType());
            case "MINE" -> "MINE".equals(location) || "mountain".equals(tile.getTerrainType()) || parseTags(tile.getResourceTagsJson()).stream().anyMatch(tag -> tag.contains("矿"));
            case "WASTELAND" -> "wasteland".equals(tile.getTerrainType());
            case "RUINS" -> "RUINS".equals(location) || "ruins".equals(tile.getTerrainType());
            case "CAVE" -> "plain".equals(tile.getTerrainType());
            default -> true;
        };
    }

    private String departureMessage(MapNode currentNode, MapNode targetNode, MapRoute route, LocalDateTime arriveAt) {
        List<String> parts = travelMessageParts(route);
        parts.add("预计 " + RESPONSE_TIME_FORMATTER.format(arriveAt) + " 抵达");
        return "你自" + currentNode.getName() + "启程前往" + targetNode.getName() + "（" + String.join("，", parts) + "）。";
    }

    private String arrivalMessage(MapNode currentNode, MapNode targetNode, MapRoute route) {
        List<String> parts = travelMessageParts(route);
        String suffix = parts.isEmpty() ? "" : "（" + String.join("，", parts) + "）";
        return "你自" + currentNode.getName() + "御气而行，抵达" + targetNode.getName() + suffix + "。";
    }

    private List<String> travelMessageParts(MapRoute route) {
        List<String> parts = new ArrayList<>();
        if (route.getTravelSeconds() != null && route.getTravelSeconds() > 0) {
            parts.add("路程约 " + route.getTravelSeconds() + " 秒");
        }
        if (route.getSpiritStoneCost() != null && route.getSpiritStoneCost() > 0) {
            parts.add("消耗灵石 " + route.getSpiritStoneCost());
        }
        return parts;
    }

    private void revealAround(Long playerId, Long centerTileId) {
        WorldTile center = requireTile(centerTileId);
        Map<Long, PlayerWorldTile> existing = new HashMap<>();
        for (PlayerWorldTile row : playerWorldTileMapper.selectList(new LambdaQueryWrapper<PlayerWorldTile>().eq(PlayerWorldTile::getPlayerId, playerId))) {
            existing.put(row.getTileId(), row);
        }
        LocalDateTime now = LocalDateTime.now();
        for (WorldTile tile : worldTileMapper.selectList(null)) {
            int distance = Math.max(Math.abs(tile.getX() - center.getX()), Math.abs(tile.getY() - center.getY()));
            if (distance > VIEW_RADIUS) {
                continue;
            }
            String fogLevel = distance <= 1 ? "EXPLORED" : "OBSERVED";
            PlayerWorldTile row = existing.get(tile.getId());
            if (row == null) {
                row = new PlayerWorldTile();
                row.setId(IdWorker.getId());
                row.setPlayerId(playerId);
                row.setTileId(tile.getId());
                row.setFogLevel(fogLevel);
                row.setFirstDiscoveredAt(now);
                row.setFullyExploredAt("EXPLORED".equals(fogLevel) ? now : null);
                row.setCreatedAt(now);
                row.setUpdatedAt(now);
                playerWorldTileMapper.insert(row);
            } else if (fogRank(fogLevel) > fogRank(row.getFogLevel())) {
                row.setFogLevel(fogLevel);
                if ("EXPLORED".equals(fogLevel) && row.getFullyExploredAt() == null) {
                    row.setFullyExploredAt(now);
                }
                row.setUpdatedAt(now);
                playerWorldTileMapper.updateById(row);
            }
            if ("EXPLORED".equals(fogLevel)) {
                markDiscovered(tile, playerId);
            }
        }
    }

    private void markDiscovered(WorldTile tile, Long playerId) {
        if (tile.getDiscoveredByPlayerId() != null) {
            return;
        }
        tile.setDiscoveredByPlayerId(playerId);
        tile.setUpdatedAt(LocalDateTime.now());
        worldTileMapper.updateById(tile);
        if (tile.getSpecialLocationType() != null && !tile.getSpecialLocationType().isBlank()) {
            worldService.recordChronicle(
                    playerId,
                    "WORLD_DISCOVERY",
                    "发现" + specialLocationName(tile.getSpecialLocationType()),
                    "有修士在" + terrainName(tile.getTerrainType()) + "中发现了" + specialLocationName(tile.getSpecialLocationType()) + "。",
                    JsonText.of("tileId", String.valueOf(tile.getId()), "x", tile.getX(), "y", tile.getY())
            );
        }
    }

    private Optional<WorldTile> tileAt(int x, int y) {
        return Optional.ofNullable(worldTileMapper.selectOne(new LambdaQueryWrapper<WorldTile>()
                .eq(WorldTile::getX, x)
                .eq(WorldTile::getY, y)
                .last("LIMIT 1")));
    }

    private WorldTile requireTile(Long tileId) {
        WorldTile tile = worldTileMapper.selectById(tileId);
        if (tile == null) {
            throw new BusinessException("世界地块不存在", "WORLD_TILE_NOT_FOUND");
        }
        return tile;
    }

    private Map<Long, MapRegion> regionsById() {
        Map<Long, MapRegion> regions = new LinkedHashMap<>();
        for (MapRegion region : mapRegionMapper.selectList(null)) {
            regions.put(region.getId(), region);
        }
        return regions;
    }

    private int[] directionDelta(String direction) {
        String value = direction == null ? "" : direction.trim().toUpperCase();
        return switch (value) {
            case "NORTH", "UP" -> new int[]{0, -1};
            case "SOUTH", "DOWN" -> new int[]{0, 1};
            case "WEST", "LEFT" -> new int[]{-1, 0};
            case "EAST", "RIGHT" -> new int[]{1, 0};
            default -> throw new BusinessException("未知移动方向", "WORLD_DIRECTION_UNKNOWN");
        };
    }

    private MapRegion regionForTile(List<MapRegion> regions, int x, int y, TerrainProfile terrain) {
        if ("plain".equals(terrain.type()) || "town".equals(terrain.type())) {
            return regions.get(0);
        }
        int index = Math.floorMod(x / 4 + y / 4 + terrain.type().hashCode(), regions.size());
        return regions.get(index);
    }

    private TerrainProfile terrainAt(int x, int y) {
        if ((x == 10 && y == 10) || (x >= 9 && x <= 11 && y >= 9 && y <= 11 && (x + y) % 2 == 0)) {
            return new TerrainProfile("plain", 52, -1);
        }
        int value = Math.floorMod(x * 31 + y * 17 + x * y, 100);
        if (value < 18) {
            return new TerrainProfile("forest", 68, 0);
        }
        if (value < 34) {
            return new TerrainProfile("mountain", 76, 1);
        }
        if (value < 49) {
            return new TerrainProfile("water", 62, 0);
        }
        if (value < 61) {
            return new TerrainProfile("wasteland", 44, 2);
        }
        if (value < 68) {
            return new TerrainProfile("ruins", 70, 2);
        }
        return new TerrainProfile("plain", 50, -1);
    }

    private String specialLocationAt(int x, int y, String terrain) {
        if (x == 10 && y == 10) {
            return "TOWN";
        }
        if ((x + y * 3) % 37 == 0) {
            return "SECRET_REALM";
        }
        if ("mountain".equals(terrain) && (x * 5 + y) % 29 == 0) {
            return "MINE";
        }
        if ("water".equals(terrain) && (x * 7 + y * 5) % 31 == 0) {
            return "FERRY";
        }
        if ("forest".equals(terrain) && (x + y * 7) % 31 == 0) {
            return "HERB_FIELD";
        }
        if ("ruins".equals(terrain) && (x * 11 + y) % 23 == 0) {
            return "RUINS";
        }
        return "";
    }

    private List<String> resourceTags(String terrain, int x, int y) {
        List<String> tags = new ArrayList<>();
        switch (terrain) {
            case "forest" -> tags.addAll(List.of("灵草", "木系材料"));
            case "mountain" -> tags.addAll(List.of("矿石", "炼器材料"));
            case "water" -> tags.addAll(List.of("水系材料", "灵贝"));
            case "wasteland" -> tags.addAll(List.of("火系材料", "兽骨"));
            case "ruins" -> tags.addAll(List.of("残页", "古旧器胚", "丹纹余痕"));
            default -> tags.add("杂项材料");
        }
        if ((x + y) % 5 == 0) {
            tags.add("稀有线索");
        }
        if ("water".equals(terrain) && (x * 7 + y * 5) % 31 == 0) {
            tags.add("行商线索");
        }
        return tags;
    }

    private List<String> encounterTags(String terrain, int riskLevel, int x, int y) {
        List<String> tags = new ArrayList<>();
        if (riskLevel <= 2 && (x + y) % 3 != 0) {
            return tags;
        }
        switch (terrain) {
            case "forest" -> tags.add("山林妖兽");
            case "mountain" -> tags.add("矿脉守卫");
            case "water" -> tags.add("水泽精怪");
            case "wasteland" -> tags.add("荒原凶兽");
            case "ruins" -> tags.add("遗迹残影");
            default -> tags.add("拦路散修");
        }
        if (riskLevel >= 5) {
            tags.add("精英敌人");
        }
        return tags;
    }

    private List<String> parseTags(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, STRING_LIST_TYPE);
        } catch (Exception exception) {
            return List.of();
        }
    }

    private String writeTags(List<String> tags) {
        try {
            return objectMapper.writeValueAsString(tags);
        } catch (Exception exception) {
            throw new BusinessException("世界地块标签生成失败", "WORLD_TAGS_INVALID");
        }
    }

    private int fogRank(String fogLevel) {
        return switch (fogLevel == null ? "" : fogLevel) {
            case "EXPLORED" -> 2;
            case "OBSERVED" -> 1;
            default -> 0;
        };
    }

    private String riskLabel(int riskLevel) {
        if (riskLevel >= 6) {
            return "高风险";
        }
        if (riskLevel >= 3) {
            return "有风险";
        }
        return "低风险";
    }

    private int realmIndex(String realm) {
        return switch (realm == null ? "" : realm) {
            case "FOUNDATION" -> 1;
            case "GOLDEN_CORE" -> 2;
            case "NASCHANT_SOUL" -> 3;
            default -> 0;
        };
    }

    private String realmName(String realm) {
        return switch (realm == null ? "" : realm) {
            case "FOUNDATION" -> "筑基";
            case "GOLDEN_CORE" -> "金丹";
            case "NASCHANT_SOUL" -> "元婴";
            default -> "练气";
        };
    }

    private String terrainName(String terrain) {
        return switch (terrain == null ? "" : terrain) {
            case "forest" -> "青木林";
            case "mountain" -> "金锋山";
            case "water" -> "碧水泽";
            case "wasteland" -> "炎荒地";
            case "ruins" -> "古遗迹";
            case "plain" -> "厚土原";
            default -> "未知地形";
        };
    }

    private String specialLocationName(String type) {
        return switch (type == null ? "" : type) {
            case "TOWN" -> "修士集镇";
            case "SECRET_REALM" -> "秘境入口";
            case "FERRY" -> "清溪渡口";
            case "MINE" -> "灵矿脉";
            case "HERB_FIELD" -> "灵草圃";
            case "RUINS" -> "古修遗迹";
            default -> "";
        };
    }

    private String tagName(String tag) {
        return tag == null ? "" : tag;
    }

    private String routeHint(WorldTile tile) {
        return switch (tile.getTerrainType()) {
            case "forest" -> "丹修辨药更稳";
            case "mountain" -> "器修采矿更利";
            case "water" -> "法修水行更顺";
            case "wasteland" -> "体修硬闯损耗更低";
            case "ruins" -> "剑修破障更快";
            default -> "按当前状态行动";
        };
    }

    private record TerrainProfile(String type, int baseSpiritDensity, int riskOffset) {
    }

    private record GatherReward(String itemCode, String itemName, int quantity) {
    }

    private record IntentActionSelection(String actionCode, String message) {
    }

    private record ActionOutcome(
            List<String> messages,
            String rewardJson,
            String goalActionType,
            String chronicleTitle,
            String chronicleSummary,
            String routeTarget
    ) {
        private ActionOutcome withMessages(List<String> nextMessages) {
            return new ActionOutcome(nextMessages, rewardJson, goalActionType, chronicleTitle, chronicleSummary, routeTarget);
        }
    }

    private record TravelStatus(
            boolean traveling,
            Long destinationNodeId,
            String destinationName,
            String arriveAt,
            int remainingSeconds
    ) {
        private static TravelStatus none() {
            return new TravelStatus(false, null, "", "", 0);
        }
    }
}
