package com.xiuxian.game.exploration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.exploration.dto.EventChainChoiceResponse;
import com.xiuxian.game.exploration.dto.EventChainResponse;
import com.xiuxian.game.exploration.entity.EventChainTemplate;
import com.xiuxian.game.exploration.entity.EventStepTemplate;
import com.xiuxian.game.exploration.entity.PlayerEventChain;
import com.xiuxian.game.exploration.mapper.EventChainTemplateMapper;
import com.xiuxian.game.exploration.mapper.EventStepTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerEventChainMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.dto.GameResultCardResponse;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.MapNodeResourceTagMapper;
import com.xiuxian.game.world.mapper.MapNodeEncounterTagMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventChainService {
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };

    private final EventChainTemplateMapper chainTemplateMapper;
    private final EventStepTemplateMapper stepTemplateMapper;
    private final PlayerEventChainMapper playerEventChainMapper;
    private final PlayerPositionMapper playerPositionMapper;
    private final MapNodeMapper mapNodeMapper;
    private final MapNodeResourceTagMapper mapNodeResourceTagMapper;
    private final MapNodeEncounterTagMapper mapNodeEncounterTagMapper;
    private final PlayerService playerService;
    private final DirectRewardGrantService directRewardGrantService;
    private final GoalService goalService;
    private final WorldService worldService;
    private final PlayerIntelService playerIntelService;
    private final ObjectMapper objectMapper;

    public EventChainService(
            EventChainTemplateMapper chainTemplateMapper,
            EventStepTemplateMapper stepTemplateMapper,
            PlayerEventChainMapper playerEventChainMapper,
            PlayerPositionMapper playerPositionMapper,
            MapNodeMapper mapNodeMapper,
            MapNodeResourceTagMapper mapNodeResourceTagMapper,
            MapNodeEncounterTagMapper mapNodeEncounterTagMapper,
            PlayerService playerService,
            DirectRewardGrantService directRewardGrantService,
            GoalService goalService,
            WorldService worldService,
            PlayerIntelService playerIntelService,
            ObjectMapper objectMapper
    ) {
        this.chainTemplateMapper = chainTemplateMapper;
        this.stepTemplateMapper = stepTemplateMapper;
        this.playerEventChainMapper = playerEventChainMapper;
        this.playerPositionMapper = playerPositionMapper;
        this.mapNodeMapper = mapNodeMapper;
        this.mapNodeResourceTagMapper = mapNodeResourceTagMapper;
        this.mapNodeEncounterTagMapper = mapNodeEncounterTagMapper;
        this.playerService = playerService;
        this.directRewardGrantService = directRewardGrantService;
        this.goalService = goalService;
        this.worldService = worldService;
        this.playerIntelService = playerIntelService;
        this.objectMapper = objectMapper;
    }

    public List<EventChainResponse> active(Long playerId) {
        playerService.requirePlayer(playerId);
        expireOldChains(playerId);
        ChainLocation location = currentLocation(playerId, false);
        if (location == null) {
            return List.of();
        }
        return playerEventChainMapper.selectList(new LambdaQueryWrapper<PlayerEventChain>()
                        .eq(PlayerEventChain::getPlayerId, playerId)
                        .eq(PlayerEventChain::getNodeId, location.node().getId())
                        .eq(PlayerEventChain::getStatus, "ACTIVE")
                        .gt(PlayerEventChain::getExpiresAt, LocalDateTime.now())
                        .orderByDesc(PlayerEventChain::getCreatedAt))
                .stream()
                .filter(chain -> location.node().getId().equals(chain.getNodeId()))
                .map(chain -> toResponse(chain, List.of(), null))
                .toList();
    }

    @Transactional
    public EventChainResponse start(Long playerId, String requestedChainCode) {
        Player player = playerService.requirePlayer(playerId);
        ChainLocation location = currentLocation(playerId, true);
        EventChainTemplate template = requestedChainCode == null || requestedChainCode.isBlank()
                ? matchTemplate(player, location)
                : requireEnabledTemplate(requestedChainCode);
        if (!templateMatchesLocation(template, location)) {
            throw new BusinessException("当前地标不满足该事件链触发条件");
        }
        if (playerService.realmIndex(player.getRealm()) < playerService.realmIndex(template.getMinRealm())) {
            throw new BusinessException("境界不足，暂不能触发该事件链");
        }
        ensureNoActiveChain(playerId, location.node().getId(), template.getCode());
        requireStep(template.getCode(), 1);
        PlayerEventChain chain = new PlayerEventChain();
        chain.setId(IdWorker.getId());
        chain.setPlayerId(playerId);
        chain.setNodeId(location.node().getId());
        chain.setChainCode(template.getCode());
        chain.setCurrentStep(1);
        chain.setStatus("ACTIVE");
        chain.setStateJson(chainStateJson(location, template));
        chain.setDiscoveredCluesJson("[]");
        chain.setExpiresAt(LocalDateTime.now().plusHours(6));
        playerEventChainMapper.insert(chain);
        worldService.recordChronicle(
                playerId,
                "EVENT_CHAIN_DISCOVERED",
                "发现" + template.getName(),
                "有修士在" + locationName(location) + "发现了可追踪的连续线索。",
                chainMeta(chain, template, location, List.of())
        );
        recordChainIntel(playerId, chain, template, location, "事件链已开启，可回世界追踪后续线索。", "/world?intent=CLUE");
        return toResponse(chain, List.of("发现事件链：" + template.getName()), resultCard(chain, template, location, "事件链已开启，可回世界追踪后续线索。", "/world?intent=CLUE", List.of("发现事件链：" + template.getName())));
    }

    @Transactional
    public EventChainResponse choose(Long playerId, Long chainId, String choiceCode) {
        return choose(playerId, chainId, choiceCode, null);
    }

    @Transactional
    public EventChainResponse choose(Long playerId, Long chainId, String choiceCode, Integer expectedStep) {
        PlayerEventChain chain = playerEventChainMapper.selectById(chainId);
        if (chain == null || !chain.getPlayerId().equals(playerId)) {
            throw new BusinessException("事件链不存在");
        }
        if (!"ACTIVE".equals(chain.getStatus())) {
            throw new BusinessException("事件链已结束");
        }
        if (chain.getExpiresAt().isBefore(LocalDateTime.now())) {
            chain.setStatus("EXPIRED");
            playerEventChainMapper.updateById(chain);
            throw new BusinessException("事件链已过期");
        }
        if (expectedStep != null && !expectedStep.equals(chain.getCurrentStep())) {
            throw new BusinessException("事件链步骤已变化，请刷新后重试");
        }
        EventChainTemplate template = requireEnabledTemplate(chain.getChainCode());
        EventStepTemplate step = requireStep(chain.getChainCode(), chain.getCurrentStep());
        JsonNode choice = findChoice(step, choiceCode);
        List<String> messages = new ArrayList<>();
        String effect = choice.path("effect").asText("CLUE");
        String choiceRouteTarget = choice.path("routeTarget").asText("");
        String clue = stepOutcomeClue(step);
        List<String> clues = parseStringList(chain.getDiscoveredCluesJson());
        if (!clue.isBlank()) {
            clues.add(clue);
            messages.add("获得线索：" + clue);
            playerIntelService.record(
                    playerId,
                    "EVENT_CHAIN",
                    "EVENT_CHAIN",
                    chain.getId() + ":" + chain.getCurrentStep(),
                    "线索：" + template.getName(),
                    Map.of(
                            "chainName", template.getName(),
                            "stepTitle", step.getTitle(),
                            "clue", clue,
                            "summary", step.getTitle() + "：" + clue,
                            "nodeId", chain.getNodeId() == null ? "" : chain.getNodeId()
                    ),
                    "/explore",
                    chain.getExpiresAt()
            );
        }
        JsonNode rewardNode = choice.path("reward");
        if (!rewardNode.isMissingNode() && rewardNode.isObject()) {
            RewardSummary reward = directRewardGrantService.grantRewardNode(playerId, "EVENT_CHAIN",
                    chain.getChainCode() + ":" + chain.getCurrentStep() + ":" + choiceCode, "Event chain choice reward", rewardNode);
            messages.addAll(reward.messages());
        }
        boolean finish = chain.getCurrentStep() >= template.getMaxSteps() || "BATTLE".equals(effect) || "MARKET".equals(effect);
        int nextStep = finish ? chain.getCurrentStep() : chain.getCurrentStep() + 1;
        String nextStatus = finish ? "COMPLETED" : "ACTIVE";
        int updated = playerEventChainMapper.update(null, new UpdateWrapper<PlayerEventChain>()
                .eq("id", chain.getId())
                .eq("player_id", playerId)
                .eq("status", "ACTIVE")
                .eq("current_step", chain.getCurrentStep())
                .set("current_step", nextStep)
                .set("status", nextStatus)
                .set("discovered_clues_json", writeStringList(clues))
                .set("completed_at", finish ? LocalDateTime.now() : null));
        if (updated != 1) {
            throw new BusinessException("事件链状态已变化，请重试");
        }
        chain.setCurrentStep(nextStep);
        chain.setStatus(nextStatus);
        chain.setDiscoveredCluesJson(writeStringList(clues));
        if (finish) {
            chain.setCompletedAt(LocalDateTime.now());
            messages.add("事件链完成：" + template.getName());
        }
        goalService.recordAction(playerId, "EXPLORE", 1, chainActionDetail(chain, template, step, choiceCode, effect));
        ChainLocation chainLocation = locationForChain(chain);
        String resultRouteTarget = finish ? completionRouteTarget(choiceRouteTarget, effect) : "/world?intent=CLUE";
        if (finish) {
            worldService.recordChronicle(
                    playerId,
                    "EVENT_CHAIN_COMPLETED",
                    "完成" + template.getName(),
                    "有修士完成了" + template.getName() + "的连续线索。",
                    chainMeta(chain, template, chainLocation, clues)
            );
            recordCompletedChainIntel(playerId, chain, template, chainLocation, choice, effect, resultRouteTarget);
        }
        return toResponse(chain, messages, resultCard(chain, template, chainLocation, String.join("；", messages), resultRouteTarget, clues));
    }

    private void expireOldChains(Long playerId) {
        playerEventChainMapper.selectList(new LambdaQueryWrapper<PlayerEventChain>()
                        .eq(PlayerEventChain::getPlayerId, playerId)
                        .eq(PlayerEventChain::getStatus, "ACTIVE")
                        .le(PlayerEventChain::getExpiresAt, LocalDateTime.now()))
                .forEach(chain -> {
                    chain.setStatus("EXPIRED");
                    playerEventChainMapper.updateById(chain);
                });
    }

    private void ensureNoActiveChain(Long playerId, Long nodeId, String chainCode) {
        Long count = playerEventChainMapper.selectCount(new LambdaQueryWrapper<PlayerEventChain>()
                .eq(PlayerEventChain::getPlayerId, playerId)
                .eq(PlayerEventChain::getNodeId, nodeId)
                .eq(PlayerEventChain::getChainCode, chainCode)
                .eq(PlayerEventChain::getStatus, "ACTIVE")
                .gt(PlayerEventChain::getExpiresAt, LocalDateTime.now()));
        if (count != null && count > 0) {
            throw new BusinessException("该地标已有进行中的事件链");
        }
    }

    private EventChainTemplate matchTemplate(Player player, ChainLocation location) {
        return chainTemplateMapper.selectList(new LambdaQueryWrapper<EventChainTemplate>()
                        .eq(EventChainTemplate::getEnabled, 1)
                .orderByAsc(EventChainTemplate::getId))
                .stream()
                .filter(template -> playerService.realmIndex(player.getRealm()) >= playerService.realmIndex(template.getMinRealm()))
                .filter(template -> templateMatchesLocation(template, location))
                .findFirst()
                .orElseThrow(() -> new BusinessException("当前地标暂无可触发事件链"));
    }

    private boolean templateMatchesLocation(EventChainTemplate template, ChainLocation location) {
        boolean terrainMatches = template.getTerrainTag() == null
                || template.getTerrainTag().isBlank()
                || terrainMatches(template.getTerrainTag(), location);
        return terrainMatches && triggerMatches(template, location);
    }

    private boolean triggerMatches(EventChainTemplate template, ChainLocation location) {
        try {
            JsonNode trigger = objectMapper.readTree(template.getTriggerJson());
            String special = trigger.path("specialLocation").asText("");
            if (!special.isBlank() && !specialMatches(special, location)) {
                return false;
            }
            String resourceTag = trigger.path("resourceTag").asText("");
            if (!resourceTag.isBlank() && !locationTags(location, true).contains(resourceTag)) {
                return false;
            }
            String encounterTag = trigger.path("encounterTag").asText("");
            return encounterTag.isBlank() || locationTags(location, false).contains(encounterTag);
        } catch (Exception exception) {
            return false;
        }
    }

    private boolean terrainMatches(String terrainTag, ChainLocation location) {
        String nodeType = location.node().getNodeType() == null ? "" : location.node().getNodeType();
        return switch (terrainTag) {
            case "town" -> "MARKET".equals(nodeType) || "PORT".equals(nodeType);
            case "water" -> "FERRY".equals(nodeType) || "PORT".equals(nodeType) || "MARSH".equals(nodeType)
                    || (isSeaNode(location.node()) && locationTags(location, true).stream().anyMatch(tag -> tag.contains("行商") || tag.contains("补给") || tag.contains("潮")));
            case "forest" -> "FOREST".equals(nodeType) || "HERB_FIELD".equals(nodeType);
            case "mountain" -> "MINE".equals(nodeType);
            case "wasteland" -> "WASTELAND".equals(nodeType);
            case "ruins" -> "RUINS".equals(nodeType);
            case "plain" -> "FIELD".equals(nodeType) || "CAVE".equals(nodeType);
            default -> false;
        };
    }

    private boolean specialMatches(String special, ChainLocation location) {
        String nodeType = location.node().getNodeType() == null ? "" : location.node().getNodeType();
        return switch (special) {
            case "TOWN" -> "MARKET".equals(nodeType) || "PORT".equals(nodeType);
            case "FERRY" -> "FERRY".equals(nodeType) || "PORT".equals(nodeType)
                    || (isSeaNode(location.node()) && locationTags(location, true).stream().anyMatch(tag -> tag.contains("行商") || tag.contains("补给") || tag.contains("潮")));
            case "HERB_FIELD" -> "HERB_FIELD".equals(nodeType);
            case "MINE" -> "MINE".equals(nodeType);
            case "RUINS" -> "RUINS".equals(nodeType);
            case "SECRET_REALM" -> "RUINS".equals(nodeType) || "CAVE".equals(nodeType);
            default -> special.equals(nodeType);
        };
    }

    private List<String> locationTags(ChainLocation location, boolean resources) {
        List<String> tags = resources
                ? mapNodeResourceTagMapper.selectTagsByMapNode(location.node().getId())
                : mapNodeEncounterTagMapper.selectTagsByMapNode(location.node().getId());
        return tags.stream().distinct().toList();
    }

    private boolean isSeaNode(MapNode node) {
        String text = String.join(" ",
                node.getContinentName() == null ? "" : node.getContinentName(),
                node.getZoneName() == null ? "" : node.getZoneName(),
                node.getName() == null ? "" : node.getName());
        return text.contains("海") || text.contains("潮") || text.contains("湾") || text.contains("港");
    }

    private ChainLocation currentLocation(Long playerId, boolean required) {
        PlayerPosition position = playerPositionMapper.selectById(playerId);
        if (position == null) {
            if (required) {
                throw new BusinessException("尚未定位地图地标");
            }
            return null;
        }
        MapNode node = position.getCurrentNodeId() == null ? null : mapNodeMapper.selectById(position.getCurrentNodeId());
        if (node == null) {
            if (required) {
                throw new BusinessException("尚未定位地图地标");
            }
            return null;
        }
        return new ChainLocation(node);
    }

    private ChainLocation locationForChain(PlayerEventChain chain) {
        MapNode node = chain.getNodeId() == null ? null : mapNodeMapper.selectById(chain.getNodeId());
        return new ChainLocation(node);
    }

    private String locationName(ChainLocation location) {
        if (location == null) {
            return "未知地标";
        }
        if (location.node() != null && location.node().getName() != null && !location.node().getName().isBlank()) {
            return location.node().getName();
        }
        return "未知地标";
    }

    private EventChainTemplate requireEnabledTemplate(String chainCode) {
        EventChainTemplate template = chainTemplateMapper.selectOne(new LambdaQueryWrapper<EventChainTemplate>()
                .eq(EventChainTemplate::getCode, chainCode)
                .eq(EventChainTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (template == null) {
            throw new BusinessException("事件链模板不存在");
        }
        return template;
    }

    private EventStepTemplate requireStep(String chainCode, int stepIndex) {
        EventStepTemplate step = stepTemplateMapper.selectOne(new LambdaQueryWrapper<EventStepTemplate>()
                .eq(EventStepTemplate::getChainCode, chainCode)
                .eq(EventStepTemplate::getStepIndex, stepIndex)
                .last("LIMIT 1"));
        if (step == null) {
            throw new BusinessException("事件链步骤不存在");
        }
        return step;
    }

    private JsonNode findChoice(EventStepTemplate step, String choiceCode) {
        for (JsonNode choice : readChoices(step.getChoicesJson())) {
            if (choice.path("code").asText("").equals(choiceCode)) {
                return choice;
            }
        }
        throw new BusinessException("事件链选项不存在");
    }

    private List<JsonNode> readChoices(String choicesJson) {
        try {
            JsonNode root = objectMapper.readTree(choicesJson);
            if (!root.isArray()) {
                return List.of();
            }
            List<JsonNode> choices = new ArrayList<>();
            root.forEach(choices::add);
            return choices;
        } catch (Exception exception) {
            throw new BusinessException("事件链选项配置错误");
        }
    }

    private String stepOutcomeClue(EventStepTemplate step) {
        try {
            return objectMapper.readTree(step.getOutcomeJson()).path("clue").asText("");
        } catch (Exception exception) {
            return "";
        }
    }

    private EventChainResponse toResponse(PlayerEventChain chain, List<String> messages, GameResultCardResponse resultCard) {
        EventChainTemplate template = requireEnabledTemplate(chain.getChainCode());
        EventStepTemplate step = "ACTIVE".equals(chain.getStatus())
                ? requireStep(chain.getChainCode(), chain.getCurrentStep())
                : lastStep(chain.getChainCode(), template.getMaxSteps());
        return new EventChainResponse(
                chain.getId(),
                chain.getChainCode(),
                template.getName(),
                chain.getNodeId(),
                chainNodeName(chain),
                chain.getCurrentStep(),
                template.getMaxSteps(),
                chain.getStatus(),
                step.getTitle(),
                step.getContent(),
                parseStringList(template.getLinkedSystemsJson()),
                parseStringList(chain.getDiscoveredCluesJson()),
                "ACTIVE".equals(chain.getStatus()) ? parseChoices(step) : List.of(),
                chain.getExpiresAt(),
                messages,
                resultCard
        );
    }

    private String chainNodeName(PlayerEventChain chain) {
        MapNode node = chain.getNodeId() == null ? null : mapNodeMapper.selectById(chain.getNodeId());
        return node == null ? "" : node.getName();
    }

    private GameResultCardResponse resultCard(PlayerEventChain chain, EventChainTemplate template, ChainLocation location, String summary, String routeTarget, List<String> highlights) {
        String normalizedRouteTarget = worldCenteredRoute(routeTarget);
        Map<String, Object> effects = new LinkedHashMap<>();
        effects.put("chainId", chain.getId());
        effects.put("chainCode", chain.getChainCode());
        effects.put("currentStep", chain.getCurrentStep());
        effects.put("status", chain.getStatus());
        effects.put("nodeId", location == null || location.node() == null ? null : location.node().getId());
        effects.put("nodeName", location == null || location.node() == null ? "" : location.node().getName());
        effects.put("discoveredClues", parseStringList(chain.getDiscoveredCluesJson()));
        effects.put("routeTarget", normalizedRouteTarget);
        return new GameResultCardResponse(
                "CLUE",
                "事件链结果",
                template.getName(),
                summary,
                "EVENT_CHAIN",
                String.valueOf(chain.getId()),
                template.getName(),
                normalizedRouteTarget,
                highlights,
                parseStringList(template.getLinkedSystemsJson()),
                List.of("/world?intent=CLUE", "/world", "/world?intent=ENCOUNTER", "/market"),
                effects,
                "EVENT_CHAIN:" + chain.getId() + ":" + chain.getCurrentStep()
        );
    }

    private EventStepTemplate lastStep(String chainCode, int maxSteps) {
        return requireStep(chainCode, Math.max(1, maxSteps));
    }

    private List<EventChainChoiceResponse> parseChoices(EventStepTemplate step) {
        return readChoices(step.getChoicesJson()).stream()
                .map(choice -> new EventChainChoiceResponse(
                        choice.path("code").asText(""),
                        choice.path("label").asText(""),
                        choice.path("risk").asInt(0),
                        choice.path("effect").asText("CLUE"),
                        worldCenteredRoute(choice.path("routeTarget").asText("")),
                        choice.path("reward").isObject() ? choice.path("reward").toString() : "{}"
                ))
                .toList();
    }

    private String chainStateJson(ChainLocation location, EventChainTemplate template) {
        try {
            Map<String, Object> state = new LinkedHashMap<>();
            state.put("nodeId", location.node().getId());
            state.put("nodeName", location.node().getName());
            state.put("nodeType", location.node().getNodeType());
            state.put("chainCode", template.getCode());
            state.put("startedAt", LocalDateTime.now().toString());
            return objectMapper.writeValueAsString(state);
        } catch (Exception exception) {
            throw new BusinessException("事件链状态保存失败");
        }
    }

    private String chainActionDetail(PlayerEventChain chain, EventChainTemplate template, EventStepTemplate step, String choiceCode, String effect) {
        try {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("chainCode", template.getCode());
            detail.put("chainName", template.getName());
            detail.put("nodeId", chain.getNodeId() == null ? "" : chain.getNodeId());
            detail.put("step", step.getStepIndex());
            detail.put("choice", choiceCode);
            detail.put("effect", effect);
            detail.put("status", chain.getStatus());
            return objectMapper.writeValueAsString(detail);
        } catch (Exception exception) {
            throw new BusinessException("事件链行为记录保存失败");
        }
    }

    private String chainMeta(PlayerEventChain chain, EventChainTemplate template, ChainLocation location, List<String> clues) {
        try {
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("chainCode", template.getCode());
            meta.put("nodeId", chain.getNodeId() == null ? "" : chain.getNodeId());
            meta.put("nodeName", location == null || location.node() == null ? "" : location.node().getName());
            meta.put("nodeType", location == null || location.node() == null ? "" : location.node().getNodeType());
            meta.put("status", chain.getStatus());
            meta.put("clues", clues);
            return objectMapper.writeValueAsString(meta);
        } catch (Exception exception) {
            return "{}";
        }
    }

    private void recordChainIntel(Long playerId, PlayerEventChain chain, EventChainTemplate template, ChainLocation location, String summary, String routeTarget) {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("chainName", template.getName());
        content.put("summary", summary);
        content.put("nodeId", chain.getNodeId() == null ? "" : chain.getNodeId());
        content.put("nodeName", location == null || location.node() == null || location.node().getName() == null ? "" : location.node().getName());
        content.put("nodeType", location == null || location.node() == null ? "" : location.node().getNodeType());
        playerIntelService.record(
                playerId,
                "EVENT_CHAIN",
                "EVENT_CHAIN",
                String.valueOf(chain.getId()),
                "事件线索：" + template.getName(),
                content,
                routeTarget,
                chain.getExpiresAt()
        );
    }

    private void recordCompletedChainIntel(
            Long playerId,
            PlayerEventChain chain,
            EventChainTemplate template,
            ChainLocation location,
            JsonNode choice,
            String effect,
            String routeTarget
    ) {
        String summary = completionSummary(template, choice.path("label").asText("线索已处理"), effect);
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("chainName", template.getName());
        content.put("choiceLabel", choice.path("label").asText(""));
        content.put("effect", effect);
        content.put("status", chain.getStatus());
        content.put("summary", summary);
        content.put("nodeId", chain.getNodeId() == null ? "" : chain.getNodeId());
        content.put("nodeName", location == null || location.node() == null || location.node().getName() == null ? "" : location.node().getName());
        content.put("nodeType", location == null || location.node() == null ? "" : location.node().getNodeType());
        playerIntelService.record(
                playerId,
                "EVENT_CHAIN",
                "EVENT_CHAIN",
                chain.getId() + ":completed",
                "完成线索：" + template.getName(),
                content,
                routeTarget,
                chain.getExpiresAt()
        );
    }

    private String completionSummary(EventChainTemplate template, String choiceLabel, String effect) {
        String next = switch (effect == null ? "" : effect) {
            case "MARKET" -> "行情已经入册，可前往坊市查看后续流通。";
            case "SECT" -> "线索已经交给宗门，可前往宗门接续处理。";
            case "SECRET_REALM" -> "入口已经稳定，可前往秘境继续推进。";
            case "BATTLE" -> "敌踪已经坐实，可前往战斗准备应对。";
            case "REWARD" -> "收获已经归拢，可按线索继续安排修行。";
            default -> "后续线索已经归档，可继续查看近期情报。";
        };
        return template.getName() + "完成：" + choiceLabel + "。" + next;
    }

    private String completionRouteTarget(String routeTarget, String effect) {
        if (routeTarget != null && !routeTarget.isBlank()) {
            return worldCenteredRoute(routeTarget);
        }
        return switch (effect == null ? "" : effect) {
            case "MARKET" -> "/market";
            case "SECT" -> "/sect";
            case "SECRET_REALM" -> "/world?intent=SECRET_REALM";
            case "BATTLE" -> "/world?intent=ENCOUNTER";
            default -> "/world?intent=CLUE";
        };
    }

    private String worldCenteredRoute(String route) {
        if (route == null || route.isBlank()) return route;
        String trimmed = route.trim();
        if (trimmed.equals("/battle") || trimmed.startsWith("/battle?npc=")) return "/world?intent=ENCOUNTER";
        if (trimmed.equals("/explore")) return "/world?intent=CLUE";
        if (trimmed.equals("/secret-realm")) return "/world?intent=SECRET_REALM";
        return trimmed;
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, STRING_LIST_TYPE);
        } catch (Exception exception) {
            return List.of();
        }
    }

    private String writeStringList(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (Exception exception) {
            throw new BusinessException("事件链线索保存失败");
        }
    }

    private record ChainLocation(MapNode node) {
    }
}
