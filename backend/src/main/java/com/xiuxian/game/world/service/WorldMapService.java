package com.xiuxian.game.world.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.drop.entity.DropRule;
import com.xiuxian.game.drop.entity.DropRuleItem;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.exploration.service.ExplorationAttemptService;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.material.service.AuxiliaryMaterialRewardService;
import com.xiuxian.game.material.service.MaterialCapResult;
import com.xiuxian.game.material.service.MaterialCapService;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.sky.service.SkyPhenomenonEffect;
import com.xiuxian.game.sky.service.SkyPhenomenonService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.dto.GameResultCardResponse;
import com.xiuxian.game.progression.entity.PlayerActionLog;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sect.service.SectResourcePointService;
import com.xiuxian.game.world.dto.MapNodeResponse;
import com.xiuxian.game.world.dto.NodeDropChannelResponse;
import com.xiuxian.game.world.dto.NodeDropResponse;
import com.xiuxian.game.world.dto.NodeWorldMapResponse;
import com.xiuxian.game.world.dto.NodeActionResponse;
import com.xiuxian.game.world.dto.NodeDelveResponse;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.service.delve.DelveArchetype;
import com.xiuxian.game.world.service.delve.DelveArchetypeRegistry;
import com.xiuxian.game.world.service.delve.DelveContext;
import com.xiuxian.game.world.service.delve.DelveDrop;
import com.xiuxian.game.world.service.delve.DelveModifier;
import com.xiuxian.game.world.service.delve.DelveStepResult;
import com.xiuxian.game.world.service.delve.SteadyArchetype;
import com.xiuxian.game.world.entity.MapNodeNpcEncounter;
import com.xiuxian.game.world.entity.MapRoute;
import com.xiuxian.game.world.entity.DelveEventTemplate;
import com.xiuxian.game.world.entity.PlayerNodeDelve;
import com.xiuxian.game.world.entity.PlayerDelveMilestone;
import com.xiuxian.game.world.entity.PlayerNodeDiscovery;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.PlayerTeleportLog;
import com.xiuxian.game.world.dto.DelveEventChoiceResponse;
import com.xiuxian.game.world.dto.DelvePendingEventResponse;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapNodeResourceTagMapper;
import com.xiuxian.game.world.mapper.MapNodeEncounterTagMapper;
import com.xiuxian.game.world.mapper.MapNodeNpcEncounterMapper;
import com.xiuxian.game.world.mapper.MapRouteMapper;
import com.xiuxian.game.world.mapper.DelveEventTemplateMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDelveMapper;
import com.xiuxian.game.world.mapper.PlayerDelveMilestoneMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDiscoveryMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.PlayerTeleportLogMapper;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorldMapService {
    private static final DateTimeFormatter RESPONSE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };
    private final MapNodeMapper mapNodeMapper;
    private final MapNodeResourceTagMapper mapNodeResourceTagMapper;
    private final MapNodeEncounterTagMapper mapNodeEncounterTagMapper;
    private final MapNodeGatherDropProvider mapNodeGatherDropProvider;
    private final MapRouteMapper mapRouteMapper;
    private final PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper;
    private final PlayerNodeDelveMapper playerNodeDelveMapper;
    private final DelveEventTemplateMapper delveEventTemplateMapper;
    private final DelveChoiceParser delveChoiceParser;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerPositionMapper playerPositionMapper;
    private final PlayerTeleportLogMapper playerTeleportLogMapper;
    private final PlayerMapper playerMapper;
    private final MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper;
    private final WorldService worldService;
    private final GoalService goalService;
    private final DirectRewardGrantService directRewardGrantService;
    private final PlayerActionLogMapper playerActionLogMapper;
    private final ExplorationAttemptService explorationAttemptService;
    private final PlayerIntelService playerIntelService;
    private final SectResourcePointService sectResourcePointService;
    private final ObjectMapper objectMapper;
    private final GameConfigService gameConfigService;
    private final PlayerService playerService;
    private final RealtimeEventService realtimeEventService;
    private final MapNodeDropRewardService mapNodeDropRewardService;
    private final com.xiuxian.game.realm.service.RealmService realmService;
    private final com.xiuxian.game.drop.mapper.DropRuleMapper dropRuleMapper;
    private final SkyPhenomenonService skyPhenomenonService;
    private final MaterialCapService materialCapService;
    private final AuxiliaryMaterialRewardService auxiliaryMaterialRewardService;
    private final PlayerDelveMilestoneMapper playerDelveMilestoneMapper;
    private final NpcTemplateMapper npcTemplateMapper;
    private final com.xiuxian.game.drop.mapper.DropRuleItemMapper dropRuleItemMapper;
    private final com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper secretRealmTemplateMapper;
    private final com.xiuxian.game.exploration.service.SecretRealmEntranceMatcher secretRealmEntranceMatcher;
    private final com.xiuxian.game.reward.service.SecretRealmStepRewardRuleProvider secretRealmStepRewardRuleProvider;
    private final com.xiuxian.game.reward.service.SecretRealmFirstClearRewardRuleProvider secretRealmFirstClearRewardRuleProvider;
    // 探幽词条服务：可空字段注入，避免改动 WorldMapService 既有多构造器签名（及其测试桩）。
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private DelveBoonService delveBoonService;
    // 探幽产出原型注册表：同上，可空字段注入。缺失（部分单测无 Spring 容器）时回退默认 STEADY = 现网行为。
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private DelveArchetypeRegistry delveArchetypeRegistry;
    private SteadyArchetype fallbackSteady;
    // 探幽地形规则修饰链:Spring 自动收集所有 DelveModifier Bean;可空(无修饰则为 null)。
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private java.util.List<DelveModifier> delveModifiers;

    public WorldMapService(
            MapNodeMapper mapNodeMapper,
            MapNodeResourceTagMapper mapNodeResourceTagMapper,
            MapNodeEncounterTagMapper mapNodeEncounterTagMapper,
            MapNodeGatherDropProvider mapNodeGatherDropProvider,
            MapRouteMapper mapRouteMapper,
            PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper,
            PlayerNodeDelveMapper playerNodeDelveMapper,
            DelveEventTemplateMapper delveEventTemplateMapper,
            DelveChoiceParser delveChoiceParser,
            ItemTemplateMapper itemTemplateMapper,
            PlayerPositionMapper playerPositionMapper,
            PlayerTeleportLogMapper playerTeleportLogMapper,
            PlayerMapper playerMapper,
            MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper,
            WorldService worldService,
            GoalService goalService,
            DirectRewardGrantService directRewardGrantService,
            PlayerActionLogMapper playerActionLogMapper,
            ExplorationAttemptService explorationAttemptService,
            PlayerIntelService playerIntelService,
            SectResourcePointService sectResourcePointService,
            ObjectMapper objectMapper,
            GameConfigService gameConfigService,
            PlayerService playerService,
            RealtimeEventService realtimeEventService,
            MapNodeDropRewardService mapNodeDropRewardService,
            com.xiuxian.game.realm.service.RealmService realmService,
            com.xiuxian.game.drop.mapper.DropRuleMapper dropRuleMapper
    ) {
        this(mapNodeMapper, mapNodeResourceTagMapper, mapNodeEncounterTagMapper, mapNodeGatherDropProvider,
                mapRouteMapper, playerNodeDiscoveryMapper, playerNodeDelveMapper, delveEventTemplateMapper,
                delveChoiceParser, itemTemplateMapper, playerPositionMapper, playerTeleportLogMapper, playerMapper,
                mapNodeNpcEncounterMapper, worldService, goalService, directRewardGrantService, playerActionLogMapper,
                explorationAttemptService, playerIntelService, sectResourcePointService,
                objectMapper, gameConfigService, playerService, realtimeEventService, mapNodeDropRewardService,
                realmService, dropRuleMapper, null, null, null, null, null,
                null, null, null, null, null);
    }

    @Autowired
    public WorldMapService(
            MapNodeMapper mapNodeMapper,
            MapNodeResourceTagMapper mapNodeResourceTagMapper,
            MapNodeEncounterTagMapper mapNodeEncounterTagMapper,
            MapNodeGatherDropProvider mapNodeGatherDropProvider,
            MapRouteMapper mapRouteMapper,
            PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper,
            PlayerNodeDelveMapper playerNodeDelveMapper,
            DelveEventTemplateMapper delveEventTemplateMapper,
            DelveChoiceParser delveChoiceParser,
            ItemTemplateMapper itemTemplateMapper,
            PlayerPositionMapper playerPositionMapper,
            PlayerTeleportLogMapper playerTeleportLogMapper,
            PlayerMapper playerMapper,
            MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper,
            WorldService worldService,
            GoalService goalService,
            DirectRewardGrantService directRewardGrantService,
            PlayerActionLogMapper playerActionLogMapper,
            ExplorationAttemptService explorationAttemptService,
            PlayerIntelService playerIntelService,
            SectResourcePointService sectResourcePointService,
            ObjectMapper objectMapper,
            GameConfigService gameConfigService,
            PlayerService playerService,
            RealtimeEventService realtimeEventService,
            MapNodeDropRewardService mapNodeDropRewardService,
            com.xiuxian.game.realm.service.RealmService realmService,
            com.xiuxian.game.drop.mapper.DropRuleMapper dropRuleMapper,
            SkyPhenomenonService skyPhenomenonService,
            NpcTemplateMapper npcTemplateMapper,
            com.xiuxian.game.drop.mapper.DropRuleItemMapper dropRuleItemMapper,
            com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper secretRealmTemplateMapper,
            com.xiuxian.game.exploration.service.SecretRealmEntranceMatcher secretRealmEntranceMatcher,
            com.xiuxian.game.reward.service.SecretRealmStepRewardRuleProvider secretRealmStepRewardRuleProvider,
            com.xiuxian.game.reward.service.SecretRealmFirstClearRewardRuleProvider secretRealmFirstClearRewardRuleProvider
    ) {
        this(mapNodeMapper, mapNodeResourceTagMapper, mapNodeEncounterTagMapper, mapNodeGatherDropProvider,
                mapRouteMapper, playerNodeDiscoveryMapper, playerNodeDelveMapper, delveEventTemplateMapper,
                delveChoiceParser, itemTemplateMapper, playerPositionMapper, playerTeleportLogMapper, playerMapper,
                mapNodeNpcEncounterMapper, worldService, goalService, directRewardGrantService, playerActionLogMapper,
                explorationAttemptService, playerIntelService, sectResourcePointService,
                objectMapper, gameConfigService, playerService, realtimeEventService, mapNodeDropRewardService,
                realmService, dropRuleMapper, skyPhenomenonService, null, null, null, npcTemplateMapper,
                dropRuleItemMapper, secretRealmTemplateMapper, secretRealmEntranceMatcher,
                secretRealmStepRewardRuleProvider, secretRealmFirstClearRewardRuleProvider);
    }

    public WorldMapService(
            MapNodeMapper mapNodeMapper,
            MapNodeResourceTagMapper mapNodeResourceTagMapper,
            MapNodeEncounterTagMapper mapNodeEncounterTagMapper,
            MapNodeGatherDropProvider mapNodeGatherDropProvider,
            MapRouteMapper mapRouteMapper,
            PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper,
            PlayerNodeDelveMapper playerNodeDelveMapper,
            DelveEventTemplateMapper delveEventTemplateMapper,
            DelveChoiceParser delveChoiceParser,
            ItemTemplateMapper itemTemplateMapper,
            PlayerPositionMapper playerPositionMapper,
            PlayerTeleportLogMapper playerTeleportLogMapper,
            PlayerMapper playerMapper,
            MapNodeNpcEncounterMapper mapNodeNpcEncounterMapper,
            WorldService worldService,
            GoalService goalService,
            DirectRewardGrantService directRewardGrantService,
            PlayerActionLogMapper playerActionLogMapper,
            ExplorationAttemptService explorationAttemptService,
            PlayerIntelService playerIntelService,
            SectResourcePointService sectResourcePointService,
            ObjectMapper objectMapper,
            GameConfigService gameConfigService,
            PlayerService playerService,
            RealtimeEventService realtimeEventService,
            MapNodeDropRewardService mapNodeDropRewardService,
            com.xiuxian.game.realm.service.RealmService realmService,
            com.xiuxian.game.drop.mapper.DropRuleMapper dropRuleMapper,
            SkyPhenomenonService skyPhenomenonService,
            MaterialCapService materialCapService,
            AuxiliaryMaterialRewardService auxiliaryMaterialRewardService,
            PlayerDelveMilestoneMapper playerDelveMilestoneMapper,
            NpcTemplateMapper npcTemplateMapper,
            com.xiuxian.game.drop.mapper.DropRuleItemMapper dropRuleItemMapper,
            com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper secretRealmTemplateMapper,
            com.xiuxian.game.exploration.service.SecretRealmEntranceMatcher secretRealmEntranceMatcher,
            com.xiuxian.game.reward.service.SecretRealmStepRewardRuleProvider secretRealmStepRewardRuleProvider,
            com.xiuxian.game.reward.service.SecretRealmFirstClearRewardRuleProvider secretRealmFirstClearRewardRuleProvider
    ) {
        this.mapNodeMapper = mapNodeMapper;
        this.mapNodeResourceTagMapper = mapNodeResourceTagMapper;
        this.mapNodeEncounterTagMapper = mapNodeEncounterTagMapper;
        this.mapNodeGatherDropProvider = mapNodeGatherDropProvider;
        this.mapRouteMapper = mapRouteMapper;
        this.playerNodeDiscoveryMapper = playerNodeDiscoveryMapper;
        this.playerNodeDelveMapper = playerNodeDelveMapper;
        this.delveEventTemplateMapper = delveEventTemplateMapper;
        this.delveChoiceParser = delveChoiceParser;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerPositionMapper = playerPositionMapper;
        this.playerTeleportLogMapper = playerTeleportLogMapper;
        this.playerMapper = playerMapper;
        this.mapNodeNpcEncounterMapper = mapNodeNpcEncounterMapper;
        this.worldService = worldService;
        this.goalService = goalService;
        this.directRewardGrantService = directRewardGrantService;
        this.playerActionLogMapper = playerActionLogMapper;
        this.explorationAttemptService = explorationAttemptService;
        this.playerIntelService = playerIntelService;
        this.sectResourcePointService = sectResourcePointService;
        this.objectMapper = objectMapper;
        this.gameConfigService = gameConfigService;
        this.playerService = playerService;
        this.realtimeEventService = realtimeEventService;
        this.mapNodeDropRewardService = mapNodeDropRewardService;
        this.realmService = realmService;
        this.dropRuleMapper = dropRuleMapper;
        this.skyPhenomenonService = skyPhenomenonService;
        this.materialCapService = materialCapService;
        this.auxiliaryMaterialRewardService = auxiliaryMaterialRewardService;
        this.playerDelveMilestoneMapper = playerDelveMilestoneMapper;
        this.npcTemplateMapper = npcTemplateMapper;
        this.dropRuleItemMapper = dropRuleItemMapper;
        this.secretRealmTemplateMapper = secretRealmTemplateMapper;
        this.secretRealmEntranceMatcher = secretRealmEntranceMatcher;
        this.secretRealmStepRewardRuleProvider = secretRealmStepRewardRuleProvider;
        this.secretRealmFirstClearRewardRuleProvider = secretRealmFirstClearRewardRuleProvider;
    }

    @Transactional
    public NodeWorldMapResponse nodeMap(Long playerId) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        Optional<String> settlementMessage = settleCompletedTravel(playerId, position);
        MapNode currentNode = ensurePlayerNodePosition(playerId, position);
        settleExpiredDelve(playerId);
        return buildNodeMap(playerId, position, currentNode, settlementMessage.map(List::of).orElseGet(List::of), null);
    }

    public List<NodeDropChannelResponse> nodeDrops(Long nodeId) {
        MapNode node = requireNode(nodeId);
        return nodeDropChannelService().channelsFor(node);
    }

    private NodeDropChannelService nodeDropChannelService() {
        return new NodeDropChannelService(
                nodeId -> mapNodeGatherDropProvider.enabledGatherDrops(nodeId).stream()
                        .map(d -> new NodeDropChannelService.PoolDrop(d.itemCode(), d.itemName(), d.weight()))
                        .toList(),
                nodeId -> channelItemDrops("MAP_NODE", nodeId, "SKILL_MANUAL"),
                new NodeDropChannelService.NpcBattleDropPort() {
                    @Override public List<NodeDropResponse> coreDrops(Long nodeId) { return coreNpcDrops(nodeId); }
                    @Override public List<NodeDropResponse> encounterDrops(Long nodeId) { return encounterNpcDrops(nodeId); }
                },
                this::secretRealmDropsForNode
        );
    }

    /** 读 owner/channel 下所有 enabled 掉落项，按 weight 归一化为百分比。物品名来自 item_template。 */
    private List<NodeDropResponse> channelItemDrops(String ownerType, Long ownerId, String channel) {
        List<NodeDropChannelService.PoolDrop> pool = new ArrayList<>();
        for (DropRule rule : dropRuleMapper.selectEnabledRulesByOwnerAndChannel(ownerType, ownerId, channel)) {
            for (DropRuleItem item : dropRuleItemMapper.selectEnabledItemsByRuleId(rule.getId())) {
                if (!"ITEM".equals(item.getTargetType()) || item.getTargetCode() == null || item.getTargetCode().isBlank()) continue;
                int weight = item.getWeight() == null ? 0 : item.getWeight();
                pool.add(new NodeDropChannelService.PoolDrop(item.getTargetCode(), itemName(item.getTargetCode()), Math.max(0, weight)));
            }
        }
        return NodeDropChannelService.normalizeByWeight(pool);
    }

    /** NPC 战斗掉落：probability 非空取独立概率，否则按规则内 weight 归一化；多 NPC/规则合并取较高概率。 */
    private List<NodeDropResponse> npcBattleDrops(List<Long> npcIds) {
        Map<String, NodeDropResponse> byCode = new LinkedHashMap<>();
        for (Long npcId : npcIds) {
            for (DropRule rule : dropRuleMapper.selectEnabledRulesByOwnerAndChannel("NPC", npcId, "BATTLE")) {
                List<DropRuleItem> items = dropRuleItemMapper.selectEnabledItemsByRuleId(rule.getId());
                int weightTotal = items.stream().filter(i -> i.getProbability() == null)
                        .mapToInt(i -> i.getWeight() == null ? 0 : Math.max(0, i.getWeight())).sum();
                for (DropRuleItem item : items) {
                    if (!"ITEM".equals(item.getTargetType()) || item.getTargetCode() == null || item.getTargetCode().isBlank()) continue;
                    int chance;
                    if (item.getProbability() != null) {
                        chance = Math.max(1, Math.round(item.getProbability().floatValue() * 100));
                    } else {
                        int w = item.getWeight() == null ? 0 : Math.max(0, item.getWeight());
                        if (w <= 0) continue;
                        chance = weightTotal <= 0 ? 1 : Math.max(1, Math.round(w * 100.0f / weightTotal));
                    }
                    String code = item.getTargetCode();
                    NodeDropResponse existing = byCode.get(code);
                    if (existing == null || chance > existing.chancePercent()) {
                        byCode.put(code, new NodeDropResponse(code, itemName(code), chance));
                    }
                }
            }
        }
        return new ArrayList<>(byCode.values());
    }

    private List<NodeDropResponse> coreNpcDrops(Long nodeId) {
        List<Long> coreIds = npcEncounters(nodeId, "WORLD_NODE_CORE").stream()
                .map(MapNodeNpcEncounter::getNpcTemplateId).distinct().toList();
        if (coreIds.isEmpty()) {
            return List.of(); // 核心回退普通敌踪 -> 合并到 ENCOUNTER
        }
        return npcBattleDrops(coreIds);
    }

    private List<NodeDropResponse> encounterNpcDrops(Long nodeId) {
        List<Long> ids = npcEncounters(nodeId, "WORLD_NODE").stream()
                .map(MapNodeNpcEncounter::getNpcTemplateId).distinct().toList();
        return npcBattleDrops(ids);
    }

    private List<NodeDropResponse> secretRealmDropsForNode(MapNode node) {
        Map<String, NodeDropResponse> byCode = new LinkedHashMap<>();
        for (SecretRealmTemplate template :
                secretRealmTemplateMapper.selectList(new LambdaQueryWrapper<SecretRealmTemplate>()
                        .eq(SecretRealmTemplate::getEnabled, 1))) {
            if (!secretRealmEntranceMatcher.matches(template, node)) continue;
            List<RewardGrantTargetCommand> targets = new ArrayList<>();
            int stepCount = template.getStepCount() == null ? 0 : template.getStepCount();
            for (int step = 1; step <= stepCount; step++) {
                targets.addAll(secretRealmStepRewardRuleProvider.targetsForStep(template, step));
            }
            targets.addAll(secretRealmFirstClearRewardRuleProvider.targetsForFirstClear(template));
            for (RewardGrantTargetCommand t : targets) {
                if (!"ITEM".equals(t.targetType()) || t.targetCode() == null || t.targetCode().isBlank()) continue;
                byCode.putIfAbsent(t.targetCode(), new NodeDropResponse(t.targetCode(), itemName(t.targetCode()), 100));
            }
        }
        return new ArrayList<>(byCode.values());
    }

    private String itemName(String code) {
        ItemTemplate tpl = itemTemplateMapper.selectOne(
                new LambdaQueryWrapper<ItemTemplate>()
                        .eq(ItemTemplate::getCode, code)
                        .eq(ItemTemplate::getEnabled, 1)
                        .last("LIMIT 1"));
        return tpl == null || tpl.getName() == null ? code : tpl.getName();
    }

    @Transactional
    public NodeWorldMapResponse travel(Long playerId, Long nodeId) {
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
        Player player = requirePlayer(playerId);
        String routeDisabledReason = routeDisabledReason(route, player);
        if (!routeDisabledReason.isBlank()) {
            throw new BusinessException(routeDisabledReason, "MAP_NODE_REALM_LOCKED");
        }
        if (route.getSpiritStoneCost() != null && route.getSpiritStoneCost() > 0) {
            int spent = playerMapper.spendSpiritStone(playerId, route.getSpiritStoneCost().longValue());
            if (spent != 1) {
                throw new BusinessException("灵石不足，无法启程", "MAP_NODE_TRAVEL_STONE_NOT_ENOUGH");
            }
            realtimeEventService.sendPlayerChanged(playerId);
        }
        LocalDateTime now = LocalDateTime.now();
        int travelSeconds = Math.max(0, route.getTravelSeconds() == null ? 0 : route.getTravelSeconds());
        if (travelSeconds == 0) {
            completeTravel(playerId, position, targetNode, now);
            return buildNodeMap(playerId, position, targetNode, List.of(arrivalMessage(currentNode, targetNode, route)), null);
        }
        position.setDestinationNodeId(targetNode.getId());
        position.setTravelStartedAt(now);
        position.setTravelArriveAt(now.plusSeconds(travelSeconds));
        position.setUpdatedAt(now);
        playerPositionMapper.updateById(position);
        return buildNodeMap(playerId, position, currentNode, List.of(departureMessage(currentNode, targetNode, route, position.getTravelArriveAt())), null);
    }

    @Transactional
    public NodeWorldMapResponse teleport(Long playerId, Long targetNodeId) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        MapNode currentNode = ensurePlayerNodePosition(playerId, position);
        TravelStatus activeTravel = travelStatus(position);
        if (activeTravel.traveling()) {
            throw new BusinessException("正在赶往" + activeTravel.destinationName() + "，无法传送", "MAP_NODE_TRAVEL_IN_PROGRESS");
        }
        MapNode targetNode = requireNode(targetNodeId);
        if (!Integer.valueOf(1).equals(currentNode.getHasTeleport())) {
            throw new BusinessException(currentNode.getName() + "无传送阵，需先前往有传送阵的地标", "TELEPORT_SOURCE_NO_ARRAY");
        }
        if (targetNode.getId().equals(currentNode.getId())) {
            return buildNodeMap(playerId, position, currentNode, List.of("你已在" + currentNode.getName() + "传送阵旁。"), null);
        }
        if (!Integer.valueOf(1).equals(targetNode.getHasTeleport())) {
            throw new BusinessException(targetNode.getName() + "无传送阵", "TELEPORT_TARGET_NO_ARRAY");
        }
        PlayerNodeDiscovery discovery = playerNodeDiscoveryMapper.selectOne(new LambdaQueryWrapper<PlayerNodeDiscovery>()
                .eq(PlayerNodeDiscovery::getPlayerId, playerId)
                .eq(PlayerNodeDiscovery::getNodeId, targetNodeId));
        if (discovery == null) {
            throw new BusinessException("尚未发现" + targetNode.getName() + "，无法传送", "TELEPORT_TARGET_NOT_DISCOVERED");
        }
        int cooldownSeconds = gameConfigService.intValue("world.teleport.cooldown_seconds", 300);
        PlayerTeleportLog lastTeleport = playerTeleportLogMapper.selectLastTeleport(playerId);
        if (lastTeleport != null && lastTeleport.getTeleportedAt() != null) {
            LocalDateTime now = LocalDateTime.now();
            long secondsSince = Duration.between(lastTeleport.getTeleportedAt(), now).toSeconds();
            if (secondsSince < cooldownSeconds) {
                int remaining = (int) (cooldownSeconds - secondsSince);
                throw new BusinessException("传送冷却中，尚余 " + remaining + " 秒", "TELEPORT_ON_COOLDOWN");
            }
        }
        int cost = calculateTeleportCost(currentNode.getId(), targetNode.getId())
                .orElseThrow(() -> new BusinessException(currentNode.getName() + "与" + targetNode.getName() + "之间的阵网尚未连通", "TELEPORT_ARRAY_NOT_CONNECTED"));
        requirePlayer(playerId);
        if (cost > 0) {
            int spent = playerMapper.spendSpiritStone(playerId, (long) cost);
            if (spent != 1) {
                throw new BusinessException("灵石不足（需 " + cost + "），无法传送", "TELEPORT_STONE_NOT_ENOUGH");
            }
            realtimeEventService.sendPlayerChanged(playerId);
        }
        LocalDateTime now = LocalDateTime.now();
        completeTravel(playerId, position, targetNode, now);
        PlayerTeleportLog log = new PlayerTeleportLog();
        log.setId(IdWorker.getId());
        log.setPlayerId(playerId);
        log.setFromNodeId(currentNode.getId());
        log.setToNodeId(targetNode.getId());
        log.setSpiritStoneCost(cost);
        log.setTeleportedAt(now);
        playerTeleportLogMapper.insert(log);
        return buildNodeMap(playerId, position, targetNode,
                List.of("你步入" + currentNode.getName() + "传送阵，灵光一闪，已抵达" + targetNode.getName() + "传送阵。"), null);
    }

    @Transactional
    public NodeWorldMapResponse act(Long playerId, String actionCode) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        ensureNotTraveling(position);
        MapNode node = ensurePlayerNodePosition(playerId, position);
        return executeNodeAction(playerId, position, node, normalizeAction(actionCode));
    }

    @Transactional
    public NodeWorldMapResponse actIntent(Long playerId, String intent) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        ensureNotTraveling(position);
        MapNode node = ensurePlayerNodePosition(playerId, position);
        IntentActionSelection selection = nodeActionSelectionForIntent(playerId, node, normalizeIntent(intent));
        if (selection.actionCode() == null || selection.actionCode().isBlank()) {
            return buildNodeMap(playerId, position, node, List.of(selection.message()), null);
        }
        return executeNodeAction(playerId, position, node, selection.actionCode());
    }

    /**
     * 由斗法结算回调：在某地标完成战斗后，把战果写回该节点的探明度/征服状态，
     * 让"世界 -> 斗法 -> 世界"形成闭环，而不是各自为政。
     */
    @Transactional
    public List<String> applyNodeBattleOutcome(Long playerId, Long nodeId, boolean victory, boolean coreBattle) {
        if (nodeId == null || !victory) {
            return List.of();
        }
        MapNode node = mapNodeMapper.selectById(nodeId);
        if (node == null) {
            return List.of();
        }
        int maxDepth = nodeMaxDepth(node);
        playerNodeDiscoveryMapper.upsertDiscovery(playerId, nodeId, "EXPLORED", 1, "BATTLE");
        if (coreBattle) {
            playerNodeDiscoveryMapper.markConquered(playerId, nodeId, maxDepth);
            worldService.recordChronicle(playerId, "WORLD_NODE_CONQUER", "征服" + nodeDisplayName(node) + "核心",
                    "有修士镇压了" + nodeDisplayName(node) + "的核心守关。", nodeOutcomeDetail(node, "CORE_VICTORY"));
            return List.of("世界：你镇压了" + nodeDisplayName(node) + "核心守关，此地已征服。");
        }
        playerNodeDiscoveryMapper.advanceDepth(playerId, nodeId, maxDepth);
        int depth = currentExploreDepth(playerId, nodeId);
        return List.of("世界：" + nodeDisplayName(node) + "敌踪已清理，探明度推进至 " + depth + "/" + maxDepth + "。");
    }

    /**
     * 由秘境结算回调：贯通某地标的秘境后，把进度写回该节点。
     * 已探明的地标会被标记为已征服，未探明的地标则推进探明度。
     */
    @Transactional
    public List<String> applyNodeSecretCleared(Long playerId, Long nodeId) {
        if (nodeId == null) {
            return List.of();
        }
        MapNode node = mapNodeMapper.selectById(nodeId);
        if (node == null) {
            return List.of();
        }
        int maxDepth = nodeMaxDepth(node);
        playerNodeDiscoveryMapper.upsertDiscovery(playerId, nodeId, "EXPLORED", 1, "SECRET_REALM");
        if (currentExploreDepth(playerId, nodeId) >= maxDepth) {
            playerNodeDiscoveryMapper.markConquered(playerId, nodeId, maxDepth);
            return List.of("世界：你贯通了" + nodeDisplayName(node) + "的秘境核心，此地已征服。");
        }
        playerNodeDiscoveryMapper.advanceDepth(playerId, nodeId, maxDepth);
        int depth = currentExploreDepth(playerId, nodeId);
        return List.of("世界：" + nodeDisplayName(node) + "秘境探明推进至 " + depth + "/" + maxDepth + "。");
    }

    private String nodeOutcomeDetail(MapNode node, String outcome) {
        try {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("nodeId", String.valueOf(node.getId()));
            detail.put("nodeName", nodeDisplayName(node));
            detail.put("nodeType", node.getNodeType() == null ? "" : node.getNodeType());
            detail.put("outcome", outcome);
            return objectMapper.writeValueAsString(detail);
        } catch (Exception exception) {
            return "{}";
        }
    }

    // ===== 地标探幽（push-your-luck）=====

    /** 在词条层选择一个探幽词条（仅本次会话生效）。 */
    @Transactional
    public NodeWorldMapResponse chooseBoon(Long playerId, String boonCode) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        MapNode node = ensurePlayerNodePosition(playerId, position);
        settleExpiredDelve(playerId);
        PlayerNodeDelve delve = requireActiveDelve(playerId);
        if (delveBoonService == null) {
            throw new BusinessException("探幽词条暂未开放");
        }
        delveBoonService.chooseBoon(delve, boonCode);
        return buildNodeMap(playerId, position, node, List.of("已择取探幽词条，本次探幽生效。"), null);
    }

    @Transactional
    public NodeWorldMapResponse startDelve(Long playerId) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        ensureNotTraveling(position);
        MapNode node = ensurePlayerNodePosition(playerId, position);
        settleExpiredDelve(playerId);
        if (activeDelve(playerId) != null) {
            return buildNodeMap(playerId, position, node, List.of("你已在" + nodeDisplayName(node) + "探幽，先决定深入或收手。"), null);
        }
        PlayerExplorationState exploreState = explorationAttemptService.ensureTodayState(playerId);
        explorationAttemptService.validateAvailable(playerId, exploreState);
        int yield = dailyYieldPercent(playerId, node);
        LocalDateTime now = LocalDateTime.now();
        PlayerNodeDelve delve = new PlayerNodeDelve();
        delve.setId(IdWorker.getId());
        delve.setPlayerId(playerId);
        delve.setNodeId(node.getId());
        delve.setCurrentDepth(0);
        delve.setMaxDepth(nodeMaxDepth(node));
        delve.setStatus("ACTIVE");
        delve.setRiskPercent(0);
        delve.setYieldPercent(yield);
        delve.setPendingHaulJson(writeHaul(DelveHaul.empty()));
        delve.setStateJson("{}");
        delve.setSessionSeed(ThreadLocalRandom.current().nextLong());
        delve.setStartedAt(now);
        delve.setExpiresAt(now.plusMinutes(gameConfigService.requiredPositiveInt("world.delve.ttl_minutes")));
        // 第一层为安全甜头，不掷挫折
        StepReward first = rollDelveEvent(node, 1, yield);
        Player player = requirePlayer(playerId);
        applyStep(delve, node, player, first);
        playerNodeDelveMapper.insert(delve);
        explorationAttemptService.consumeAttempt(exploreState);
        persistDelveProgress(delve, node);
        List<String> messages = new ArrayList<>();
        messages.add("你在" + nodeDisplayName(node) + "开始探幽。" + (yield < 100 ? "（今日此地灵机渐薄，收获约 " + yield + "%）" : ""));
        messages.add(first.title() + "：" + first.detail());
        return buildNodeMap(playerId, position, node, messages, null);
    }

    @Transactional
    public NodeWorldMapResponse delveDeeper(Long playerId, Integer expectedDepth) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        ensureNotTraveling(position);
        MapNode node = ensurePlayerNodePosition(playerId, position);
        settleExpiredDelve(playerId);
        PlayerNodeDelve delve = requireActiveDelve(playerId);
        Player player = requirePlayer(playerId);
        if (!delve.getNodeId().equals(node.getId())) {
            throw new BusinessException("探幽地点已变化，请刷新后再深入", "DELVE_NODE_MISMATCH");
        }
        if (awaitingChoice(delve)) {
            throw new BusinessException("请先处理当前事件再深入", "DELVE_CHOICE_PENDING");
        }
        // 进入新一层前清除上一次导航型行动事件遗留的入口提示。
        clearEventRoute(delve);
        if (expectedDepth != null && !expectedDepth.equals(delve.getCurrentDepth())) {
            throw new BusinessException("探幽进度已变化，请刷新后再深入", "DELVE_STEP_STALE");
        }
        // Prevent exploring beyond max depth (allow reaching maxDepth for core entry)
        if (delve.getCurrentDepth() > delve.getMaxDepth()) {
            throw new BusinessException("已超出探幽最大深度，请刷新", "DELVE_BEYOND_MAX_DEPTH");
        }
        List<String> messages = new ArrayList<>();
        int nextDepth = delve.getCurrentDepth() + 1;
        // 先掷复杂事件：命中则挂起会话等待玩家决策（不推进层数），无论这一层是否最深层。
        // 这样最深的 DEEP 层（如临时洞府「壁上残诀」）也有机会触发，而不是直接进核心。
        // 仅当 nextDepth <= maxDepth 时才掷：玩家在最深层做完决策后 currentDepth 会推进到 maxDepth，
        // 此后再深入 nextDepth=maxDepth+1，跳过复杂事件直接进核心，避免卡在最深层反复触发。
        if (nextDepth <= delve.getMaxDepth()) {
            DelveEncounter encounter = rollDelveEncounter(node, nextDepth, delve);
            if (encounter != null) {
                if (encounter.action()) {
                    // 行动事件:无对应模板 id,行动元数据写入 state,挂起等待抉择。
                    delve.setPendingEventId(null);
                    delve.setPendingEventChoicesJson(encounter.choicesJson());
                    writeState(delve, encounter.title(), encounter.description());
                    putState(delve, "pendingKind", "ACTION");
                    putState(delve, "pendingActionCode", encounter.actionCode());
                    putState(delve, "pendingRoute", encounter.routeTarget() == null ? "" : encounter.routeTarget());
                } else {
                    delve.setPendingEventId(encounter.templateId());
                    delve.setPendingEventChoicesJson(encounter.choicesJson());
                    markUsedEvent(delve, encounter.templateId());
                    writeState(delve, encounter.title(), encounter.description());
                    putState(delve, "pendingKind", "COMPLEX");
                }
                persistDelve(delve);
                messages.add(encounter.title() + "：" + encounter.description());
                messages.add("请在下方做出抉择。");
                return buildNodeMap(playerId, position, node, messages, null);
            }
        }
        // 未命中复杂事件：按原有逻辑走 进核心 / 遇挫 / 简单事件。
        if (nextDepth >= delve.getMaxDepth()) {
            messages.addAll(enterCore(delve, node));
        } else if (ThreadLocalRandom.current().nextInt(100) < (delve.getRiskPercent() == null ? 0 : delve.getRiskPercent())) {
            applySetback(delve, node, player);
            persistDelve(delve);
            persistDelveProgress(delve, node);
            messages.addAll(grantDelveMilestones(delve.getPlayerId(), node, delve.getCurrentDepth(), delve.getMaxDepth()));
            messages.add(readState(delve, "lastEventTitle") + "：" + readState(delve, "lastEventDetail"));
        } else {
            StepReward step = rollDelveEvent(node, nextDepth, boonAdjustedYield(delve));
            applyStep(delve, node, player, step);
            persistDelve(delve);
            persistDelveProgress(delve, node);
            messages.addAll(grantDelveMilestones(delve.getPlayerId(), node, delve.getCurrentDepth(), delve.getMaxDepth()));
            messages.add(step.title() + "：" + step.detail());
        }
        return buildNodeMap(playerId, position, node, messages, null);
    }

    /**
     * 处理探幽中挂起的复杂事件选择：扣灵石 → 按选项风险叠加层风险掷成败 →
     * 成功奖励并入暂存收获、失败按 setback 折损暂存 → 清挂起、推进层数。
     */
    @Transactional
    public NodeWorldMapResponse resolveDelveEvent(Long playerId, Integer expectedDepth, String choiceCode) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        ensureNotTraveling(position);
        MapNode node = ensurePlayerNodePosition(playerId, position);
        settleExpiredDelve(playerId);
        PlayerNodeDelve delve = requireActiveDelve(playerId);
        Player player = requirePlayer(playerId);
        if (!delve.getNodeId().equals(node.getId())) {
            throw new BusinessException("探幽地点已变化，请刷新后再决策", "DELVE_NODE_MISMATCH");
        }
        if (!awaitingChoice(delve)) {
            throw new BusinessException("当前没有待决策的事件", "DELVE_NO_PENDING_EVENT");
        }
        if (expectedDepth != null && !expectedDepth.equals(delve.getCurrentDepth())) {
            throw new BusinessException("探幽进度已变化，请刷新后再决策", "DELVE_STEP_STALE");
        }
        // Prevent resolving events beyond max depth
        if (delve.getCurrentDepth() > delve.getMaxDepth()) {
            throw new BusinessException("已超出探幽最大深度，请刷新", "DELVE_BEYOND_MAX_DEPTH");
        }
        DelveChoiceSpec choice = delveChoiceParser.find(delve.getPendingEventChoicesJson(), choiceCode);
        String eventTitle = readState(delve, "lastEventTitle");
        boolean actionEvent = "ACTION".equals(readState(delve, "pendingKind"));
        List<String> messages = new ArrayList<>();
        // 进入决策前先清除上一次导航入口提示;若本次为导航型再重新写入。
        clearEventRoute(delve);

        // 扣除选项灵石成本（如供奉、购买）
        if (choice.costSpiritStone() != null && choice.costSpiritStone() > 0) {
            int spent = playerMapper.spendSpiritStone(playerId, choice.costSpiritStone());
            if (spent != 1) {
                throw new BusinessException("灵石不足，无法选择该选项", "SPIRIT_STONE_INSUFFICIENT");
            }
            realtimeEventService.sendPlayerChanged(playerId);
        }

        int nextDepth = delve.getCurrentDepth() + 1;

        if (actionEvent) {
            // 行动事件（原高级行动）：接受=执行该行动并入暂存收获 / 给出跳转入口；忽略=按兵不动。
            // 行动事件不掷遇挫（玩家主动选择，是否接受由其决定），避免折损已有暂存。
            messages.addAll(resolveActionChoice(delve, node, playerId, choice, eventTitle));
            putState(delve, "pendingKind", "");
            putState(delve, "pendingActionCode", "");
            putState(delve, "pendingRoute", "");
        } else {
            int envRisk = computeDelveRisk(node, player, nextDepth, delve.getMaxDepth());
            int effectiveRisk = Math.min(95, Math.max(choice.risk(), choice.risk() + envRisk / 3));
            boolean success = ThreadLocalRandom.current().nextInt(100) >= effectiveRisk;

            if (success) {
                if (choice.hasReward()) {
                    mergeRewardIntoHaul(delve, choice.rewardJson());
                }
                writeState(delve, eventTitle, "你选择「" + choice.label() + "」，应对妥当，收获并入暂存。");
                messages.add(eventTitle + "：「" + choice.label() + "」成功，收获并入暂存收获。");
            } else {
                delve.setPendingHaulJson(writeHaul(scaleHaul(readHaul(delve),
                        gameConfigService.requiredDouble("world.delve.setback_keep_ratio"))));
                writeState(delve, eventTitle, "你选择「" + choice.label() + "」却遇挫，散落了部分暂存收获。");
                messages.add(eventTitle + "：「" + choice.label() + "」遇挫，损失部分暂存收获。");
            }
        }

        // 清挂起、推进层数、重算下一层风险
        delve.setPendingEventId(null);
        delve.setPendingEventChoicesJson(null);
        delve.setCurrentDepth(nextDepth);
        delve.setRiskPercent(computeDelveRisk(node, player, delve.getCurrentDepth() + 1, delve.getMaxDepth()));
        persistDelve(delve);
        persistDelveProgress(delve, node);
        messages.addAll(grantDelveMilestones(playerId, node, delve.getCurrentDepth(), delve.getMaxDepth()));
        return buildNodeMap(playerId, position, node, messages, null);
    }

    @Transactional
    public NodeWorldMapResponse bankDelve(Long playerId) {
        PlayerPosition position = ensurePlayerPosition(playerId);
        settleCompletedTravel(playerId, position);
        MapNode node = ensurePlayerNodePosition(playerId, position);
        settleExpiredDelve(playerId);
        PlayerNodeDelve delve = requireActiveDelve(playerId);
        if (awaitingChoice(delve)) {
            throw new BusinessException("请先处理当前事件再收手", "DELVE_CHOICE_PENDING");
        }
        List<String> messages = new ArrayList<>();
        messages.add("你在第 " + delve.getCurrentDepth() + " 层收手离去。");
        messages.addAll(settleDelve(delve, node, "BANKED"));
        persistDelve(delve);
        return buildNodeMap(playerId, position, node, messages, null);
    }

    private List<String> enterCore(PlayerNodeDelve delve, MapNode node) {
        delve.setCurrentDepth(delve.getMaxDepth());
        CoreEntry core = nodeCoreEntry(node);
        boolean battleCore = core.route() != null && core.route().contains("/battle");
        List<String> messages = new ArrayList<>();
        if (battleCore) {
            writeState(delve, "抵达核心", "你触及" + nodeDisplayName(node) + "的核心守关。");
        } else {
            StepReward boon = coreBoon(node, delve.getYieldPercent());
            delve.setPendingHaulJson(writeHaul(mergeHaul(readHaul(delve), boon.exp(), boon.spiritStone(), boon.items())));
            writeState(delve, boon.title(), boon.detail());
        }
        messages.addAll(settleDelve(delve, node, "CLEARED"));
        persistDelve(delve);
        if (battleCore) {
            messages.add("已探明" + nodeDisplayName(node) + "至核心，迎战守关即可征服（见「深入核心」）。");
        } else if ("/secret-realm".equals(core.route())) {
            messages.add("已探明" + nodeDisplayName(node) + "的秘境入口，进入秘境并击破最终守关后才会征服此地。");
        } else {
            messages.addAll(applyNodeSecretCleared(delve.getPlayerId(), node.getId()));
        }
        return messages;
    }

    private void applyStep(PlayerNodeDelve delve, MapNode node, Player player, StepReward step) {
        delve.setPendingHaulJson(writeHaul(mergeHaul(readHaul(delve), step.exp(), step.spiritStone(), step.items())));
        delve.setCurrentDepth(delve.getCurrentDepth() + 1);
        delve.setRiskPercent(boonAdjustedRisk(delve, computeDelveRisk(node, player, delve.getCurrentDepth() + 1, delve.getMaxDepth())));
        writeState(delve, step.title(), step.detail());
    }

    private void applySetback(PlayerNodeDelve delve, MapNode node, Player player) {
        double keepRatio = gameConfigService.requiredDouble("world.delve.setback_keep_ratio");
        // 探幽词条：「踏雪无痕」遇挫必保全；其余词条按 setbackKeepPercent 抬高保留率（上限 1.0）。
        if (delveBoonService != null) {
            if (delveBoonService.hasSetbackImmune(delve)) {
                keepRatio = 1.0;
            } else {
                keepRatio = Math.min(1.0, keepRatio + delveBoonService.aggregateSetbackKeepPercent(delve) / 100.0);
            }
        }
        delve.setPendingHaulJson(writeHaul(scaleHaul(readHaul(delve), keepRatio)));
        delve.setCurrentDepth(delve.getCurrentDepth() + 1);
        delve.setRiskPercent(boonAdjustedRisk(delve, computeDelveRisk(node, player, delve.getCurrentDepth() + 1, delve.getMaxDepth())));
        String detail = keepRatio >= 1.0
                ? "你在第 " + delve.getCurrentDepth() + " 层遇袭，幸而词条护持，收获无损。"
                : "你在第 " + delve.getCurrentDepth() + " 层遇袭，散落了部分暂存收获。";
        writeState(delve, "狼狈", detail);
    }

    private List<String> settleDelve(PlayerNodeDelve delve, MapNode node, String status) {
        List<String> messages = new ArrayList<>();
        DelveHaul haul = readHaul(delve);
        if (!haul.isEmpty()) {
            RewardSummary reward = directRewardGrantService.grant(
                    delve.getPlayerId(),
                    "WORLD_NODE_DELVE",
                    node.getId() + ":" + delve.getId(),
                    "World node delve haul",
                    haul.exp(),
                    haul.spiritStone(),
                    haul.items().stream()
                            .map(item -> new DirectRewardGrantService.DirectItemGrant(item.code(), item.quantity()))
                            .toList());
            messages.addAll(reward.messages());
        } else {
            messages.add("此次探幽空手而归。");
        }
        playerNodeDiscoveryMapper.upsertDiscovery(delve.getPlayerId(), node.getId(), "EXPLORED", Math.max(1, delve.getCurrentDepth()), "DELVE");
        messages.addAll(grantDelveMilestones(delve.getPlayerId(), node, delve.getCurrentDepth(), delve.getMaxDepth()));
        goalService.recordAction(delve.getPlayerId(), "EXPLORE", 1, delveDetail(delve, node, status));
        delve.setStatus(status);
        delve.setPendingHaulJson(writeHaul(DelveHaul.empty()));
        return messages;
    }

    private StepReward rollDelveEvent(MapNode node, int depth, int yieldPercent) {
        DelveContext ctx = buildDelveContext(node, depth, yieldPercent);
        DelveStepResult result = resolveArchetype(node).rollStep(ctx);
        if (delveModifiers != null) {
            for (DelveModifier modifier : delveModifiers) {
                if (modifier.appliesTo(ctx)) {
                    result = modifier.apply(result, ctx);
                }
            }
        }
        return toStepReward(result);
    }

    /** 解析当前节点的产出原型；注册表缺失（部分单测无 Spring 容器）时回退默认 STEADY = 现网行为。 */
    private DelveArchetype resolveArchetype(MapNode node) {
        if (delveArchetypeRegistry != null) {
            return delveArchetypeRegistry.resolve(node);
        }
        if (fallbackSteady == null) {
            fallbackSteady = new SteadyArchetype(gameConfigService);
        }
        return fallbackSteady;
    }

    private DelveContext buildDelveContext(MapNode node, int depth, int yieldPercent) {
        List<DelveDrop> drops = nodeResourceDrops(node).stream()
                .map(d -> new DelveDrop(d.itemCode(), d.itemName(), d.weight()))
                .toList();
        return new DelveContext(node, nodeDisplayName(node), depth, nodeMaxDepth(node), yieldPercent, drops, 0,
                skyPercent("DELVE_YIELD"));
    }

    private StepReward toStepReward(DelveStepResult result) {
        List<DelveItem> items = result.items().stream()
                .map(i -> new DelveItem(i.code(), i.name(), i.quantity()))
                .toList();
        return new StepReward(result.title(), result.detail(), result.exp(), result.spiritStone(), items);
    }

    /** 探幽逐层时可触发的「行动事件」码（原地标高级行动，全部合并进探幽）。 */
    private static final List<String> ACTION_EVENT_CODES = List.of(
            "GATHER", "SEARCH", "IDENTIFY_HERB", "REGISTER", "SCOUT", "CAMP",
            "TRACK", "CHALLENGE", "BREAK_ARRAY", "NEGOTIATE", "ENTER_LOCATION");

    /**
     * 按概率掷一次探幽事件，命中后从<strong>统一事件池</strong>按权重抽取一条：
     * 池 = 该地标的签名复杂事件（各用模板自身 weight）+ 该地标语境适用的行动事件
     * （每个用 {@code world.delve.action_event_weight}，0=关闭，未配置环境亦为 0）。
     * 未命中或池为空返回 null（走普通逐层事件/进核心/遇挫）。
     */
    private DelveEncounter rollDelveEncounter(MapNode node, int depth, PlayerNodeDelve delve) {
        int chance = Math.max(0, Math.min(100, gameConfigService.intValue("world.delve.complex_event_chance", 30) + skyPercent("DELVE_COMPLEX_EVENT")));
        chance = Math.max(0, Math.min(100, resolveArchetype(node).complexEventChance(chance, buildDelveContext(node, depth, 100))));
        int minDepth = gameConfigService.intValue("world.delve.complex_event_min_depth", 1);
        if (chance <= 0 || depth < minDepth) {
            return null;
        }
        if (ThreadLocalRandom.current().nextInt(100) >= chance) {
            return null;
        }
        List<DelveEventTemplate> signatures = eligibleSignatureEvents(node, depth, delve);
        int actionWeight = Math.max(0, gameConfigService.intValue("world.delve.action_event_weight", 0));
        List<String> actionCodes = actionWeight > 0 ? applicableActionCodes(node) : List.of();

        int totalWeight = 0;
        for (DelveEventTemplate template : signatures) {
            totalWeight += signatureWeight(template);
        }
        totalWeight += actionWeight * actionCodes.size();
        if (totalWeight <= 0) {
            return null;
        }
        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        for (DelveEventTemplate template : signatures) {
            roll -= signatureWeight(template);
            if (roll < 0) {
                return DelveEncounter.signature(template);
            }
        }
        for (String code : actionCodes) {
            roll -= actionWeight;
            if (roll < 0) {
                return synthesizeActionEvent(node, code);
            }
        }
        // 浮点/取整兜底：返回最后一个候选。
        if (!actionCodes.isEmpty()) {
            return synthesizeActionEvent(node, actionCodes.get(actionCodes.size() - 1));
        }
        return signatures.isEmpty() ? null : DelveEncounter.signature(signatures.get(signatures.size() - 1));
    }

    private int signatureWeight(DelveEventTemplate template) {
        return Math.max(1, template.getWeight() == null ? 1 : template.getWeight());
    }

    /** 该地标当前层级可用的签名复杂事件（过滤已用、按 depthBand 匹配）。 */
    private List<DelveEventTemplate> eligibleSignatureEvents(MapNode node, int depth, PlayerNodeDelve delve) {
        List<DelveEventTemplate> candidates = delveEventTemplateMapper.selectList(
                new LambdaQueryWrapper<DelveEventTemplate>()
                        .eq(DelveEventTemplate::getNodeId, node.getId())
                        .eq(DelveEventTemplate::getEnabled, 1));
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        String band = depthBand(depth, nodeMaxDepth(node));
        Set<Long> usedEventIds = usedEventIds(delve);
        List<DelveEventTemplate> eligible = new ArrayList<>();
        for (DelveEventTemplate template : candidates) {
            String tBand = template.getDepthBand() == null ? "ANY" : template.getDepthBand();
            if (!usedEventIds.contains(template.getId()) && ("ANY".equals(tBand) || tBand.equals(band))) {
                eligible.add(template);
            }
        }
        return eligible;
    }

    /** 依地标语境（资源/敌踪/类型）筛出当前可触发的行动事件码，复用各行动的可用性判定。 */
    private List<String> applicableActionCodes(MapNode node) {
        List<String> codes = new ArrayList<>();
        for (String code : ACTION_EVENT_CODES) {
            if (nodeActionDisabledReason(node, code) == null) {
                codes.add(code);
            }
        }
        return codes;
    }

    /**
     * 把一个高级行动合成为探幽事件卡：选项「接受 / 按兵不动」。
     * 接受后由 {@link #resolveActionChoice} 执行该行动产出（并入暂存）或给出跳转入口。
     * 行动事件不预掷掉落（采集/搜寻在「接受」时才滚，保证 push-your-luck 的公平）。
     */
    private DelveEncounter synthesizeActionEvent(MapNode node, String code) {
        String actionName = actionName(code);
        String title = nodeDisplayName(node) + "·" + actionName + "之机";
        String description = nodeActionEventDescription(node, code);
        String route = ("GATHER".equals(code) || "SEARCH".equals(code))
                ? "" : safeActionRoute(node, code);
        String choices = "[{\"code\":\"ACCEPT\",\"label\":\"" + actionName + "\",\"risk\":0},"
                + "{\"code\":\"IGNORE\",\"label\":\"按兵不动\",\"risk\":0}]";
        return DelveEncounter.action(code, title, description, choices, route);
    }

    private String safeActionRoute(MapNode node, String code) {
        try {
            String route = nodeActionOutcome(node, code).routeTarget();
            return route == null ? "" : route;
        } catch (RuntimeException exception) {
            return "";
        }
    }

    private String nodeActionEventDescription(MapNode node, String code) {
        String place = nodeDisplayName(node);
        return switch (code) {
            case "GATHER" -> "你在" + place + "深处瞥见一处可采之物，要停下采集吗？";
            case "SEARCH" -> "断壁残卷间似藏功法玉简，要细细搜寻吗？";
            case "IDENTIFY_HERB" -> "一株药性难辨的灵草引你驻足，要就地辨药吗？";
            case "REGISTER" -> "此处发现可整理入宗门循环，要登记吗？";
            case "SCOUT" -> "前路灵机不明，要先侦查周边再决定吗？";
            case "CAMP" -> "寻得一处避风之地，要扎营整备吗？";
            case "TRACK" -> "你察觉到一缕敌踪，要追踪并锁定为斗法目标吗？";
            case "CHALLENGE" -> "守关者就在前方，要现在挑战吗？";
            case "BREAK_ARRAY" -> "一道阵纹横亘眼前，要尝试破阵打开入口吗？";
            case "NEGOTIATE" -> "偶遇可交涉的修士，要上前周旋吗？";
            case "ENTER_LOCATION" -> "一处可进入的地点入口浮现，要前往吗？";
            default -> "探幽途中遇到一桩" + actionName(code) + "之事。";
        };
    }

    /**
     * 处理行动事件抉择：接受=执行该行动（采集/搜寻并入暂存收获；其余行动产出并入或给跳转入口），
     * 忽略=按兵不动。行动事件不掷遇挫。返回过程消息。
     */
    private List<String> resolveActionChoice(PlayerNodeDelve delve, MapNode node, Long playerId,
            DelveChoiceSpec choice, String eventTitle) {
        List<String> messages = new ArrayList<>();
        String code = readState(delve, "pendingActionCode");
        if (!"ACCEPT".equals(choice.code())) {
            writeState(delve, eventTitle, "你按兵不动，未触发此事。");
            messages.add(eventTitle + "：你按兵不动，继续深入。");
            return messages;
        }
        String route = readState(delve, "pendingRoute");
        if ("GATHER".equals(code)) {
            mergeRewardIntoHaul(delve, mapNodeDropRewardService.previewDropRewards(playerId, node, "GATHER", gatherBaseExp(node)));
            messages.add(eventTitle + "：你就地采集，所得并入暂存收获。");
        } else if ("SEARCH".equals(code)) {
            mergeRewardIntoHaul(delve, mapNodeDropRewardService.previewDropRewards(playerId, node, "SKILL_MANUAL", searchBaseExp(node)));
            messages.add(eventTitle + "：你细细搜寻，所得并入暂存收获。");
        } else {
            ActionOutcome outcome = nodeActionOutcome(node, code);
            if (outcome.rewardJson() != null && !outcome.rewardJson().isBlank()) {
                mergeRewardIntoHaul(delve, outcome.rewardJson());
            }
            messages.addAll(outcome.messages());
            if ("REGISTER".equals(code)) {
                messages.addAll(sectResourcePointService.registerFromWorldAction(playerId, node, "REGISTER", resourceTags(node)));
            }
            recordNodeIntelIfAny(playerId, node, code, outcome);
        }
        writeState(delve, eventTitle, "你选择「" + actionName(code) + "」，已处置妥当。");
        if (route != null && !route.isBlank()) {
            putState(delve, "lastEventRoute", route);
            putState(delve, "lastEventRouteLabel", actionRouteLabel(code, node));
        }
        return messages;
    }

    private String actionRouteLabel(String code, MapNode node) {
        return switch (code) {
            case "CHALLENGE", "TRACK" -> "前往斗法";
            case "ENTER_LOCATION" -> "进入" + nodeDisplayName(node);
            case "BREAK_ARRAY" -> "进入秘境/遗迹";
            case "NEGOTIATE", "IDENTIFY_HERB" -> "前往坊市";
            case "REGISTER" -> "前往宗门";
            default -> "前往";
        };
    }

    private boolean awaitingChoice(PlayerNodeDelve delve) {
        return delve != null && delve.getPendingEventChoicesJson() != null && !delve.getPendingEventChoicesJson().isBlank();
    }

    /** 向探幽 state JSON 写入/更新一个字符串键（保留其它键，如 usedEventIds/lastEvent*）。 */
    private void putState(PlayerNodeDelve delve, String key, String value) {
        ObjectNode state;
        try {
            JsonNode current = delve.getStateJson() == null || delve.getStateJson().isBlank()
                    ? objectMapper.createObjectNode()
                    : objectMapper.readTree(delve.getStateJson());
            state = current.isObject() ? (ObjectNode) current : objectMapper.createObjectNode();
        } catch (Exception exception) {
            state = objectMapper.createObjectNode();
        }
        state.put(key, value == null ? "" : value);
        try {
            delve.setStateJson(objectMapper.writeValueAsString(state));
        } catch (Exception ignored) {
            // 保底:写入失败时保留原 state。
        }
    }

    /** 清除导航型行动事件遗留的跳转入口提示。 */
    private void clearEventRoute(PlayerNodeDelve delve) {
        if ((readState(delve, "lastEventRoute").isBlank()) && readState(delve, "lastEventRouteLabel").isBlank()) {
            return;
        }
        putState(delve, "lastEventRoute", "");
        putState(delve, "lastEventRouteLabel", "");
    }

    /** 探幽事件遭遇：签名复杂事件或合成行动事件（二者共用挂起决策流程）。 */
    private record DelveEncounter(
            boolean action,
            Long templateId,
            String actionCode,
            String title,
            String description,
            String choicesJson,
            String routeTarget
    ) {
        static DelveEncounter signature(DelveEventTemplate template) {
            return new DelveEncounter(false, template.getId(), null, template.getName(),
                    template.getDescription(), template.getChoicesJson(), null);
        }

        static DelveEncounter action(String code, String title, String description, String choicesJson, String route) {
            return new DelveEncounter(true, null, code, title, description, choicesJson, route);
        }
    }

    /** 按当前层 / 总层数把深度划分为 EARLY / MID / DEEP。 */
    private String depthBand(int depth, int maxDepth) {
        if (maxDepth <= 0) {
            return "ANY";
        }
        double ratio = (double) depth / maxDepth;
        if (ratio <= 0.34) {
            return "EARLY";
        }
        if (ratio >= 0.67) {
            return "DEEP";
        }
        return "MID";
    }

    /** 把选项 reward JSON（{exp,spiritStone,items:[{code,quantity}]}）并入探幽暂存收获。 */
    private void mergeRewardIntoHaul(PlayerNodeDelve delve, String rewardJson) {
        try {
            JsonNode reward = objectMapper.readTree(rewardJson);
            long exp = reward.path("exp").asLong(0);
            long stone = reward.path("spiritStone").asLong(0);
            List<DelveItem> items = new ArrayList<>();
            JsonNode itemsNode = reward.path("items");
            if (itemsNode.isArray()) {
                for (JsonNode itemNode : itemsNode) {
                    String code = itemNode.path("code").asText("");
                    int quantity = itemNode.path("quantity").asInt(0);
                    if (code.isBlank() || quantity <= 0) {
                        continue;
                    }
                    items.add(new DelveItem(code, resolveItemName(code), quantity));
                }
            }
            delve.setPendingHaulJson(writeHaul(mergeHaul(readHaul(delve), exp, stone, items)));
        } catch (Exception exception) {
            throw new BusinessException("探幽事件奖励解析失败");
        }
    }

    /** 按物品 code 解析展示名称，找不到时回退为 code。 */
    private String resolveItemName(String code) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .last("LIMIT 1"));
        return template == null || template.getName() == null ? code : template.getName();
    }

    private StepReward coreBoon(MapNode node, int yieldPercent) {
        return toStepReward(resolveArchetype(node).coreReward(buildDelveContext(node, nodeMaxDepth(node), yieldPercent)));
    }

    private int computeDelveRisk(MapNode node, Player player, int stepIndex, int maxDepth) {
        if (stepIndex >= maxDepth) {
            return 0;
        }
        int riskBase = gameConfigService.intValue("delve.risk_base", 30);
        int riskPerLevel = gameConfigService.intValue("delve.risk_per_level", 3);
        int depthStep = gameConfigService.intValue("delve.depth_risk_step", 3);
        int depthAdjustment = Math.max(0, stepIndex - 2) * depthStep;
        double perDanger = gameConfigService.doubleValue("monster.level.per_danger", 2.3);
        int levelBase = gameConfigService.intValue("monster.level.base", 0);
        int monsterLevel = MonsterThreatScaling.targetCombatLevel(nodeRisk(node), perDanger, levelBase);
        int playerLevel = MonsterThreatScaling.combatLevel(player.getRealm(), player.getRealmLevel());
        int finalRisk = riskBase + riskPerLevel * (monsterLevel - playerLevel)
                + depthAdjustment + skyPercent("DELVE_RISK");
        int minRisk = gameConfigService.intValue("delve.risk_min", 5);
        int maxRisk = gameConfigService.intValue("delve.risk_max", 95);
        return Math.max(minRisk, Math.min(maxRisk, finalRisk));
    }

    /** 探幽词条对产出的修正：基础（今日衰减）+ 词条聚合 yieldPercent。 */
    private int boonAdjustedYield(PlayerNodeDelve delve) {
        int base = delve.getYieldPercent() == null ? 100 : delve.getYieldPercent();
        if (delveBoonService == null) {
            return base;
        }
        return base + delveBoonService.aggregateYieldPercent(delve);
    }

    /** 探幽词条对风险增量的修正：基础风险 + 词条聚合 riskFlat（负为降低，下限 0）。 */
    private int boonAdjustedRisk(PlayerNodeDelve delve, int baseRisk) {
        if (delveBoonService == null) {
            return baseRisk;
        }
        return Math.max(0, baseRisk + delveBoonService.aggregateRiskFlat(delve));
    }

    private int skyPercent(String type) {        if (skyPhenomenonService == null) {
            return 0;
        }
        int total = 0;
        for (SkyPhenomenonEffect effect : skyPhenomenonService.activeEffects(type)) {
            total += effect.percent() == null ? 0 : effect.percent();
        }
        return total;
    }

    private List<String> grantDelveMilestones(Long playerId, MapNode node, int currentDepth, int maxDepth) {
        if (playerDelveMilestoneMapper == null || materialCapService == null) {
            return List.of();
        }
        List<String> messages = new ArrayList<>();
        if (currentDepth >= 3) {
            messages.addAll(grantDelveMilestone(playerId, node, "DEPTH_3", 45L, 1));
        }
        if (currentDepth >= maxDepth) {
            messages.addAll(grantDelveMilestone(playerId, node, "FULL_DEPTH", 120L, 2));
        }
        return messages;
    }

    private List<String> grantDelveMilestone(Long playerId, MapNode node, String milestoneType, long stones, int auxiliaryCount) {
        try {
            PlayerDelveMilestone milestone = new PlayerDelveMilestone();
            milestone.setId(IdWorker.getId());
            milestone.setPlayerId(playerId);
            milestone.setNodeId(node.getId());
            milestone.setMilestoneType(milestoneType);
            milestone.setClaimedAt(LocalDateTime.now());
            playerDelveMilestoneMapper.insert(milestone);
            RewardSummary reward = directRewardGrantService.grant(
                    playerId,
                    "DELVE_MILESTONE",
                    node.getId() + ":" + milestoneType,
                    "Delve milestone",
                    0,
                    stones,
                    List.of()
            );
            MaterialCapResult material = materialCapService.tryGrantAuxiliary(playerId, auxiliaryCount);
            RewardSummary itemReward = auxiliaryMaterialRewardService == null
                    ? new RewardSummary(0L, 0L, List.of(), List.of())
                    : auxiliaryMaterialRewardService.grantAuxiliaryMaterials(playerId, "DELVE_MILESTONE",
                            node.getId() + ":" + milestoneType, "Delve milestone auxiliary", material.grantedCount());
            if (itemReward == null) {
                itemReward = new RewardSummary(0L, 0L, List.of(), List.of());
            }
            List<String> messages = new ArrayList<>();
            messages.add("探幽里程碑：" + nodeDisplayName(node) + " " + milestoneLabel(milestoneType));
            messages.addAll(reward.messages());
            messages.addAll(material.messages());
            messages.addAll(itemReward.messages());
            return messages;
        } catch (org.springframework.dao.DuplicateKeyException ignored) {
            return List.of();
        }
    }

    private String milestoneLabel(String milestoneType) {
        return "FULL_DEPTH".equals(milestoneType) ? "探明全层" : "抵达第 3 层";
    }

    private NodeDelveResponse toCurrentDelveResponse(Long playerId, MapNode node) {
        PlayerNodeDelve delve = activeDelve(playerId);
        if (delve == null || !delve.getNodeId().equals(node.getId())) {
            return null;
        }
        CoreEntry core = nodeCoreEntry(node);
        boolean atCore = delve.getCurrentDepth() + 1 >= delve.getMaxDepth();
        boolean awaitingChoice = awaitingChoice(delve);
        DelvePendingEventResponse pendingEvent = awaitingChoice ? buildPendingEvent(delve) : null;
        return new NodeDelveResponse(
                node.getId(),
                nodeDisplayName(node),
                delve.getCurrentDepth(),
                delve.getMaxDepth(),
                delve.getStatus(),
                delve.getRiskPercent(),
                readState(delve, "lastEventTitle"),
                readState(delve, "lastEventDetail"),
                haulDisplay(readHaul(delve)),
                atCore,
                core.label(),
                core.route(),
                awaitingChoice,
                pendingEvent,
                readState(delve, "lastEventRoute"),
                readState(delve, "lastEventRouteLabel")
        );
    }

    /** 构造待决策复杂事件的前端响应（含选项与奖励提示）。 */
    private DelvePendingEventResponse buildPendingEvent(PlayerNodeDelve delve) {
        if (!awaitingChoice(delve)) {
            return null;
        }
        String code;
        if (delve.getPendingEventId() != null) {
            DelveEventTemplate template = delveEventTemplateMapper.selectById(delve.getPendingEventId());
            code = template == null ? "" : template.getCode();
        } else {
            // 行动事件无模板:用 ACTION_<行动码> 作为前端可识别的事件 code。
            code = "ACTION_" + readState(delve, "pendingActionCode");
        }
        String title = readState(delve, "lastEventTitle");
        String description = readState(delve, "lastEventDetail");
        List<DelveEventChoiceResponse> choices = new ArrayList<>();
        try {
            for (DelveChoiceSpec spec : delveChoiceParser.parse(delve.getPendingEventChoicesJson())) {
                choices.add(new DelveEventChoiceResponse(
                        spec.code(),
                        spec.label(),
                        spec.risk(),
                        spec.costSpiritStone(),
                        rewardHint(spec)));
            }
        } catch (Exception ignored) {
            // 解析失败则返回空选项，前端可提示刷新
        }
        return new DelvePendingEventResponse(delve.getPendingEventId(), code, title, description, choices);
    }

    /** 把选项奖励 JSON 转成简短的中文提示，如 "破障丹 x1 · 修为 +145"。 */
    private String rewardHint(DelveChoiceSpec spec) {
        if (!spec.hasReward()) {
            return spec.costSpiritStone() != null && spec.costSpiritStone() > 0
                    ? "消耗灵石 " + spec.costSpiritStone() : "";
        }
        try {
            JsonNode reward = objectMapper.readTree(spec.rewardJson());
            List<String> parts = new ArrayList<>();
            JsonNode itemsNode = reward.path("items");
            if (itemsNode.isArray()) {
                for (JsonNode itemNode : itemsNode) {
                    String code = itemNode.path("code").asText("");
                    int quantity = itemNode.path("quantity").asInt(0);
                    if (!code.isBlank() && quantity > 0) {
                        parts.add(resolveItemName(code) + " x" + quantity);
                    }
                }
            }
            long stone = reward.path("spiritStone").asLong(0);
            if (stone > 0) {
                parts.add("灵石 +" + stone);
            }
            long exp = reward.path("exp").asLong(0);
            if (exp > 0) {
                parts.add("修为 +" + exp);
            }
            return String.join(" · ", parts);
        } catch (Exception exception) {
            return "";
        }
    }

    private PlayerNodeDelve activeDelve(Long playerId) {
        return playerNodeDelveMapper.selectOne(new LambdaQueryWrapper<PlayerNodeDelve>()
                .eq(PlayerNodeDelve::getPlayerId, playerId)
                .eq(PlayerNodeDelve::getStatus, "ACTIVE")
                .orderByDesc(PlayerNodeDelve::getStartedAt)
                .last("LIMIT 1"));
    }

    private PlayerNodeDelve requireActiveDelve(Long playerId) {
        PlayerNodeDelve delve = activeDelve(playerId);
        if (delve == null) {
            throw new BusinessException("没有进行中的探幽", "DELVE_NOT_ACTIVE");
        }
        return delve;
    }

    private void settleExpiredDelve(Long playerId) {
        List<PlayerNodeDelve> expired = playerNodeDelveMapper.selectList(new LambdaQueryWrapper<PlayerNodeDelve>()
                .eq(PlayerNodeDelve::getPlayerId, playerId)
                .eq(PlayerNodeDelve::getStatus, "ACTIVE")
                .le(PlayerNodeDelve::getExpiresAt, LocalDateTime.now()));
        for (PlayerNodeDelve delve : expired) {
            failExpiredDelve(delve);
            persistDelve(delve);
        }
    }

    private void failExpiredDelve(PlayerNodeDelve delve) {
        delve.setStatus("FAILED");
        delve.setPendingEventId(null);
        delve.setPendingEventChoicesJson(null);
        delve.setPendingHaulJson(writeHaul(DelveHaul.empty()));
        writeState(delve, "探幽中断", "探幽会话已过期，暂存收获散失。");
    }

    private int dailyYieldPercent(Long playerId, MapNode node) {
        Long done = playerNodeDelveMapper.selectCount(new LambdaQueryWrapper<PlayerNodeDelve>()
                .eq(PlayerNodeDelve::getPlayerId, playerId)
                .eq(PlayerNodeDelve::getNodeId, node.getId())
                .in(PlayerNodeDelve::getStatus, List.of("BANKED", "CLEARED", "FAILED"))
                .ge(PlayerNodeDelve::getStartedAt, LocalDate.now().atStartOfDay()));
        int index = done == null ? 0 : done.intValue();
        return resolveArchetype(node).yieldPercent(index);
    }

    private void persistDelve(PlayerNodeDelve delve) {
        playerNodeDelveMapper.updateById(delve);
    }

    private void persistDelveProgress(PlayerNodeDelve delve, MapNode node) {
        playerNodeDiscoveryMapper.upsertDiscovery(delve.getPlayerId(), node.getId(), "EXPLORED", Math.max(1, delve.getCurrentDepth()), "DELVE");
    }

    private long scaleYield(long value, int yieldPercent) {
        return Math.round(value * yieldPercent / 100.0);
    }

    private int scaleYield(int value, int yieldPercent) {
        return (int) Math.round(value * yieldPercent / 100.0);
    }

    private DelveHaul mergeHaul(DelveHaul base, long expAdd, long stoneAdd, List<DelveItem> add) {
        LinkedHashMap<String, DelveItem> byCode = new LinkedHashMap<>();
        for (DelveItem item : base.items()) {
            byCode.put(item.code(), item);
        }
        for (DelveItem item : add) {
            DelveItem existing = byCode.get(item.code());
            byCode.put(item.code(), existing == null ? item : new DelveItem(item.code(), item.name(), existing.quantity() + item.quantity()));
        }
        return new DelveHaul(base.exp() + expAdd, base.spiritStone() + stoneAdd, new ArrayList<>(byCode.values()));
    }

    private DelveHaul scaleHaul(DelveHaul base, double keep) {
        List<DelveItem> items = new ArrayList<>();
        for (DelveItem item : base.items()) {
            int quantity = (int) Math.floor(item.quantity() * keep);
            if (quantity > 0) {
                items.add(new DelveItem(item.code(), item.name(), quantity));
            }
        }
        return new DelveHaul((long) Math.floor(base.exp() * keep), (long) Math.floor(base.spiritStone() * keep), items);
    }

    private DelveHaul readHaul(PlayerNodeDelve delve) {
        try {
            if (delve.getPendingHaulJson() == null || delve.getPendingHaulJson().isBlank()) {
                return DelveHaul.empty();
            }
            return objectMapper.readValue(delve.getPendingHaulJson(), DelveHaul.class);
        } catch (Exception exception) {
            return DelveHaul.empty();
        }
    }

    private String writeHaul(DelveHaul haul) {
        try {
            return objectMapper.writeValueAsString(haul);
        } catch (Exception exception) {
            return "{}";
        }
    }

    private List<String> haulDisplay(DelveHaul haul) {
        List<String> display = new ArrayList<>();
        for (DelveItem item : haul.items()) {
            display.add(item.name() + " x" + item.quantity());
        }
        if (haul.spiritStone() > 0) {
            display.add("灵石 +" + haul.spiritStone());
        }
        if (haul.exp() > 0) {
            display.add("修为 +" + haul.exp());
        }
        return display;
    }

    private void writeState(PlayerNodeDelve delve, String title, String detail) {
        ObjectNode state;
        try {
            JsonNode current = delve.getStateJson() == null || delve.getStateJson().isBlank()
                    ? objectMapper.createObjectNode()
                    : objectMapper.readTree(delve.getStateJson());
            state = current.isObject() ? (ObjectNode) current : objectMapper.createObjectNode();
        } catch (Exception exception) {
            state = objectMapper.createObjectNode();
        }
        state.put("lastEventTitle", title);
        state.put("lastEventDetail", detail);
        try {
            delve.setStateJson(objectMapper.writeValueAsString(state));
        } catch (Exception exception) {
            delve.setStateJson(JsonText.of("lastEventTitle", title, "lastEventDetail", detail));
        }
    }

    private String readState(PlayerNodeDelve delve, String key) {
        try {
            if (delve.getStateJson() == null || delve.getStateJson().isBlank()) {
                return "";
            }
            JsonNode node = objectMapper.readTree(delve.getStateJson());
            return node.path(key).asText("");
        } catch (Exception exception) {
            return "";
        }
    }

    private Set<Long> usedEventIds(PlayerNodeDelve delve) {
        if (delve == null || delve.getStateJson() == null || delve.getStateJson().isBlank()) {
            return Set.of();
        }
        try {
            JsonNode ids = objectMapper.readTree(delve.getStateJson()).path("usedEventIds");
            if (!ids.isArray()) {
                return Set.of();
            }
            Set<Long> result = new HashSet<>();
            for (JsonNode id : ids) {
                long value = id.asLong(0);
                if (value > 0) {
                    result.add(value);
                }
            }
            return result;
        } catch (Exception exception) {
            return Set.of();
        }
    }

    private void markUsedEvent(PlayerNodeDelve delve, Long eventId) {
        if (delve == null || eventId == null || eventId <= 0) {
            return;
        }
        Set<Long> ids = new HashSet<>(usedEventIds(delve));
        ids.add(eventId);
        ObjectNode state;
        try {
            JsonNode current = delve.getStateJson() == null || delve.getStateJson().isBlank()
                    ? objectMapper.createObjectNode()
                    : objectMapper.readTree(delve.getStateJson());
            state = current.isObject() ? (ObjectNode) current : objectMapper.createObjectNode();
        } catch (Exception exception) {
            state = objectMapper.createObjectNode();
        }
        ArrayNode array = objectMapper.createArrayNode();
        ids.stream().sorted().forEach(array::add);
        state.set("usedEventIds", array);
        try {
            delve.setStateJson(objectMapper.writeValueAsString(state));
        } catch (Exception exception) {
            delve.setStateJson("{\"usedEventIds\":[]}");
        }
    }

    private String delveDetail(PlayerNodeDelve delve, MapNode node, String status) {
        return JsonText.of("nodeId", String.valueOf(node.getId()), "nodeName", nodeDisplayName(node),
                "delveId", String.valueOf(delve.getId()), "depth", delve.getCurrentDepth(), "status", status);
    }

    private record DelveItem(String code, String name, int quantity) {
    }

    private record StepReward(String title, String detail, long exp, long spiritStone, List<DelveItem> items) {
    }

    private record DelveHaul(long exp, long spiritStone, List<DelveItem> items) {
        static DelveHaul empty() {
            return new DelveHaul(0, 0, List.of());
        }

        boolean isEmpty() {
            return exp <= 0 && spiritStone <= 0 && items.isEmpty();
        }
    }

    private NodeWorldMapResponse executeNodeAction(Long playerId, PlayerPosition position, MapNode node, String normalizedAction) {
        String disabledReason = nodeActionDisabledReason(node, normalizedAction);
        if (disabledReason != null) {
            throw new BusinessException(disabledReason, "WORLD_ACTION_DISABLED");
        }
        if (actedTodayAtNode(playerId, node.getId(), normalizedAction)) {
            return buildNodeMap(playerId, position, node, List.of(repeatedActionMessage(normalizedAction)), null);
        }

        NodeActionExecution execution = nodeActionExecution(playerId, node, normalizedAction);
        ActionOutcome outcome = execution.outcome();
        if (!execution.rewardAlreadyGranted() && outcome.rewardJson() != null && !outcome.rewardJson().isBlank()) {
            RewardSummary reward = directRewardGrantService.grantRewardJson(playerId, "WORLD_NODE_ACTION",
                    node.getId() + ":" + normalizedAction, "World node action reward", outcome.rewardJson());
            if (!reward.messages().isEmpty()) {
                outcome = outcome.withMessages(appendMessages(outcome.messages(), reward.messages()));
            }
        }
        List<String> sectMessages = sectResourcePointService.registerFromWorldAction(playerId, node, normalizedAction, resourceTags(node));
        if (!sectMessages.isEmpty()) {
            outcome = outcome.withMessages(appendMessages(outcome.messages(), sectMessages));
        }
        int maxDepth = nodeMaxDepth(node);
        if (playerNodeDiscoveryMapper.advanceDepth(playerId, node.getId(), maxDepth) > 0) {
            int depth = currentExploreDepth(playerId, node.getId());
            String depthMessage = depth >= maxDepth
                    ? "（" + nodeDisplayName(node) + "已探明 " + depth + "/" + maxDepth + "，可深入核心）"
                    : "（" + nodeDisplayName(node) + "探明度提升至 " + depth + "/" + maxDepth + "）";
            outcome = outcome.withMessages(appendMessages(outcome.messages(), List.of(depthMessage)));
        }
        String detailJson = nodeActionDetailJson(node, normalizedAction, outcome);
        goalService.recordAction(playerId, outcome.goalActionType(), 1, detailJson);
        recordNodeIntelIfAny(playerId, node, normalizedAction, outcome);
        if (outcome.chronicleTitle() != null && !outcome.chronicleTitle().isBlank()) {
            worldService.recordChronicle(playerId, "WORLD_NODE_ACTION", outcome.chronicleTitle(), outcome.chronicleSummary(), detailJson);
        }
        return buildNodeMap(playerId, position, node, outcome.messages(), nodeResultCard(node, normalizedAction, outcome));
    }

    private NodeActionExecution nodeActionExecution(Long playerId, MapNode node, String normalizedAction) {
        if ("GATHER".equals(normalizedAction)) {
            RewardSummary summary = mapNodeDropRewardService.grantWithDropRules(
                    playerId,
                    node,
                    normalizedAction,
                    "GATHER",
                    gatherBaseExp(node)
            ).summary();
            return new NodeActionExecution(new ActionOutcome(
                    summary.messages(),
                    "",
                    "EXPLORE",
                    "",
                    "",
                    ""
            ), true);
        }
        if ("SEARCH".equals(normalizedAction)) {
            RewardSummary summary = mapNodeDropRewardService.grantWithDropRules(
                    playerId,
                    node,
                    normalizedAction,
                    "SKILL_MANUAL",
                    searchBaseExp(node)
            ).summary();
            return new NodeActionExecution(new ActionOutcome(
                    summary.messages(),
                    "",
                    "EXPLORE",
                    "",
                    "",
                    ""
            ), true);
        }
        return new NodeActionExecution(nodeActionOutcome(node, normalizedAction), false);
    }

    private int gatherBaseExp(MapNode node) {
        return 8 + nodeSpirit(node) / 10;
    }

    private int searchBaseExp(MapNode node) {
        return 10 + nodeRisk(node) * 2;
    }

    private NodeWorldMapResponse buildNodeMap(Long playerId, PlayerPosition position, MapNode currentNode, List<String> messages, GameResultCardResponse resultCard) {
        Map<Long, PlayerNodeDiscovery> discoveryByNode = nodeDiscoveryByNode(playerId);
        List<MapRoute> routes = enabledRoutesFrom(currentNode.getId());
        Map<Long, MapRoute> routeByTarget = new HashMap<>();
        for (MapRoute route : routes) {
            routeByTarget.put(route.getToNodeId(), route);
        }
        Player player = playerMapper.selectById(playerId);
        Map<Long, Integer> teleportCostsByNode = teleportCostsFrom(currentNode);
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
                .map(node -> toNodeResponse(node, discoveryByNode.get(node.getId()), routeByTarget.get(node.getId()), node.getId().equals(currentNode.getId()), player, playerId, currentNode, teleportCostsByNode))
                .toList();
        List<String> continents = responses.stream().map(MapNodeResponse::continentName).distinct().toList();
        List<String> zones = responses.stream().map(MapNodeResponse::zoneName).distinct().toList();
        MapNodeResponse currentResponse = responses.stream()
                .filter(MapNodeResponse::current)
                .findFirst()
                .orElseGet(() -> toNodeResponse(currentNode, discoveryByNode.get(currentNode.getId()), null, true, player, playerId, currentNode, teleportCostsByNode));
        TravelStatus travelStatus = travelStatus(position);
        return new NodeWorldMapResponse(
                currentResponse,
                responses,
                continents,
                zones,
                messages,
                travelStatus.traveling(),
                travelStatus.destinationNodeId(),
                travelStatus.destinationName(),
                travelStatus.arriveAt(),
                travelStatus.remainingSeconds(),
                resultCard,
                toCurrentDelveResponse(playerId, currentNode)
        );
    }

    private MapNodeResponse toNodeResponse(MapNode node, PlayerNodeDiscovery discovery, MapRoute route, boolean current, Player player, Long playerId, MapNode currentNode, Map<Long, Integer> teleportCostsByNode) {
        String disabledReason = routeDisabledReason(route, player);
        boolean reachable = current || (route != null && disabledReason.isBlank());
        String discoveryLevel = discovery != null ? discovery.getDiscoveryLevel() : (current ? "EXPLORED" : "DISCOVERED");
        int exploreDepth = discovery == null ? 0 : Math.max(0, discovery.getExploreDepth() == null ? 0 : discovery.getExploreDepth());
        int maxDepth = nodeMaxDepth(node);
        boolean conquered = "CONQUERED".equals(discoveryLevel);
        boolean fullyExplored = exploreDepth >= maxDepth;
        CoreEntry coreEntry = nodeCoreEntry(node);
        Integer teleportCost = null;
        if (Integer.valueOf(1).equals(node.getHasTeleport())
                && Integer.valueOf(1).equals(currentNode.getHasTeleport())
                && discovery != null) {
            teleportCost = teleportCostsByNode.get(node.getId());
        }
        return new MapNodeResponse(
                node.getId(),
                node.getCode(),
                node.getRegionId(),
                node.getName(),
                node.getNodeType(),
                nodeTypeName(node.getNodeType()),
                resolveArchetype(node).code(),
                com.xiuxian.game.world.service.delve.DelveArchetypeLabels.labelOf(resolveArchetype(node).code()),
                node.getContinentName(),
                node.getZoneName(),
                nodeRisk(node),
                nodeSpirit(node),
                node.getDescription(),
                resourceTags(node),
                encounterTags(node),
                discoveryLevel,
                exploreDepth,
                maxDepth,
                fullyExplored,
                conquered,
                depthHint(exploreDepth, maxDepth, fullyExplored, conquered, coreEntry),
                coreEntry.label(),
                coreEntry.route(),
                current,
                reachable,
                reachable ? "" : disabledReason.isBlank() ? "尚未发现通往此地的路线" : disabledReason,
                route == null ? 0 : route.getTravelSeconds(),
                route == null ? 0 : route.getSpiritStoneCost(),
                Integer.valueOf(1).equals(node.getHasTeleport()),
                teleportCost,
                current ? nodeActions(node, actedActionCodesTodayAtNode(playerId, node.getId())) : List.of()
        );
    }

    private PlayerPosition ensurePlayerPosition(Long playerId) {
        PlayerPosition existing = playerPositionMapper.selectById(playerId);
        if (existing != null) {
            return existing;
        }
        MapNode spawn = defaultNode().orElseThrow(() -> new BusinessException("世界地标尚未配置", "MAP_NODE_MISSING"));
        LocalDateTime now = LocalDateTime.now();
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(playerId);
        position.setCurrentNodeId(spawn.getId());
        position.setLastMovedAt(now);
        position.setCreatedAt(now);
        position.setUpdatedAt(now);
        playerPositionMapper.insert(position);
        Player player = playerMapper.selectById(playerId);
        if (player != null) {
            player.setCurrentRegionId(spawn.getRegionId());
            playerMapper.updateById(player);
            realtimeEventService.sendPlayerChanged(playerId);
        }
        return position;
    }

    private MapNode ensurePlayerNodePosition(Long playerId, PlayerPosition position) {
        MapNode current = position.getCurrentNodeId() == null ? null : mapNodeMapper.selectById(position.getCurrentNodeId());
        if (current == null) {
            current = defaultNode().orElseThrow(() -> new BusinessException("世界地标尚未配置", "MAP_NODE_MISSING"));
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
        completeTravel(playerId, position, destination, now);
        return Optional.of("你抵达" + destination.getName() + "，此地灵机与地图记录已更新。");
    }

    private void completeTravel(Long playerId, PlayerPosition position, MapNode destination, LocalDateTime now) {
        position.setCurrentNodeId(destination.getId());
        position.setDestinationNodeId(null);
        position.setTravelStartedAt(null);
        position.setTravelArriveAt(null);
        position.setLastMovedAt(now);
        position.setUpdatedAt(now);
        playerPositionMapper.updateById(position);
        // 使用局部 SQL 更新避免乐观锁覆盖其他字段（如并发的 exp/spirit_stone 变更）
        playerMapper.updateCurrentRegion(playerId, destination.getRegionId());
        playerNodeDiscoveryMapper.upsertDiscovery(playerId, destination.getId(), "EXPLORED", 1, "TRAVEL");
        realtimeEventService.sendPlayerChanged(playerId);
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

    private Optional<MapNode> defaultNode() {
        List<MapNode> nodes = mapNodeMapper.selectList(new LambdaQueryWrapper<MapNode>()
                .eq(MapNode::getEnabled, 1)
                .orderByAsc(MapNode::getSortOrder)
                .orderByAsc(MapNode::getId));
        return nodes.stream().findFirst();
    }

    private Player requirePlayer(Long playerId) {
        Player player = playerMapper.selectById(playerId);
        if (player == null) {
            throw new BusinessException("角色不存在", "PLAYER_NOT_FOUND");
        }
        return player;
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

    private Optional<Integer> calculateTeleportCost(Long fromNodeId, Long toNodeId) {
        return Optional.ofNullable(teleportCostsFrom(fromNodeId).get(toNodeId));
    }

    private Map<Long, Integer> teleportCostsFrom(MapNode currentNode) {
        if (!Integer.valueOf(1).equals(currentNode.getHasTeleport())) {
            return Map.of();
        }
        return teleportCostsFrom(currentNode.getId());
    }

    private Map<Long, Integer> teleportCostsFrom(Long fromNodeId) {
        int baseCost = gameConfigService.intValue("world.teleport.base_cost", 50);
        int costPerMinute = gameConfigService.intValue("world.teleport.cost_per_minute", 5);
        Map<Long, Integer> travelSecondsByNode = shortestTravelSecondsFrom(fromNodeId);
        Map<Long, Integer> costs = new HashMap<>();
        for (Map.Entry<Long, Integer> entry : travelSecondsByNode.entrySet()) {
            int minutes = (int) Math.ceil(entry.getValue() / 60.0);
            costs.put(entry.getKey(), entry.getKey().equals(fromNodeId) ? 0 : baseCost + minutes * costPerMinute);
        }
        return costs;
    }

    private Map<Long, Integer> shortestTravelSecondsFrom(Long fromNodeId) {
        Map<Long, List<MapRoute>> routesBySource = new HashMap<>();
        for (MapRoute route : mapRouteMapper.selectList(new LambdaQueryWrapper<MapRoute>()
                .eq(MapRoute::getEnabled, 1))) {
            routesBySource.computeIfAbsent(route.getFromNodeId(), ignored -> new ArrayList<>()).add(route);
        }
        Map<Long, Integer> distanceMap = new HashMap<>();
        PriorityQueue<NodeDistance> queue = new PriorityQueue<>(Comparator.comparingInt(NodeDistance::travelSeconds));
        distanceMap.put(fromNodeId, 0);
        queue.add(new NodeDistance(fromNodeId, 0));
        while (!queue.isEmpty()) {
            NodeDistance current = queue.poll();
            if (current.travelSeconds() != distanceMap.getOrDefault(current.nodeId(), Integer.MAX_VALUE)) {
                continue;
            }
            for (MapRoute route : routesBySource.getOrDefault(current.nodeId(), List.of())) {
                Long neighbor = route.getToNodeId();
                int newDist = current.travelSeconds() + Math.max(0, route.getTravelSeconds() == null ? 0 : route.getTravelSeconds());
                if (!distanceMap.containsKey(neighbor) || newDist < distanceMap.get(neighbor)) {
                    distanceMap.put(neighbor, newDist);
                    queue.add(new NodeDistance(neighbor, newDist));
                }
            }
        }
        return distanceMap;
    }

    private record NodeDistance(Long nodeId, int travelSeconds) {
    }

    private Map<Long, PlayerNodeDiscovery> nodeDiscoveryByNode(Long playerId) {
        Map<Long, PlayerNodeDiscovery> result = new HashMap<>();
        for (PlayerNodeDiscovery discovery : playerNodeDiscoveryMapper.selectList(new LambdaQueryWrapper<PlayerNodeDiscovery>()
                .eq(PlayerNodeDiscovery::getPlayerId, playerId))) {
            result.put(discovery.getNodeId(), discovery);
        }
        return result;
    }

    private int currentExploreDepth(Long playerId, Long nodeId) {
        PlayerNodeDiscovery discovery = playerNodeDiscoveryMapper.selectOne(new LambdaQueryWrapper<PlayerNodeDiscovery>()
                .eq(PlayerNodeDiscovery::getPlayerId, playerId)
                .eq(PlayerNodeDiscovery::getNodeId, nodeId));
        return discovery == null || discovery.getExploreDepth() == null ? 0 : Math.max(0, discovery.getExploreDepth());
    }

    private String routeDisabledReason(MapRoute route, Player player) {
        if (route == null || player == null) {
            return "";
        }
        // 已引入战斗等级压制后，地图不再按境界硬性封锁；保留开关便于需要时重新启用。
        if (gameConfigService.intValue("world.route.realm_lock_enabled", 0) != 1) {
            return "";
        }
        String minRealm = route.getMinRealm() == null || route.getMinRealm().isBlank() ? "QI_REFINING" : route.getMinRealm();
        if (realmIndex(player.getRealm()) < realmIndex(minRealm)) {
            return "境界不足，需要" + realmName(minRealm) + "后通行";
        }
        return "";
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

    private List<NodeActionResponse> nodeActions(MapNode node, Set<String> completedActionCodes) {
        List<String> resourceTags = resourceTags(node);
        List<ResourceDrop> resourceDrops = nodeResourceDrops(node);
        List<String> encounterTags = encounterTags(node);
        int riskLevel = nodeRisk(node);
        List<NodeActionResponse> actions = new ArrayList<>();
        actions.add(nodeActionResponse(node, "SCOUT", "侦查", "观察地标周边灵机和潜在遭遇，降低下一次行动的不确定性。", riskLabel(riskLevel - 1), Math.max(0, riskLevel - 1), "消耗少量时间", "可能获得情报", nodeRouteHint(node), "", true, "", completedActionCodes));
        actions.add(nodeActionResponse(node, "GATHER", "采集", "采集当前地标孕育的材料，后续可用于炼丹、炼器或制符。", riskLabel(riskLevel), riskLevel, "消耗 1 次探索", resourceDrops.isEmpty() ? "暂无明确材料" : "可能获得：" + String.join("、", resourceDrops.stream().map(ResourceDrop::itemName).distinct().toList()), nodeRouteHint(node), "", !resourceDrops.isEmpty(), resourceDrops.isEmpty() ? "此地暂未配置采集产物" : "", completedActionCodes));
        actions.add(nodeActionResponse(node, "SEARCH", "搜索", "寻找隐藏事件、秘境入口或过路 NPC。", riskLabel(riskLevel), riskLevel, "消耗 1 次探索", "可能触发事件链", nodeRouteHint(node), "", true, "", completedActionCodes));
        actions.add(nodeActionResponse(node, "TRACK", "追踪", "沿敌踪反查活动范围，把模糊遭遇转成可准备的斗法目标。", riskLabel(riskLevel + 1), riskLevel + 1, "消耗情报与体力", encounterTags.isEmpty() ? "暂无可追踪敌踪" : "追踪：" + String.join("、", encounterTags), nodeRouteHint(node), encounterTags.isEmpty() ? "" : battleRouteForNode(node, "WORLD_NODE"), !encounterTags.isEmpty(), encounterTags.isEmpty() ? "此地暂未发现可追踪敌踪" : "", completedActionCodes));
        actions.add(nodeActionResponse(node, "BREAK_ARRAY", "破阵", "尝试破解遗迹、秘境或灵脉阵纹，优先打开非战斗入口。", riskLabel(riskLevel), riskLevel, "消耗灵力或符箓", canBreakArray(node) ? "可能开启秘境、遗迹或隐藏通路" : "暂无明显阵纹", nodeRouteHint(node), canBreakArray(node) ? nodeRouteTarget(node) : "", canBreakArray(node), canBreakArray(node) ? "" : "此地没有可破解阵纹", completedActionCodes));
        actions.add(nodeActionResponse(node, "IDENTIFY_HERB", "辨药", "辨认草脉药性，提升材料品质判断，并可能形成炼丹或坊市情报。", riskLabel(Math.max(0, riskLevel - 1)), Math.max(0, riskLevel - 1), "消耗少量时间", canIdentifyHerb(node, resourceTags) ? "可能获得药性情报" : "暂无可辨药材", nodeRouteHint(node), "/market", canIdentifyHerb(node, resourceTags), canIdentifyHerb(node, resourceTags) ? "" : "此地暂无可辨认药材", completedActionCodes));
        actions.add(nodeActionResponse(node, "NEGOTIATE", "交涉", "与城镇、商旅或守地修士交涉，可能转为交易、委托或避免战斗。", riskLabel(Math.max(0, riskLevel - 1)), Math.max(0, riskLevel - 1), "可能消耗灵石或声望", canNegotiate(node) ? "可能获得交易和委托线索" : "暂无可交涉对象", nodeRouteHint(node), canNegotiate(node) ? "/market" : "", canNegotiate(node), canNegotiate(node) ? "" : "此地没有稳定交涉对象", completedActionCodes));
        actions.add(nodeActionResponse(node, "CHALLENGE", "挑战", "处理此地潜伏的敌人或资源守卫，战利品可进入背包、坊市和拍卖。", riskLabel(riskLevel + 1), riskLevel + 1, "消耗气血与灵力", encounterTags.isEmpty() ? "暂无明确敌踪" : "可能遭遇：" + String.join("、", encounterTags), nodeRouteHint(node), encounterTags.isEmpty() ? "" : battleRouteForNode(node, "WORLD_NODE"), !encounterTags.isEmpty(), encounterTags.isEmpty() ? "此地暂未发现可挑战目标" : "", completedActionCodes));
        actions.add(nodeActionResponse(node, "CAMP", "扎营", "整理伤势、记录地标和补给情况，为下一次探索或战斗做准备。", "低风险", Math.max(0, riskLevel - 2), "消耗少量时间", "获得少量修为并记录地点日志", nodeRouteHint(node), "", true, "", completedActionCodes));
        actions.add(nodeActionResponse(node, "REGISTER", "登记", "把资源点、敌踪或入口整理成宗门/社交/市场可消费的情报。", "低风险", Math.max(0, riskLevel - 2), "消耗少量时间", canRegister(node, resourceTags, encounterTags) ? "登记后可进入宗门、情报或行情循环" : "暂无可登记发现", nodeRouteHint(node), "/sect", canRegister(node, resourceTags, encounterTags), canRegister(node, resourceTags, encounterTags) ? "" : "此地暂无可登记发现", completedActionCodes));
        if (isEnterableNode(node)) {
            actions.add(nodeActionResponse(node, "ENTER_LOCATION", "进入地点", "进入" + nodeDisplayName(node) + "，可能开启秘境、城镇功能或宗门委托。", riskLabel(riskLevel), riskLevel, "视地点而定", nodeTypeName(node.getNodeType()), nodeRouteHint(node), nodeRouteTarget(node), true, "", completedActionCodes));
        }
        return actions;
    }

    private NodeActionResponse nodeActionResponse(MapNode node, String code, String name, String description, String riskLabel, Integer riskLevel, String costText, String rewardHint, String routeHint, String routeTarget, Boolean enabled, String disabledReason, Set<String> completedActionCodes) {
        String repeatedReason = completedActionCodes.contains(code) ? repeatedActionMessage(code) : "";
        boolean actionEnabled = Boolean.TRUE.equals(enabled) && repeatedReason.isBlank();
        String actionDisabledReason = repeatedReason.isBlank() ? (disabledReason == null ? "" : disabledReason) : repeatedReason;
        return new NodeActionResponse(code, name, description, riskLabel, riskLevel, costText, rewardHint, routeHint, routeTarget, actionEnabled, actionDisabledReason, nodePreparationHints(node, code), nodeLinkedSystems(node, code), nodeFailureRisks(node, code), nodeFollowUpRoutes(actionCodeOrDefault(code), routeTarget));
    }

    private String actionCodeOrDefault(String code) {
        return code == null ? "" : code;
    }

    private IntentActionSelection nodeActionSelectionForIntent(Long playerId, MapNode node, String intent) {
        List<String> candidates = switch (intent) {
            case "RESOURCE" -> List.of("GATHER", "IDENTIFY_HERB", "REGISTER", "SEARCH");
            case "CLUE" -> List.of("SEARCH", "BREAK_ARRAY", "ENTER_LOCATION", "SCOUT");
            case "ENCOUNTER" -> List.of("TRACK", "CHALLENGE", "SCOUT");
            case "PREPARE" -> List.of("NEGOTIATE", "CAMP", "REGISTER", "SCOUT");
            default -> List.of("SCOUT");
        };
        List<String> enabledCandidates = new ArrayList<>();
        for (String candidate : candidates) {
            if (nodeActionDisabledReason(node, candidate) != null) {
                continue;
            }
            enabledCandidates.add(candidate);
            if (!actedTodayAtNode(playerId, node.getId(), candidate)) {
                return new IntentActionSelection(candidate, "");
            }
        }
        if (!enabledCandidates.isEmpty()) {
            return new IntentActionSelection("", "今日此类地点行动已处理完毕，地点日志保留结果，明日可再次获取收益。");
        }
        return new IntentActionSelection("", "当前地点没有可执行的" + intentName(intent) + "行动。");
    }

    private String nodeActionDisabledReason(MapNode node, String actionCode) {
        List<String> resourceTags = resourceTags(node);
        List<String> encounterTags = encounterTags(node);
        if ("GATHER".equals(actionCode) && nodeResourceDrops(node).isEmpty()) return "此地暂未配置采集产物";
        if ("SEARCH".equals(actionCode) && !hasSkillManualDrops(node)) return "此地暂未发现功法遗迹";
        if ("TRACK".equals(actionCode) && encounterTags.isEmpty()) return "此地暂未发现可追踪敌踪";
        if ("BREAK_ARRAY".equals(actionCode) && !canBreakArray(node)) return "此地没有可破解阵纹";
        if ("IDENTIFY_HERB".equals(actionCode) && !canIdentifyHerb(node, resourceTags)) return "此地暂无可辨认药材";
        if ("NEGOTIATE".equals(actionCode) && !canNegotiate(node)) return "此地没有稳定交涉对象";
        if ("CHALLENGE".equals(actionCode) && encounterTags.isEmpty()) return "此地暂未发现可挑战目标";
        if ("REGISTER".equals(actionCode) && !canRegister(node, resourceTags, encounterTags)) return "此地暂无可登记发现";
        if ("ENTER_LOCATION".equals(actionCode) && !isEnterableNode(node)) return "此地没有可进入的特殊地点";
        return null;
    }

    private boolean actedTodayAtNode(Long playerId, Long nodeId, String actionCode) {
        Long count = playerActionLogMapper.selectCount(new LambdaQueryWrapper<PlayerActionLog>()
                .eq(PlayerActionLog::getPlayerId, playerId)
                .ge(PlayerActionLog::getCreatedAt, LocalDateTime.now().toLocalDate().atStartOfDay())
                .apply("JSON_UNQUOTE(JSON_EXTRACT(detail_json, '$.nodeId')) = {0}", String.valueOf(nodeId))
                .apply("JSON_UNQUOTE(JSON_EXTRACT(detail_json, '$.action')) = {0}", actionCode));
        return count != null && count > 0;
    }

    private Set<String> actedActionCodesTodayAtNode(Long playerId, Long nodeId) {
        if (playerId == null || nodeId == null) return Set.of();
        List<PlayerActionLog> rows = playerActionLogMapper.selectList(new LambdaQueryWrapper<PlayerActionLog>()
                .eq(PlayerActionLog::getPlayerId, playerId)
                .ge(PlayerActionLog::getCreatedAt, LocalDateTime.now().toLocalDate().atStartOfDay())
                .apply("JSON_UNQUOTE(JSON_EXTRACT(detail_json, '$.nodeId')) = {0}", String.valueOf(nodeId)));
        if (rows == null || rows.isEmpty()) return Set.of();
        Set<String> actionCodes = new HashSet<>();
        for (PlayerActionLog row : rows) {
            try {
                Map<String, Object> detail = objectMapper.readValue(row.getDetailJson(), new TypeReference<Map<String, Object>>() {
                });
                Object action = detail.get("action");
                if (action != null) actionCodes.add(String.valueOf(action));
            } catch (Exception ignored) {
            }
        }
        return actionCodes;
    }

    private ActionOutcome nodeActionOutcome(MapNode node, String actionCode) {
        return switch (actionCode) {
            case "SCOUT" -> nodeScoutOutcome(node);
            // case "SEARCH" -> nodeSearchOutcome(node);  // 已由 nodeActionExecution 接管 SKILL_MANUAL 通道
            case "TRACK" -> nodeTrackOutcome(node);
            case "BREAK_ARRAY" -> nodeBreakArrayOutcome(node);
            case "IDENTIFY_HERB" -> nodeIdentifyHerbOutcome(node);
            case "NEGOTIATE" -> nodeNegotiateOutcome(node);
            case "CHALLENGE" -> nodeChallengeOutcome(node);
            case "CAMP" -> nodeCampOutcome(node);
            case "REGISTER" -> nodeRegisterOutcome(node);
            case "ENTER_LOCATION" -> nodeEnterLocationOutcome(node);
            default -> throw new BusinessException("未知地点行动", "WORLD_ACTION_UNKNOWN");
        };
    }

    private ActionOutcome nodeScoutOutcome(MapNode node) {
        List<String> messages = new ArrayList<>();
        messages.add("你沿着" + nodeDisplayName(node) + "边缘侦查，确认此地风险约为 " + nodeRisk(node) + "。");
        List<String> encounterTags = encounterTags(node);
        if (!encounterTags.isEmpty()) {
            messages.add("敌踪：" + String.join("、", encounterTags) + "。建议先检查丹药、装备耐久和主修技能。");
        }
        String routeTarget = encounterTags.isEmpty() ? "" : battleRouteForNode(node, "WORLD_NODE");
        return new ActionOutcome(messages, JsonText.of("exp", Math.max(4, nodeSpirit(node) / 12)), "EXPLORE", "", "", routeTarget);
    }

    private ResourceDrop nodeGatherReward(MapNode node) {
        List<ResourceDrop> drops = nodeResourceDrops(node);
        if (drops.isEmpty()) {
            throw new BusinessException("此地暂未配置采集产物", "WORLD_GATHER_REWARD_MISSING");
        }
        return selectWeightedDrop(drops);
    }

    /** 节点采集/探幽物产定义：drop_rule(MAP_NODE, GATHER) 唯一数据源。 */
    private List<ResourceDrop> nodeResourceDrops(MapNode node) {
        if (node == null || node.getId() == null) {
            return List.of();
        }
        return mapNodeGatherDropProvider.enabledGatherDrops(node.getId()).stream()
                .map(drop -> new ResourceDrop(drop.itemCode(), drop.itemName(), drop.quantity(), drop.weight()))
                .toList();
    }

    private ResourceDrop selectWeightedDrop(List<ResourceDrop> drops) {
        int totalWeight = drops.stream()
                .mapToInt(ResourceDrop::weight)
                .sum();
        if (totalWeight <= 0) {
            return drops.get(0);
        }
        int cursor = ThreadLocalRandom.current().nextInt(totalWeight);
        for (ResourceDrop drop : drops) {
            cursor -= drop.weight();
            if (cursor < 0) {
                return drop;
            }
        }
        return drops.get(drops.size() - 1);
    }

    private ActionOutcome nodeSearchOutcome(MapNode node) {
        return new ActionOutcome(List.of("你细搜" + nodeDisplayName(node) + "，记录了一条适合后续事件链使用的地脉线索。"), JsonText.of("exp", 10L + nodeRisk(node) * 2L), "EXPLORE", "", "", "");
    }

    private ActionOutcome nodeTrackOutcome(MapNode node) {
        List<String> encounterTags = encounterTags(node);
        String enemy = encounterTags.isEmpty() ? "敌踪" : encounterTags.get(0);
        return new ActionOutcome(List.of("你沿着" + enemy + "留下的痕迹追踪，确认了可备战的遭遇位置。", "敌踪已转成斗法准备入口，建议先检查补给和撤退代价。"), "", "BATTLE", "", "", battleRouteForNode(node, "WORLD_NODE"));
    }

    private ActionOutcome nodeBreakArrayOutcome(MapNode node) {
        String target = nodeDisplayName(node);
        return new ActionOutcome(List.of("你推演" + target + "的灵力流向，找到了可避开正面冲突的入口。", "破阵结果已记录，可继续进入秘境、事件链或地点入口。"), JsonText.of("exp", 14L + nodeRisk(node) * 2L), "EXPLORE", "破阵发现", "有修士在" + target + "破解了阵纹。", nodeRouteTarget(node));
    }

    private ActionOutcome nodeIdentifyHerbOutcome(MapNode node) {
        List<String> resourceTags = resourceTags(node);
        String herb = resourceTags.stream().filter(tag -> tag.contains("草") || tag.contains("药") || tag.contains("木")).findFirst().orElse(resourceTags.isEmpty() ? "灵草" : resourceTags.get(0));
        return new ActionOutcome(List.of("你辨清了" + herb + "的药性和采摘时机。", "药性情报可用于炼丹准备、坊市求购和宗门灵田记录。"), JsonText.of("exp", 9L + nodeSpirit(node) / 12L), "EXPLORE", "", "", "/market");
    }

    private ActionOutcome nodeNegotiateOutcome(MapNode node) {
        return new ActionOutcome(List.of("你与" + nodeDisplayName(node) + "周边修士周旋，换到了一条交易或委托线索。", "交涉结果已指向坊市，后续可扩展为护送、议价或揭穿假货事件链。"), JsonText.of("exp", 7L + Math.max(0, nodeSpirit(node) / 20L)), "EXPLORE", "", "", "/market");
    }

    private ActionOutcome nodeChallengeOutcome(MapNode node) {
        List<String> encounterTags = encounterTags(node);
        String enemy = encounterTags.isEmpty() ? "拦路敌人" : encounterTags.get(0);
        String title = nodeRisk(node) >= 5 ? "高危地标出现敌踪" : "";
        String summary = title.isBlank() ? "" : "有修士在" + nodeDisplayName(node) + "锁定了" + enemy + "。";
        return new ActionOutcome(List.of("你锁定了" + enemy + "的活动范围。", "已为你标记战斗目标，世界会带入对应斗法目标。"), "", "BATTLE", title, summary, battleRouteForNode(node, "WORLD_NODE"));
    }

    private ActionOutcome nodeCampOutcome(MapNode node) {
        return new ActionOutcome(List.of("你在" + nodeDisplayName(node) + "扎营整备，补齐地图标记并记录补给缺口。"), JsonText.of("exp", Math.max(3, nodeSpirit(node) / 15)), "EXPLORE", "", "", "");
    }

    private ActionOutcome nodeRegisterOutcome(MapNode node) {
        List<String> parts = new ArrayList<>();
        List<String> resourceTags = resourceTags(node);
        List<String> encounterTags = encounterTags(node);
        if (!resourceTags.isEmpty()) parts.add("资源：" + String.join("、", resourceTags));
        if (!encounterTags.isEmpty()) parts.add("敌踪：" + String.join("、", encounterTags));
        if (isEnterableNode(node)) parts.add("地点：" + nodeTypeName(node.getNodeType()));
        return new ActionOutcome(List.of("你把" + nodeDisplayName(node) + "的发现整理成可共享记录。", parts.isEmpty() ? "暂无明确发现，记录仅作为地点复盘。" : "登记内容：" + String.join("；", parts) + "。"), "", "EXPLORE", "", "", "/sect");
    }

    private ActionOutcome nodeEnterLocationOutcome(MapNode node) {
        String location = nodeDisplayName(node);
        return new ActionOutcome(List.of("你进入" + location + "外围，记录了可供秘境、副业或城镇功能继续接入的入口。"), JsonText.of("exp", 12L + nodeRisk(node) * 3L), "EXPLORE", "进入" + location, "有修士抵达" + location + "。", nodeRouteTarget(node));
    }

    private String nodeActionDetailJson(MapNode node, String actionCode, ActionOutcome outcome) {
        try {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("nodeId", String.valueOf(node.getId()));
            detail.put("nodeName", nodeDisplayName(node));
            detail.put("nodeType", node.getNodeType() == null ? "" : node.getNodeType());
            detail.put("action", actionCode);
            detail.put("actionName", actionName(actionCode));
            detail.put("riskLevel", nodeRisk(node));
            detail.put("routeTarget", outcome.routeTarget());
            detail.put("messages", outcome.messages());
            return objectMapper.writeValueAsString(detail);
        } catch (Exception exception) {
            throw new BusinessException("地点行动记录生成失败", "WORLD_ACTION_DETAIL_INVALID");
        }
    }

    private GameResultCardResponse nodeResultCard(MapNode node, String actionCode, ActionOutcome outcome) {
        String resultType = switch (actionCode) {
            case "SCOUT", "TRACK", "CHALLENGE" -> "ENCOUNTER";
            case "GATHER", "IDENTIFY_HERB" -> "RESOURCE";
            case "SEARCH" -> "CLUE";
            case "BREAK_ARRAY", "ENTER_LOCATION" -> "SECRET_REALM";
            case "NEGOTIATE" -> "MARKET_SIGNAL";
            case "CAMP" -> "WOUND";
            case "REGISTER" -> "SECT_PROGRESS";
            default -> "NOTHING";
        };
        Map<String, Object> effects = new LinkedHashMap<>();
        effects.put("nodeId", node.getId());
        effects.put("nodeName", nodeDisplayName(node));
        effects.put("actionCode", actionCode);
        effects.put("riskLevel", nodeRisk(node));
        effects.put("nodeType", node.getNodeType() == null ? "" : node.getNodeType());
        effects.put("routeTarget", outcome.routeTarget());
        effects.put("rewardJson", outcome.rewardJson());
        effects.put("messages", outcome.messages());
        return new GameResultCardResponse(resultType, resultTypeName(resultType), actionTitle(actionCode), String.join("；", outcome.messages()), "WORLD_NODE", String.valueOf(node.getId()), nodeDisplayName(node), outcome.routeTarget(), new ArrayList<>(outcome.messages()), nodeLinkedSystems(node, actionCode), nodeFollowUpRoutes(actionCode, outcome.routeTarget()), effects, "WORLD_NODE:" + node.getId() + ":" + actionCode);
    }

    private void recordNodeIntelIfAny(Long playerId, MapNode node, String actionCode, ActionOutcome outcome) {
        List<String> resourceTags = resourceTags(node);
        List<String> encounterTags = encounterTags(node);
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("nodeId", node.getId());
        content.put("nodeName", nodeDisplayName(node));
        content.put("nodeType", node.getNodeType() == null ? "" : node.getNodeType());
        content.put("riskLevel", nodeRisk(node));
        content.put("summary", String.join("；", outcome.messages()));
        content.put("routeTarget", outcome.routeTarget());

        if (("SCOUT".equals(actionCode) || "TRACK".equals(actionCode)) && !encounterTags.isEmpty()) {
            content.put("encounters", String.join("、", encounterTags));
            content.put("npcTemplateId", npcTemplateIdForNode(node, "WORLD_NODE"));
            playerIntelService.record(playerId, "ENCOUNTER", "WORLD_NODE", node.getId() + ":" + actionCode, "发现敌踪：" + encounterTags.get(0), content, outcome.routeTarget(), LocalDateTime.now().plusDays(3));
            return;
        }
        if (("GATHER".equals(actionCode) || "IDENTIFY_HERB".equals(actionCode) || "REGISTER".equals(actionCode)) && !resourceTags.isEmpty()) {
            content.put("resources", String.join("、", resourceTags));
            playerIntelService.record(playerId, "IDENTIFY_HERB".equals(actionCode) ? "PROFESSION" : "RESOURCE", "WORLD_NODE", node.getId() + ":" + actionCode, "IDENTIFY_HERB".equals(actionCode) ? "辨明药性：" + resourceTags.get(0) : "发现资源：" + resourceTags.get(0), content, "IDENTIFY_HERB".equals(actionCode) ? "/market" : "/world", LocalDateTime.now().plusDays(3));
            return;
        }
        if (("SEARCH".equals(actionCode) || "BREAK_ARRAY".equals(actionCode) || "NEGOTIATE".equals(actionCode) || "ENTER_LOCATION".equals(actionCode)) && isEnterableNode(node)) {
            playerIntelService.record(playerId, "NEGOTIATE".equals(actionCode) ? "MARKET" : isSecretNode(node) ? "SECRET_REALM" : "CLUE", "WORLD_NODE", node.getId() + ":" + actionCode, "NEGOTIATE".equals(actionCode) ? "交涉线索：" + nodeDisplayName(node) : "发现地点：" + nodeDisplayName(node), content, "NEGOTIATE".equals(actionCode) ? "/market" : nodeRouteTarget(node).isBlank() ? "/world" : nodeRouteTarget(node), LocalDateTime.now().plusDays(3));
        }
    }

    private List<String> nodePreparationHints(MapNode node, String actionCode) {
        List<String> hints = new ArrayList<>();
        switch (actionCode) {
            case "SCOUT" -> hints.addAll(List.of("带罗盘或地图残片可提高线索质量", "优先确认敌踪，再决定是否挑战"));
            case "GATHER" -> hints.addAll(List.of("药锄、矿镐或采集工具可减少损耗", "材料可进入炼丹、炼器、制符或坊市求购"));
            case "SEARCH" -> hints.addAll(List.of("保留一次探索次数，避免线索过期", "发现事件链后可先整理补给再继续"));
            case "TRACK" -> hints.addAll(List.of("先查看敌踪情报，再决定是否进入斗法", "追踪会把模糊遭遇整理成战斗准备入口"));
            case "BREAK_ARRAY" -> hints.addAll(List.of("法修、阵盘和破阵符可以降低失败损耗", "破阵优先打开秘境、遗迹或非战斗分支"));
            case "IDENTIFY_HERB" -> hints.addAll(List.of("丹修和药锄更容易辨认药性", "药性情报可用于炼丹、坊市求购和宗门灵田"));
            case "NEGOTIATE" -> hints.addAll(List.of("交涉前预留灵石或宗门身份更稳", "交涉可转成交易、护送、委托或避免战斗"));
            case "CHALLENGE" -> hints.addAll(List.of("检查气血、灵力、丹药和装备耐久", "先侦查可把敌踪沉淀为情报"));
            case "CAMP" -> hints.addAll(List.of("适合在高风险地点行动前整理状态", "扎营会记录地点，方便后续回看"));
            case "REGISTER" -> hints.addAll(List.of("登记会把发现转成宗门、情报或市场可消费线索", "适合在采集、侦查或进入地点后补充公共进度"));
            case "ENTER_LOCATION" -> hints.addAll(List.of("进入前确认灵石、补给和可撤退路线", "地点入口可沉淀为秘境或市场情报"));
            default -> hints.add("按当前状态行动");
        }
        if (nodeRisk(node) >= 5) hints.add("当前地点风险较高，建议准备恢复丹药");
        return hints;
    }

    private List<String> nodeLinkedSystems(MapNode node, String actionCode) {
        return switch (actionCode) {
            case "SCOUT" -> List.of("情报", "战斗准备", "记录");
            case "GATHER" -> List.of("背包", "副业", "坊市");
            case "SEARCH" -> List.of("事件链", "秘境", "纪事");
            case "TRACK" -> List.of("斗法准备", "情报", "记录");
            case "BREAK_ARRAY" -> List.of("秘境", "路线", "事件链");
            case "IDENTIFY_HERB" -> List.of("炼丹", "坊市", "情报");
            case "NEGOTIATE" -> List.of("坊市", "委托", "社交");
            case "CHALLENGE" -> List.of("斗法", "战利品", "记录");
            case "CAMP" -> List.of("洞府", "状态", "地点日志");
            case "REGISTER" -> List.of("宗门", "情报", "市场");
            case "ENTER_LOCATION" -> List.of(nodeLocationSystem(node), "情报", "纪事");
            default -> List.of("世界");
        };
    }

    private List<String> nodeFailureRisks(MapNode node, String actionCode) {
        List<String> risks = new ArrayList<>();
        switch (actionCode) {
            case "GATHER" -> risks.add("可能只获得少量材料或消耗探索次数");
            case "SEARCH" -> risks.add("可能触发敌踪或得到不完整线索");
            case "TRACK" -> risks.add("追踪失败可能暴露行踪并提高战斗风险");
            case "BREAK_ARRAY" -> risks.add("破阵失败可能损耗灵力、符箓或打开危险分支");
            case "IDENTIFY_HERB" -> risks.add("辨药失败可能得到低品质材料或假药性");
            case "NEGOTIATE" -> risks.add("交涉失败可能提高价格或触发敌意");
            case "CHALLENGE" -> risks.addAll(List.of("失败可能产生伤势和耐久损耗", "战斗奖励只由真实斗法结算"));
            case "REGISTER" -> risks.add("登记本身风险低，但会公开部分发现信息");
            case "ENTER_LOCATION" -> risks.add("入口可能需要灵石或境界条件");
            default -> risks.add("失败损失较低，主要消耗时间");
        }
        if (nodeRisk(node) >= 5) risks.add("高风险地点可能放大失败损失");
        return risks;
    }

    private List<String> nodeFollowUpRoutes(String actionCode, String routeTarget) {
        List<String> routes = new ArrayList<>();
        routes.add("/inventory");
        if ("GATHER".equals(actionCode) || "IDENTIFY_HERB".equals(actionCode)) routes.add("/professions");
        if ("GATHER".equals(actionCode) || "SEARCH".equals(actionCode) || "IDENTIFY_HERB".equals(actionCode) || "NEGOTIATE".equals(actionCode)) routes.add("/market");
        if ("CHALLENGE".equals(actionCode) || "SCOUT".equals(actionCode) || "TRACK".equals(actionCode)) routes.add(routeTarget == null || routeTarget.isBlank() ? "/world?intent=ENCOUNTER" : routeTarget);
        if ("BREAK_ARRAY".equals(actionCode)) routes.add(routeTarget == null || routeTarget.isBlank() ? "/world?intent=SECRET_REALM" : routeTarget);
        if ("REGISTER".equals(actionCode)) routes.addAll(List.of("/sect", "/social"));
        if ("ENTER_LOCATION".equals(actionCode) && routeTarget != null && !routeTarget.isBlank()) routes.add(routeTarget);
        if ("CAMP".equals(actionCode)) routes.add("/facilities");
        return routes.stream().distinct().toList();
    }

    private boolean canBreakArray(MapNode node) {
        return node.getCapabilities() != null && (node.getCapabilities() & 1) != 0;
    }

    private boolean canIdentifyHerb(MapNode node, List<String> resourceTags) {
        String type = node.getNodeType() == null ? "" : node.getNodeType();
        return "FOREST".equals(type) || "HERB_FIELD".equals(type) || resourceTags.stream().anyMatch(tag -> tag.contains("草") || tag.contains("药") || tag.contains("木"));
    }

    private boolean canNegotiate(MapNode node) {
        return switch (node.getNodeType() == null ? "" : node.getNodeType()) {
            case "MARKET", "FERRY", "PORT", "SKY_CITY", "SECT" -> true;
            default -> false;
        };
    }

    private boolean canRegister(MapNode node, List<String> resourceTags, List<String> encounterTags) {
        return !resourceTags.isEmpty() || !encounterTags.isEmpty() || isEnterableNode(node);
    }

    private boolean hasSkillManualDrops(MapNode node) {
        if (node == null || node.getId() == null) {
            return false;
        }
        int count = dropRuleMapper.countEnabledRulesByOwnerAndChannel("MAP_NODE", node.getId(), "SKILL_MANUAL");
        return count > 0;
    }

    private boolean isEnterableNode(MapNode node) {
        return node.getCapabilities() != null && (node.getCapabilities() & 2) != 0;
    }

    private boolean isSecretNode(MapNode node) {
        return node.getCapabilities() != null && (node.getCapabilities() & 4) != 0;
    }

    private int nodeMaxDepth(MapNode node) {
        int base = 3 + nodeRisk(node) / 3;
        if (isSecretNode(node)) base += 1;
        return Math.min(6, Math.max(3, base));
    }

    private CoreEntry nodeCoreEntry(MapNode node) {
        List<String> encounterTags = encounterTags(node);
        if (isSecretNode(node)) {
            return new CoreEntry("深入秘境核心", "/secret-realm");
        }
        if (!encounterTags.isEmpty() || nodeRisk(node) >= 4) {
            return new CoreEntry("迎战地标守关", battleRouteForNode(node, "WORLD_NODE_CORE"));
        }
        String routeTarget = nodeRouteTarget(node);
        if (!routeTarget.isBlank()) {
            return new CoreEntry("深入" + nodeTypeName(node.getNodeType()), routeTarget);
        }
        return new CoreEntry("深掘地脉秘藏", "/world?intent=CLUE");
    }

    private String depthHint(int depth, int maxDepth, boolean fullyExplored, boolean conquered, CoreEntry entry) {
        if (conquered) {
            return "此地已征服，核心可再次挑战。";
        }
        if (fullyExplored) {
            return "此地已探明，可" + entry.label();
        }
        int remain = Math.max(1, maxDepth - depth);
        return "再探明 " + remain + " 处可解锁「" + entry.label() + "」";
    }

    private record CoreEntry(String label, String route) {
    }

    private String nodeLocationSystem(MapNode node) {
        return switch (node.getNodeType() == null ? "" : node.getNodeType()) {
            case "MARKET", "FERRY", "PORT", "SKY_CITY" -> "坊市";
            case "HERB_FIELD", "MINE", "RUINS", "CAVE", "VOID_RIFT", "ABYSS", "NECROPOLIS" -> "秘境";
            case "SECT" -> "宗门";
            default -> "地点";
        };
    }

    private int nodeRisk(MapNode node) {
        return Math.max(1, node.getDangerLevel() == null ? 1 : node.getDangerLevel());
    }

    private int nodeSpirit(MapNode node) {
        return Math.max(0, node.getSpiritDensity() == null ? 0 : node.getSpiritDensity());
    }

    private String nodeDisplayName(MapNode node) {
        return node.getName() == null || node.getName().isBlank() ? nodeTypeName(node.getNodeType()) : node.getName();
    }

    private String nodeRouteHint(MapNode node) {
        return switch (node.getNodeType() == null ? "" : node.getNodeType()) {
            case "FOREST", "HERB_FIELD" -> "丹修辨药更稳";
            case "MINE" -> "器修采矿更利";
            case "FERRY", "PORT", "REEF" -> "法修水行更顺";
            case "WASTELAND", "VOLCANO" -> "体修硬闯损耗更低";
            case "RUINS", "CAVE" -> "剑修破障更快";
            default -> "按当前状态行动";
        };
    }

    private String nodeRouteTarget(MapNode node) {
        return switch (node.getNodeType() == null ? "" : node.getNodeType()) {
            case "MARKET", "FERRY", "PORT", "SKY_CITY" -> "/market";
            case "MINE", "HERB_FIELD", "RUINS", "CAVE", "VOID_RIFT", "ABYSS", "NECROPOLIS" -> "/secret-realm";
            case "SECT" -> "/sect";
            default -> "";
        };
    }

    public Long battleNpcTemplateIdForSource(String sourceType, String sourceId) {
        return npcTemplateIdForNode(requireBattleSourceNode(sourceType, sourceId), sourceType);
    }

    public Long battleNpcTemplateIdForSource(Long playerId, String sourceType, String sourceId) {
        return battleNpcTemplateIdForSource(sourceType, sourceId);
    }

    public NpcTemplate battleNpcTemplateForSource(Long playerId, String sourceType, String sourceId) {
        MapNode node = requireBattleSourceNode(sourceType, sourceId);
        return scaledNpcTemplate(npcTemplateIdForNode(node, sourceType), node);
    }

    /** 按节点威胁度把指定模板缩放到目标战斗等级（世界节点核心与秘境守关战共用）。 */
    public NpcTemplate scaledNpcTemplate(Long npcTemplateId, MapNode node) {
        if (npcTemplateMapper == null) {
            throw new BusinessException("当前地标没有配置斗法目标", "BATTLE_SOURCE_NPC_NOT_FOUND");
        }
        NpcTemplate template = npcTemplateMapper.selectById(npcTemplateId);
        if (template == null) {
            throw new BusinessException("当前地标没有配置斗法目标", "BATTLE_SOURCE_NPC_NOT_FOUND");
        }
        return scaleNpcTemplateForNodeThreat(template, node);
    }

    public String battleSourceName(String sourceType, String sourceId) {
        return nodeDisplayName(requireBattleSourceNode(sourceType, sourceId));
    }

    private MapNode requireBattleSourceNode(String sourceType, String sourceId) {
        if (!"WORLD_NODE".equals(sourceType) && !"WORLD_NODE_CORE".equals(sourceType)) {
            throw new BusinessException("斗法来源无效", "BATTLE_SOURCE_INVALID");
        }
        if (sourceId == null || sourceId.isBlank()) {
            throw new BusinessException("斗法来源缺失", "BATTLE_SOURCE_REQUIRED");
        }
        Long nodeId;
        try {
            nodeId = Long.valueOf(sourceId);
        } catch (NumberFormatException exception) {
            throw new BusinessException("斗法来源无效", "BATTLE_SOURCE_INVALID");
        }
        MapNode node = mapNodeMapper.selectById(nodeId);
        if (node == null) {
            throw new BusinessException("斗法地标不存在", "BATTLE_SOURCE_NOT_FOUND");
        }
        return node;
    }

    private String battleRouteForNode(MapNode node, String sourceType) {
        return "/battle?sourceType=" + encodeRouteParam(sourceType)
                + "&sourceId=" + node.getId()
                + "&sourceName=" + encodeRouteParam(nodeDisplayName(node));
    }

    private String encodeRouteParam(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private Long npcTemplateIdForNode(MapNode node, String sourceType) {
        List<MapNodeNpcEncounter> encounters = npcEncounters(node.getId(), sourceType);
        if (encounters.isEmpty() && "WORLD_NODE_CORE".equals(sourceType)) {
            encounters = npcEncounters(node.getId(), "WORLD_NODE");
        }
        return selectEncounter(encounters)
                .map(MapNodeNpcEncounter::getNpcTemplateId)
                .orElseThrow(() -> new BusinessException("当前地标没有配置斗法目标", "BATTLE_SOURCE_NPC_NOT_FOUND"));
    }

    private NpcTemplate scaleNpcTemplateForNodeThreat(NpcTemplate template, MapNode node) {
        double perDanger = gameConfigService.doubleValue("monster.level.per_danger", 2.3);
        int levelBase = gameConfigService.intValue("monster.level.base", 0);
        int danger = node == null ? 0 : nodeRisk(node);
        int gTarget = MonsterThreatScaling.targetCombatLevel(danger, perDanger, levelBase);
        int gTemplate = MonsterThreatScaling.combatLevel(template.getRealm(), template.getRealmLevel());
        MonsterThreatScaling.ScaledStats stats = MonsterThreatScaling.scale(
                gTemplate, gTarget,
                nullToOne(template.getMaxHp()), nullToOne(template.getMaxMp()),
                nullToOne(template.getAttack()), nullToOne(template.getDefense()));
        NpcTemplate scaled = copyNpcTemplate(template);
        scaled.setRealm(stats.realm());
        scaled.setRealmLevel(stats.realmLevel());
        scaled.setMaxHp(stats.maxHp());
        scaled.setMaxMp(stats.maxMp());
        scaled.setAttack(stats.attack());
        scaled.setDefense(stats.defense());
        return scaled;
    }

    private int nullToOne(Integer value) {
        return value == null ? 1 : Math.max(1, value);
    }

    private NpcTemplate copyNpcTemplate(NpcTemplate source) {
        NpcTemplate copy = new NpcTemplate();
        copy.setId(source.getId());
        copy.setCode(source.getCode());
        copy.setName(source.getName());
        copy.setNpcType(source.getNpcType());
        copy.setRealm(source.getRealm());
        copy.setRealmLevel(source.getRealmLevel());
        copy.setMaxHp(source.getMaxHp());
        copy.setMaxMp(source.getMaxMp());
        copy.setAttack(source.getAttack());
        copy.setDefense(source.getDefense());
        copy.setDecisionTreeJson(source.getDecisionTreeJson());
        copy.setProfileText(source.getProfileText());
        copy.setOpeningLine(source.getOpeningLine());
        copy.setDefeatLine(source.getDefeatLine());
        copy.setVictoryLine(source.getVictoryLine());
        copy.setRespawnSeconds(source.getRespawnSeconds());
        copy.setCreatedAt(source.getCreatedAt());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private Optional<MapNodeNpcEncounter> selectEncounter(List<MapNodeNpcEncounter> encounters) {
        List<MapNodeNpcEncounter> positive = encounters.stream()
                .filter(encounter -> encounter.getWeight() != null && encounter.getWeight() > 0)
                .toList();
        if (positive.isEmpty()) {
            return Optional.empty();
        }
        int highestPriority = positive.stream()
                .map(MapNodeNpcEncounter::getPriority)
                .filter(priority -> priority != null)
                .max(Integer::compareTo)
                .orElse(0);
        List<MapNodeNpcEncounter> candidates = positive.stream()
                .filter(encounter -> (encounter.getPriority() == null ? 0 : encounter.getPriority()) == highestPriority)
                .toList();
        int totalWeight = candidates.stream().mapToInt(MapNodeNpcEncounter::getWeight).sum();
        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        for (MapNodeNpcEncounter candidate : candidates) {
            roll -= candidate.getWeight();
            if (roll < 0) {
                return Optional.of(candidate);
            }
        }
        return Optional.of(candidates.get(candidates.size() - 1));
    }

    private List<MapNodeNpcEncounter> npcEncounters(Long nodeId, String sourceType) {
        if (nodeId == null || sourceType == null || sourceType.isBlank()) return List.of();
        return mapNodeNpcEncounterMapper.selectList(new LambdaQueryWrapper<MapNodeNpcEncounter>()
                .eq(MapNodeNpcEncounter::getMapNodeId, nodeId)
                .eq(MapNodeNpcEncounter::getSourceType, sourceType)
                .eq(MapNodeNpcEncounter::getEnabled, 1)
                .orderByDesc(MapNodeNpcEncounter::getPriority)
                .orderByDesc(MapNodeNpcEncounter::getWeight)
                .orderByAsc(MapNodeNpcEncounter::getId));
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

    private String normalizeAction(String actionCode) {
        String value = actionCode == null ? "" : actionCode.trim().toUpperCase();
        return switch (value) {
            case "SCOUT", "GATHER", "SEARCH", "TRACK", "BREAK_ARRAY", "IDENTIFY_HERB", "NEGOTIATE", "CHALLENGE", "CAMP", "REGISTER", "ENTER_LOCATION" -> value;
            default -> throw new BusinessException("未知地点行动", "WORLD_ACTION_UNKNOWN");
        };
    }

    private String normalizeIntent(String intent) {
        String value = intent == null ? "" : intent.trim().toUpperCase();
        return switch (value) {
            case "RESOURCE", "CLUE", "ENCOUNTER", "PREPARE" -> value;
            default -> throw new BusinessException("未知行动意图", "WORLD_ACTION_INTENT_UNKNOWN");
        };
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

    private String repeatedActionMessage(String actionCode) {
        return "今日已在此地执行过" + actionName(actionCode) + "，地点日志保留结果，明日可再次获取收益。";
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

    private String actionTitle(String actionCode) {
        return switch (actionCode) {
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

    private String riskLabel(int riskLevel) {
        if (riskLevel >= 6) return "高风险";
        if (riskLevel >= 3) return "有风险";
        return "低风险";
    }

    /**
     * 获取境界序号（用于境界比较）
     *
     * @deprecated 使用 {@link com.xiuxian.game.player.service.PlayerService#realmIndex(String)} 替代
     */
    @Deprecated
    private int realmIndex(String realm) {
        return playerService.realmIndex(realm);
    }

    /**
     * 获取境界名称
     *
     * @deprecated 使用 {@link com.xiuxian.game.realm.service.RealmService#getRealmName(String)} 替代
     */
    @Deprecated
    private String realmName(String realm) {
        // TODO: 未来可直接使用 RealmService.getRealmName()
        return switch (realm == null ? "" : realm) {
            case "FOUNDATION" -> "筑基";
            case "GOLDEN_CORE" -> "金丹";
            case "NASCHANT_SOUL" -> "元婴";
            default -> "练气";
        };
    }

    private List<String> parseTags(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, STRING_LIST_TYPE);
        } catch (Exception exception) {
            return List.of();
        }
    }

    private List<String> resourceTags(MapNode node) {
        return mapNodeResourceTagMapper.selectTagsByMapNode(node.getId());
    }

    private List<String> encounterTags(MapNode node) {
        return mapNodeEncounterTagMapper.selectTagsByMapNode(node.getId());
    }

    private Map<String, Object> itemReward(String code, int quantity) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("code", code);
        item.put("quantity", quantity);
        return item;
    }

    private List<String> appendMessages(List<String> messages, List<String> append) {
        List<String> next = new ArrayList<>(messages);
        next.addAll(append);
        return next;
    }

    private record IntentActionSelection(String actionCode, String message) {
    }

    private record ResourceDrop(String itemCode, String itemName, int quantity, int weight) {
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

    private record NodeActionExecution(ActionOutcome outcome, boolean rewardAlreadyGranted) {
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
