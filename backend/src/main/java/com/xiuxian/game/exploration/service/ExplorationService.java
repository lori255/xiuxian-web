package com.xiuxian.game.exploration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.exploration.dto.ExploreChoiceResponse;
import com.xiuxian.game.exploration.dto.ExploreEventResponse;
import com.xiuxian.game.exploration.dto.ExploreIntelResponse;
import com.xiuxian.game.exploration.dto.ExploreResolveResponse;
import com.xiuxian.game.exploration.dto.ExploreStatusResponse;
import com.xiuxian.game.exploration.dto.ExploreSupplyResponse;
import com.xiuxian.game.exploration.dto.ExplorationHistoryResponse;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.entity.PlayerExplorationSession;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationSessionMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.player.service.SpiritRootProfile;
import com.xiuxian.game.progression.dto.GameResultCardResponse;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.WorldTile;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.WorldTileMapper;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExplorationService {
    private static final int DAILY_EXPLORE_LIMIT = 5;
    private static final int EXPLORE_COOLDOWN_SECONDS = 60;
    private static final int INTEL_COST_SPIRIT_STONE = 18;
    private static final int INTEL_RISK_REDUCTION = 12;
    private static final String CLEAR_TOXIN_PILL_CODE = "CLEAR_TOXIN_PILL";
    private static final int MAX_EXPLORE_SUPPLIES = 1;
    private static final int CLEAR_TOXIN_EXPLORE_RISK_REDUCTION = 8;

    private final ExplorationEventTemplateMapper eventTemplateMapper;
    private final PlayerExplorationSessionMapper sessionMapper;
    private final PlayerExplorationStateMapper stateMapper;
    private final MapRegionMapper mapRegionMapper;
    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final RewardService rewardService;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final GoalService goalService;
    private final RankingService rankingService;
    private final WorldService worldService;
    private final PlayerPositionMapper playerPositionMapper;
    private final MapNodeMapper mapNodeMapper;
    private final WorldTileMapper worldTileMapper;
    private final ExploreChoiceParser choiceParser;
    private final ObjectMapper objectMapper;
    private final RealtimeEventService realtimeEventService;

    public ExplorationService(
            ExplorationEventTemplateMapper eventTemplateMapper,
            PlayerExplorationSessionMapper sessionMapper,
            PlayerExplorationStateMapper stateMapper,
            MapRegionMapper mapRegionMapper,
            PlayerService playerService,
            PlayerMapper playerMapper,
            RewardService rewardService,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            GoalService goalService,
            RankingService rankingService,
            WorldService worldService,
            PlayerPositionMapper playerPositionMapper,
            MapNodeMapper mapNodeMapper,
            WorldTileMapper worldTileMapper,
            ExploreChoiceParser choiceParser,
            ObjectMapper objectMapper,
            RealtimeEventService realtimeEventService
    ) {
        this.eventTemplateMapper = eventTemplateMapper;
        this.sessionMapper = sessionMapper;
        this.stateMapper = stateMapper;
        this.mapRegionMapper = mapRegionMapper;
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.rewardService = rewardService;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.goalService = goalService;
        this.rankingService = rankingService;
        this.worldService = worldService;
        this.playerPositionMapper = playerPositionMapper;
        this.mapNodeMapper = mapNodeMapper;
        this.worldTileMapper = worldTileMapper;
        this.choiceParser = choiceParser;
        this.objectMapper = objectMapper;
        this.realtimeEventService = realtimeEventService;
    }

    public ExploreStatusResponse status(Long playerId) {
        playerService.requirePlayer(playerId);
        PlayerExplorationState state = ensureTodayState(playerId);
        boolean hasActiveSession = hasActiveSession(playerId);
        return toStatusResponse(state, hasActiveSession);
    }

    public List<ExplorationHistoryResponse> history(Long playerId) {
        playerService.requirePlayer(playerId);
        return sessionMapper.selectPage(Page.of(1, 50), new LambdaQueryWrapper<PlayerExplorationSession>()
                        .eq(PlayerExplorationSession::getPlayerId, playerId)
                        .orderByDesc(PlayerExplorationSession::getCreatedAt))
                .getRecords()
                .stream()
                .map(session -> new ExplorationHistoryResponse(
                        session.getId(),
                        session.getRegionId(),
                        session.getEventTemplateId(),
                        session.getStatus(),
                        session.getSelectedChoice(),
                        session.getResultJson(),
                        session.getCreatedAt(),
                        session.getResolvedAt()
                ))
                .toList();
    }

    @Transactional
    public ExploreIntelResponse buyIntel(Long playerId, Long regionId) {
        Player player = playerService.requirePlayer(playerId);        Long targetRegionId = targetRegionId(player, regionId);
        MapRegion region = mapRegionMapper.selectById(targetRegionId);
        if (region == null) {
            throw new BusinessException("探索区域不存在");
        }
        if (playerService.realmIndex(player.getRealm()) < playerService.realmIndex(region.getMinRealm())) {
            throw new BusinessException("境界不足，暂不能打听该区域情报");
        }
        int spent = playerMapper.spendSpiritStone(playerId, INTEL_COST_SPIRIT_STONE);
        if (spent != 1) {
            throw new BusinessException("灵石不足，无法打听情报");
        }
        PlayerExplorationState state = ensureTodayState(playerId);
        String rewardHint = buildRewardHint(targetRegionId);
        LocalDateTime expiresAt = LocalDate.now().plusDays(1).atStartOfDay();
        int updated = stateMapper.update(null, new UpdateWrapper<PlayerExplorationState>()
                .eq("player_id", playerId)
                .set("intel_region_id", targetRegionId)
                .set("intel_risk_reduction", INTEL_RISK_REDUCTION)
                .set("intel_reward_hint", rewardHint)
                .set("intel_expires_at", expiresAt));
        if (updated != 1) {
            throw new BusinessException("探索情报保存失败");
        }
        notifyExploreState(playerId);
        PlayerExplorationState refreshed = ensureTodayState(playerId);
        return new ExploreIntelResponse(
                targetRegionId,
                region.getName(),
                INTEL_COST_SPIRIT_STONE,
                INTEL_RISK_REDUCTION,
                rewardHint,
                expiresAt,
                toStatusResponse(refreshed, hasActiveSession(playerId))
        );
    }

    @Transactional
    public ExploreEventResponse start(Long playerId, Long regionId) {
        return start(playerId, regionId, null);
    }

    @Transactional
    public ExploreEventResponse start(Long playerId, Long regionId, List<String> supplyCodes, String requestedEventCode) {
        Player player = playerService.requirePlayer(playerId);        PlayerExplorationState state = ensureTodayState(playerId);
        validateStartAvailability(playerId, state);
        Long targetRegionId = targetRegionId(player, regionId);
        MapRegion region = mapRegionMapper.selectById(targetRegionId);
        if (region == null) {
            throw new BusinessException("探索区域不存在");
        }
        if (playerService.realmIndex(player.getRealm()) < playerService.realmIndex(region.getMinRealm())) {
            throw new BusinessException("境界不足，暂不能探索该区域");
        }
        List<ExplorationEventTemplate> events = eventTemplateMapper.selectList(new LambdaQueryWrapper<ExplorationEventTemplate>()
                .eq(ExplorationEventTemplate::getRegionId, targetRegionId)
                .eq(ExplorationEventTemplate::getEnabled, 1));
        if (events.isEmpty()) {
            throw new BusinessException("该区域暂无探索事件");
        }
        TileContext tileContext = currentTileContext(playerId);
        ExplorationEventTemplate event = pickEvent(events, tileContext, requestedEventCode);
        List<ExploreSupply> supplies = reserveExploreSupplies(playerId, supplyCodes);
        PlayerExplorationSession session = new PlayerExplorationSession();
        session.setId(IdWorker.getId());
        session.setPlayerId(playerId);
        session.setRegionId(targetRegionId);
        if (tileContext != null) {
            session.setTileId(tileContext.tileId());
            session.setTerrainType(tileContext.terrainType());
            session.setTileContextJson(tileContextJson(tileContext));
        }
        session.setSupplySnapshotJson(supplySnapshotJson(supplies));
        session.setEventTemplateId(event.getId());
        session.setStatus("ACTIVE");
        session.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        sessionMapper.insert(session);
        consumeExploreAttempt(state);
        PlayerExplorationState refreshedState = ensureTodayState(playerId);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.EXPLORE_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.INVENTORY_UPDATED);
        return toResponse(session.getId(), event, refreshedState, tileContext, supplies, player);
    }

    @Transactional
    public ExploreEventResponse start(Long playerId, Long regionId, List<String> supplyCodes) {
        return start(playerId, regionId, supplyCodes, null);
    }

    @Transactional
    public ExploreResolveResponse resolve(Long playerId, Long sessionId, String choiceCode) {
        Player player = playerService.requirePlayer(playerId);        PlayerExplorationSession session = resolveSessionForChoice(playerId, sessionId);
        if (session == null || !session.getPlayerId().equals(playerId)) {
            throw new BusinessException("探索会话不存在");
        }
        if (!"ACTIVE".equals(session.getStatus())) {
            throw new BusinessException("探索事件已结算");
        }
        if (session.getExpiresAt().isBefore(LocalDateTime.now())) {
            session.setStatus("EXPIRED");
            sessionMapper.updateById(session);
            throw new BusinessException("探索事件已过期");
        }
        ExplorationEventTemplate event = eventTemplateMapper.selectById(session.getEventTemplateId());
        if (event == null || !Integer.valueOf(1).equals(event.getEnabled())) {
            throw new BusinessException("探索事件不存在");
        }
        if (!event.getRegionId().equals(session.getRegionId())) {
            throw new BusinessException("探索会话区域异常");
        }
        ExploreChoiceSpec choice = choiceParser.find(event.getChoicesJson(), choiceCode);
        String label = choice.label();
        int claimed = sessionMapper.update(null, new UpdateWrapper<PlayerExplorationSession>()
                .eq("id", session.getId())
                .eq("player_id", playerId)
                .eq("status", "ACTIVE")
                .set("status", "RESOLVING")
                .set("selected_choice", choiceCode));
        if (claimed != 1) {
            throw new BusinessException("探索事件已结算");
        }

        long costSpiritStone = choice.costSpiritStone() == null ? 0L : choice.costSpiritStone();
        if (costSpiritStone > 0) {
            int spent = playerMapper.spendSpiritStone(playerId, costSpiritStone);
            if (spent != 1) {
                throw new BusinessException("灵石不足，无法选择该行动");
            }
        }

        PlayerExplorationState state = ensureTodayState(playerId);
        List<ExploreSupply> supplies = parseSupplySnapshot(session.getSupplySnapshotJson());
        int supplyRiskReduction = totalSupplyRiskReduction(supplies);
        SpiritRootProfile spiritRoot = explorationSpiritRoot(player);
        int rootRiskReduction = exploreBonusPercent(spiritRoot);
        int risk = adjustedRisk(choice.risk(), worldService.today(), state, session.getRegionId(), supplyRiskReduction + rootRiskReduction);
        int intelReduction = activeIntelReduction(state, session.getRegionId());
        if (intelReduction > 0) {
            clearIntel(playerId);
        }
        boolean success = ThreadLocalRandom.current().nextInt(100) >= risk;
        List<String> messages = new ArrayList<>();
        if (costSpiritStone > 0) {
            messages.add("消耗灵石 " + costSpiritStone);
        }
        if (intelReduction > 0) {
            messages.add("情报生效，风险降低 " + intelReduction + "%");
        }
        if (supplyRiskReduction > 0) {
            messages.add("探索补给生效，风险降低 " + supplyRiskReduction + "%");
        }
        if (rootRiskReduction > 0) {
            messages.add("灵根亲和生效，探索风险降低 " + rootRiskReduction + "%");
        }
        if (success) {
            messages.add("探索成功：" + label);
        } else {
            int damage = Math.max(8, risk / 2);
            int damaged = playerMapper.damageHpFloorOne(playerId, damage);
            if (damaged != 1) {
                throw new BusinessException("探索伤害保存失败");
            }
            messages.add(supplyRiskReduction > 0 ? "清灵丹护住心神，探索受阻但伤势被压低，气血损失 " + damage : "探索受阻，气血损失 " + damage);
        }

        RewardSummary reward = new RewardSummary(0, 0, List.of(), List.of());
        if (success && choice.hasReward()) {
            reward = rewardService.grant(
                    playerId,
                    choice.rewardJson(),
                    "EXPLORE",
                    event.getCode() + ":" + choiceCode,
                    explorationRewardMultiplier(spiritRoot)
            );
            messages.addAll(reward.messages());
        }
        List<String> narrative = buildNarrative(player, event, label, success, costSpiritStone, risk, reward, supplies);
        String resultJson;
        try {
            resultJson = objectMapper.writeValueAsString(new ExploreSessionResult(success, messages, narrative));
        } catch (Exception exception) {
            throw new BusinessException("探索结果保存失败");
        }
        int updated = sessionMapper.update(null, new UpdateWrapper<PlayerExplorationSession>()
                .eq("id", sessionId)
                .eq("player_id", playerId)
                .eq("status", "RESOLVING")
                .set("status", "RESOLVED")
                .set("result_json", resultJson)
                .set("resolved_at", LocalDateTime.now()));
        if (updated != 1) {
            throw new BusinessException("探索事件已结算");
        }
        goalService.recordAction(playerId, "EXPLORE", 1, explorationActionDetail(event, session, choice, choiceCode, success));
        rankingService.evict("explore");
        recordExploreChronicle(player, session, event, label, success, risk, reward);
        notifyExploreState(playerId);
        return new ExploreResolveResponse(event.getName(), label, success, narrative, messages, reward, playerService.profile(playerId), resultCard(session, event, label, success, narrative, messages, reward));
    }

    private void notifyExploreState(Long playerId) {
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.PLAYER_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.INVENTORY_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.GOALS_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.EXPLORE_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.RANKING_UPDATED);
    }

    private Long targetRegionId(Player player, Long requestedRegionId) {
        if (requestedRegionId != null) {
            return requestedRegionId;
        }
        if (player.getCurrentRegionId() != null) {
            return player.getCurrentRegionId();
        }
        return 2002L;
    }

    private TileContext currentTileContext(Long playerId) {
        PlayerPosition position = playerPositionMapper.selectById(playerId);
        if (position == null) {
            return null;
        }
        MapNode node = position.getCurrentNodeId() == null ? null : mapNodeMapper.selectById(position.getCurrentNodeId());
        WorldTile tile;
        if (node != null) {
            tile = tileForNode(node).orElse(null);
            if (tile == null) {
                return nodeOnlyContext(node);
            }
        } else {
            tile = position.getTileId() == null ? null : worldTileMapper.selectById(position.getTileId());
        }
        if (tile == null) {
            return null;
        }
        return new TileContext(
                tile.getId(),
                tile.getX(),
                tile.getY(),
                tile.getTerrainType() == null ? "" : tile.getTerrainType(),
                terrainName(tile.getTerrainType()),
                tile.getRiskLevel(),
                tile.getSpiritDensity(),
                tile.getSpecialLocationType() == null ? "" : tile.getSpecialLocationType(),
                specialLocationName(tile.getSpecialLocationType()),
                node == null ? null : node.getId(),
                node == null ? "" : node.getName(),
                node == null ? "" : node.getNodeType(),
                node == null ? "" : nodeTypeName(node.getNodeType()),
                node == null ? "" : node.getContinentName(),
                node == null ? "" : node.getZoneName(),
                node == null ? "" : node.getDescription(),
                tile.getResourceTagsJson() == null ? "[]" : tile.getResourceTagsJson(),
                tile.getEncounterTagsJson() == null ? "[]" : tile.getEncounterTagsJson()
        );
    }

    private TileContext nodeOnlyContext(MapNode node) {
        return new TileContext(
                null,
                null,
                null,
                "",
                "",
                null,
                null,
                "",
                "",
                node.getId(),
                node.getName() == null ? "" : node.getName(),
                node.getNodeType() == null ? "" : node.getNodeType(),
                nodeTypeName(node.getNodeType()),
                node.getContinentName() == null ? "" : node.getContinentName(),
                node.getZoneName() == null ? "" : node.getZoneName(),
                node.getDescription() == null ? "" : node.getDescription(),
                "[]",
                "[]"
        );
    }

    private Optional<WorldTile> tileForNode(MapNode node) {
        if (node.getAnchorTileId() != null) {
            WorldTile tile = worldTileMapper.selectById(node.getAnchorTileId());
            if (tile != null) {
                return Optional.of(tile);
            }
        }
        if (node.getRegionId() == null) {
            return Optional.empty();
        }
        List<WorldTile> candidates = worldTileMapper.selectList(new LambdaQueryWrapper<WorldTile>()
                .eq(WorldTile::getRegionId, node.getRegionId()));
        Comparator<WorldTile> ordering = Comparator
                .comparing((WorldTile tile) -> tile.getRiskLevel() == null ? Integer.MAX_VALUE : tile.getRiskLevel())
                .thenComparing(WorldTile::getId);
        return candidates.stream()
                .filter(tile -> nodeMatchesTile(node, tile))
                .min(ordering)
                .or(() -> candidates.stream().min(ordering));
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

    private List<String> parseTags(String json) {
        try {
            JsonNode root = objectMapper.readTree(json == null || json.isBlank() ? "[]" : json);
            if (!root.isArray()) {
                return List.of();
            }
            List<String> tags = new ArrayList<>();
            root.forEach(node -> tags.add(node.asText("")));
            return tags;
        } catch (Exception exception) {
            return List.of();
        }
    }

    private List<ExploreSupply> reserveExploreSupplies(Long playerId, List<String> supplyCodes) {
        if (supplyCodes == null || supplyCodes.isEmpty()) {
            return List.of();
        }
        List<String> normalizedCodes = supplyCodes.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.trim().toUpperCase())
                .distinct()
                .limit(MAX_EXPLORE_SUPPLIES)
                .toList();
        List<ExploreSupply> supplies = new ArrayList<>();
        for (String code : normalizedCodes) {
            if (!CLEAR_TOXIN_PILL_CODE.equals(code)) {
                throw new BusinessException("当前探索补给暂不支持携带：" + code);
            }
            ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                    .eq(ItemTemplate::getCode, code)
                    .eq(ItemTemplate::getEnabled, 1)
                    .last("LIMIT 1"));
            if (template == null || !"PILL".equals(template.getItemType())) {
                throw new BusinessException("探索补给不存在或不可携带");
            }
            PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                    .eq(PlayerItem::getPlayerId, playerId)
                    .eq(PlayerItem::getItemTemplateId, template.getId())
                    .gt(PlayerItem::getQuantity, 0)
                    .last("LIMIT 1"));
            if (owned == null || owned.getQuantity() == null || owned.getQuantity() < 1) {
                throw new BusinessException(template.getName() + "不足，无法携带");
            }
            int decremented = playerItemMapper.decrementQuantity(owned.getId(), playerId, 1);
            if (decremented != 1) {
                throw new BusinessException(template.getName() + "数量不足");
            }
            supplies.add(new ExploreSupply(template.getId(), template.getCode(), template.getName(), "CLARITY_GUARD", 1, CLEAR_TOXIN_EXPLORE_RISK_REDUCTION, "探索风险 -" + CLEAR_TOXIN_EXPLORE_RISK_REDUCTION + "%"));
        }
        return supplies;
    }

    private String supplySnapshotJson(List<ExploreSupply> supplies) {
        try {
            return objectMapper.writeValueAsString(supplies == null ? List.of() : supplies);
        } catch (Exception exception) {
            throw new BusinessException("探索补给保存失败");
        }
    }

    private List<ExploreSupply> parseSupplySnapshot(String snapshotJson) {
        if (snapshotJson == null || snapshotJson.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = objectMapper.readTree(snapshotJson);
            if (!root.isArray()) {
                return List.of();
            }
            List<ExploreSupply> supplies = new ArrayList<>();
            for (JsonNode item : root) {
                supplies.add(new ExploreSupply(
                        item.path("itemTemplateId").asLong(0L),
                        item.path("code").asText(""),
                        item.path("name").asText(""),
                        item.path("supplyType").asText(""),
                        item.path("quantity").asInt(1),
                        item.path("riskReduction").asInt(0),
                        item.path("effectText").asText("")
                ));
            }
            return supplies;
        } catch (Exception exception) {
            return List.of();
        }
    }

    private int totalSupplyRiskReduction(List<ExploreSupply> supplies) {
        return supplies == null ? 0 : supplies.stream().mapToInt(ExploreSupply::riskReduction).sum();
    }

    private BigDecimal explorationRewardMultiplier(SpiritRootProfile spiritRoot) {
        BigDecimal worldMultiplier = worldService.today().explorationRewardMultiplier() == null
                ? BigDecimal.ONE
                : worldService.today().explorationRewardMultiplier();
        int bonusPercent = Math.max(0, spiritRoot == null ? 0 : spiritRoot.exploreBonusPercent());
        if (bonusPercent <= 0) {
            return worldMultiplier;
        }
        return worldMultiplier.multiply(BigDecimal.valueOf(100L + bonusPercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
    }

    private List<ExploreSupplyResponse> toSupplyResponses(List<ExploreSupply> supplies) {
        if (supplies == null || supplies.isEmpty()) {
            return List.of();
        }
        return supplies.stream()
                .map(supply -> new ExploreSupplyResponse(supply.itemTemplateId(), supply.code(), supply.name(), supply.supplyType(), supply.quantity(), supply.riskReduction(), supply.effectText()))
                .toList();
    }

    private String tileContextJson(TileContext tileContext) {
        try {
            Map<String, Object> context = new LinkedHashMap<>();
            context.put("tileId", tileContext.tileId());
            context.put("x", tileContext.x());
            context.put("y", tileContext.y());
            context.put("terrainType", tileContext.terrainType());
            context.put("terrainName", tileContext.terrainName());
            context.put("riskLevel", tileContext.riskLevel());
            context.put("spiritDensity", tileContext.spiritDensity());
            context.put("specialLocationType", tileContext.specialLocationType());
            context.put("specialLocationName", tileContext.specialLocationName());
            context.put("resourceTagsJson", tileContext.resourceTagsJson());
            context.put("encounterTagsJson", tileContext.encounterTagsJson());
            return objectMapper.writeValueAsString(context);
        } catch (Exception exception) {
            throw new BusinessException("探索地块上下文保存失败");
        }
    }

    private String terrainName(String terrain) {
        return switch (terrain == null ? "" : terrain) {
            case "forest" -> "青木林";
            case "mountain" -> "金锋山";
            case "water" -> "碧水泽";
            case "wasteland" -> "炎荒地";
            case "ruins" -> "古遗迹";
            case "plain" -> "厚土原";
            case "town" -> "修士集镇";
            default -> "未知地形";
        };
    }

    private String specialLocationName(String type) {
        return switch (type == null ? "" : type) {
            case "TOWN" -> "修士集镇";
            case "SECRET_REALM" -> "秘境入口";
            case "MINE" -> "灵矿脉";
            case "HERB_FIELD" -> "灵草圃";
            case "RUINS" -> "古修遗迹";
            default -> "";
        };
    }

    private String nodeTypeName(String nodeType) {
        return switch (nodeType == null ? "" : nodeType) {
            case "MARKET" -> "坊市";
            case "FIELD" -> "野外地标";
            case "HERB_FIELD" -> "灵田";
            case "RUINS" -> "遗迹";
            case "CAVE" -> "洞府";
            default -> "地标";
        };
    }

    private String explorationActionDetail(ExplorationEventTemplate event, PlayerExplorationSession session, ExploreChoiceSpec choice, String choiceCode, boolean success) {
        try {
            String rewardItem = firstRewardItemCode(choice.rewardJson());
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("event", event.getCode());
            detail.put("eventType", event.getEventType());
            detail.put("regionId", String.valueOf(event.getRegionId()));
            detail.put("tileId", session.getTileId() == null ? "" : String.valueOf(session.getTileId()));
            detail.put("terrainType", session.getTerrainType() == null ? "" : session.getTerrainType());
            detail.put("choice", choiceCode);
            detail.put("success", String.valueOf(success));
            detail.put("rewardItem", rewardItem);
            return objectMapper.writeValueAsString(detail);
        } catch (Exception exception) {
            throw new BusinessException("探索行为记录保存失败");
        }
    }

    private String firstRewardItemCode(String rewardJson) {
        try {
            JsonNode root = objectMapper.readTree(rewardJson == null || rewardJson.isBlank() ? "{}" : rewardJson);
            JsonNode items = root.path("items");
            if (!items.isArray() || items.isEmpty()) {
                return "";
            }
            JsonNode code = items.get(0).path("code");
            return code.isTextual() ? code.asText("") : "";
        } catch (Exception exception) {
            return "";
        }
    }

    private void recordExploreChronicle(Player player, PlayerExplorationSession session, ExplorationEventTemplate event, String choiceLabel, boolean success, int risk, RewardSummary reward) {
        String title = success
                ? player.getNickname() + "完成" + event.getName()
                : player.getNickname() + "在" + event.getName() + "受阻";
        String content = success
                ? player.getNickname() + "选择“" + choiceLabel + "”，顺利化解" + event.getName() + "中的变数。"
                : player.getNickname() + "选择“" + choiceLabel + "”时遭遇反噬，只能暂且退走。";
        try {
            worldService.recordChronicle(
                    player.getId(),
                    success ? "EXPLORE_SUCCESS" : "EXPLORE_FAILED",
                    title,
                    content,
                    exploreChronicleMeta(session, event, choiceLabel, risk, success, reward)
            );
        } catch (Exception exception) {
            throw new BusinessException("世界纪事保存失败");
        }
    }

    private String exploreChronicleMeta(PlayerExplorationSession session, ExplorationEventTemplate event, String choiceLabel, int risk, boolean success, RewardSummary reward) throws Exception {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("eventCode", event.getCode());
        meta.put("eventType", event.getEventType());
        meta.put("regionId", event.getRegionId());
        meta.put("tileId", session.getTileId() == null ? "" : session.getTileId());
        meta.put("terrainType", session.getTerrainType() == null ? "" : session.getTerrainType());
        meta.put("choice", choiceLabel);
        meta.put("risk", risk);
        meta.put("success", success);
        meta.put("supplies", parseSupplySnapshot(session.getSupplySnapshotJson()).stream().map(ExploreSupply::name).toList());
        meta.put("rewardMessages", reward.messages());
        return objectMapper.writeValueAsString(meta);
    }

    private List<String> buildNarrative(Player player, ExplorationEventTemplate event, String choiceLabel, boolean success, long costSpiritStone, int risk, RewardSummary reward, List<ExploreSupply> supplies) {
        List<String> narrative = new ArrayList<>();
        narrative.add("你踏入" + event.getName() + "，压低气息观察四周。此地灵机浮动，" + event.getDescription());
        if (supplies != null && !supplies.isEmpty()) {
            narrative.add("行前备下的" + supplies.get(0).name() + "化作一线清气，替你压住瘴雾与杂念。");
        }
        if (costSpiritStone > 0) {
            narrative.add("你取出 " + costSpiritStone + " 枚灵石作引，换来一次更稳妥的机会。");
        } else if (risk >= 25) {
            narrative.add("这个选择并不稳妥，但若能把握住时机，收获也会更厚。");
        } else {
            narrative.add("你选择“" + choiceLabel + "”，让灵力沿经脉缓缓铺开，没有急于求成。");
        }

        if (success) {
            narrative.add(successNarrative(event.getEventType(), choiceLabel, player.getSpiritRoot()));
            String rewardLine = rewardLine(reward);
            if (!rewardLine.isBlank()) {
                narrative.add(rewardLine);
            }
        } else {
            narrative.add("风声忽然一沉，原本平顺的灵机被杂乱妖气冲散。你及时抽身，仍被余波震伤，只能记下此地变化，待下次准备更足再来。");
        }
        return narrative;
    }

    private String successNarrative(String eventType, String choiceLabel, String spiritRoot) {
        return switch (eventType) {
            case "GATHER" -> "你以" + spiritRoot + "灵根感应草木脉络，避开损伤根须的位置，将灵气完整收拢。";
            case "MERCHANT" -> "雾中行商看出你没有恶意，压低声音补了几句附近传闻，这笔交易比看上去更值。";
            case "RISK" -> "你沿着痕迹追到岔口，在妖气彻底聚拢前抓住破绽，完成了这次冒险。";
            default -> "你稳住心神完成“" + choiceLabel + "”，这次判断没有落空。";
        };
    }

    private String rewardLine(RewardSummary reward) {
        List<String> parts = new ArrayList<>();
        if (reward.exp() > 0) {
            parts.add("修为 +" + reward.exp());
        }
        if (reward.spiritStone() > 0) {
            parts.add("灵石 +" + reward.spiritStone());
        }
        if (!reward.items().isEmpty()) {
            parts.add("物品：" + String.join("、", reward.items()));
        }
        if (parts.isEmpty()) {
            return "";
        }
        return "尘埃落定后，你清点收获：" + String.join("，", parts) + "。";
    }

    private GameResultCardResponse resultCard(PlayerExplorationSession session, ExplorationEventTemplate event, String choiceLabel, boolean success, List<String> narrative, List<String> messages, RewardSummary reward) {
        List<String> highlights = new ArrayList<>();
        highlights.add("决断：" + choiceLabel);
        highlights.addAll(messages);
        List<String> routes = new ArrayList<>(List.of("/explore", "/world"));
        if (reward != null && (!reward.items().isEmpty() || reward.spiritStone() > 0)) {
            routes.add("/inventory");
            routes.add("/market");
        }
        if (reward != null && !reward.items().isEmpty()) {
            routes.add("/professions");
        }
        Map<String, Object> effects = new LinkedHashMap<>();
        effects.put("sessionId", session.getId());
        effects.put("eventCode", event.getCode());
        effects.put("choiceLabel", choiceLabel);
        effects.put("success", success);
        effects.put("rewardExp", reward == null ? 0 : reward.exp());
        effects.put("rewardSpiritStone", reward == null ? 0 : reward.spiritStone());
        effects.put("rewardItems", reward == null ? List.of() : reward.items());
        effects.put("messages", messages);
        return new GameResultCardResponse(
                success ? "RESOURCE" : "WOUND",
                success ? "探索结果" : "受阻结果",
                success ? "探索有成" : "探索受阻",
                narrative.isEmpty() ? String.join("；", messages) : String.join("；", narrative),
                "EXPLORE",
                String.valueOf(session.getId()),
                event.getName(),
                "/explore",
                highlights,
                List.of("探索", "情报", "记录"),
                routes.stream().distinct().toList(),
                effects,
                "EXPLORE:" + session.getId() + ":" + event.getCode()
        );
    }

    private ExplorationEventTemplate weightedPick(List<ExplorationEventTemplate> events, TileContext tileContext) {
        List<WeightedExplorationEvent> weightedEvents = events.stream()
                .map(event -> new WeightedExplorationEvent(event, eventWeight(event, tileContext)))
                .sorted((left, right) -> Integer.compare(right.weight(), left.weight()))
                .toList();
        if (weightedEvents.size() > 1 && weightedEvents.get(0).weight() > weightedEvents.get(1).weight()) {
            return weightedEvents.get(0).event();
        }
        int totalWeight = weightedEvents.stream().mapToInt(WeightedExplorationEvent::weight).sum();
        int cursor = ThreadLocalRandom.current().nextInt(totalWeight);
        for (WeightedExplorationEvent event : weightedEvents) {
            cursor -= event.weight();
            if (cursor < 0) {
                return event.event();
            }
        }
        return events.get(0);
    }

    private ExplorationEventTemplate pickEvent(List<ExplorationEventTemplate> events, TileContext tileContext, String requestedEventCode) {
        if (requestedEventCode == null || requestedEventCode.isBlank()) {
            return weightedPick(events, tileContext);
        }
        String normalizedCode = requestedEventCode.trim();
        return events.stream()
                .filter(event -> normalizedCode.equals(event.getCode()))
                .findFirst()
                .orElseThrow(() -> new BusinessException("指定探索事件不在当前区域"));
    }

    private int eventWeight(ExplorationEventTemplate event, TileContext tileContext) {
        int weight = Math.max(1, event.getWeight() == null ? 1 : event.getWeight());
        if (tileContext == null) {
            return weight;
        }
        int score = weight;
        String terrain = tileContext.terrainType();
        String eventCode = event.getCode() == null ? "" : event.getCode();
        String eventType = event.getEventType() == null ? "" : event.getEventType();
        if ("forest".equals(terrain) && (eventType.equals("GATHER") || eventCode.contains("HERB"))) {
            score += weight;
        }
        if ("water".equals(terrain) && (eventCode.contains("WATER") || eventCode.contains("POOL"))) {
            score += weight;
        }
        if ("mountain".equals(terrain) && (eventCode.contains("CAVE") || eventCode.contains("SEAL"))) {
            score += weight;
        }
        if ("ruins".equals(terrain) && eventCode.contains("RUINS")) {
            score += weight * 2;
        }
        if ("wasteland".equals(terrain) && (eventType.equals("RISK") || eventType.equals("TRAP"))) {
            score += weight;
        }
        if (tileContext.specialLocationType().equals("HERB_FIELD") && eventCode.contains("FIELD")) {
            score += weight;
        }
        if (tileContext.specialLocationType().equals("RUINS") && eventCode.contains("RUINS")) {
            score += weight * 2;
        }
        if (!"[]".equals(tileContext.encounterTagsJson()) && eventType.equals("RISK")) {
            score += Math.max(2, weight / 2);
        }
        if (!"[]".equals(tileContext.resourceTagsJson()) && eventType.equals("GATHER")) {
            score += Math.max(2, weight / 2);
        }
        return Math.max(1, score);
    }

    private PlayerExplorationState ensureTodayState(Long playerId) {
        LocalDate today = LocalDate.now();
        PlayerExplorationState state = stateMapper.selectById(playerId);
        if (state == null) {
            state = new PlayerExplorationState();
            state.setPlayerId(playerId);
            state.setStateDate(today);
            state.setDailyLimit(DAILY_EXPLORE_LIMIT);
            state.setUsedCount(0);
            stateMapper.insert(state);
            return state;
        }
        if (!today.equals(state.getStateDate())) {
            state.setStateDate(today);
            state.setDailyLimit(DAILY_EXPLORE_LIMIT);
            state.setUsedCount(0);
            state.setNextAvailableAt(null);
            state.setIntelRegionId(null);
            state.setIntelRiskReduction(0);
            state.setIntelRewardHint("");
            state.setIntelExpiresAt(null);
            stateMapper.updateById(state);
        }
        return state;
    }

    private void validateStartAvailability(Long playerId, PlayerExplorationState state) {
        if (hasActiveSession(playerId)) {
            throw new BusinessException("已有未结算的探索事件");
        }
        if (state.getUsedCount() >= state.getDailyLimit()) {
            throw new BusinessException("今日探索次数已用尽");
        }
        LocalDateTime now = LocalDateTime.now();
        if (state.getNextAvailableAt() != null && state.getNextAvailableAt().isAfter(now)) {
            long seconds = Math.max(1, Duration.between(now, state.getNextAvailableAt()).getSeconds());
            throw new BusinessException("探索冷却中，剩余 " + seconds + " 秒");
        }
    }

    private void consumeExploreAttempt(PlayerExplorationState state) {
        int updated = stateMapper.update(null, new UpdateWrapper<PlayerExplorationState>()
                .eq("player_id", state.getPlayerId())
                .eq("state_date", state.getStateDate())
                .eq("used_count", state.getUsedCount())
                .set("used_count", state.getUsedCount() + 1)
                .set("next_available_at", LocalDateTime.now().plusSeconds(EXPLORE_COOLDOWN_SECONDS)));
        if (updated != 1) {
            throw new BusinessException("探索状态已变化，请重试");
        }
    }

    private boolean hasActiveSession(Long playerId) {
        return sessionMapper.selectCount(new LambdaQueryWrapper<PlayerExplorationSession>()
                .eq(PlayerExplorationSession::getPlayerId, playerId)
                .eq(PlayerExplorationSession::getStatus, "ACTIVE")
                .gt(PlayerExplorationSession::getExpiresAt, LocalDateTime.now())) > 0;
    }

    private PlayerExplorationSession resolveSessionForChoice(Long playerId, Long sessionId) {
        PlayerExplorationSession session = sessionMapper.selectById(sessionId);
        if (session != null) {
            return session;
        }
        return sessionMapper.selectOne(new LambdaQueryWrapper<PlayerExplorationSession>()
                .eq(PlayerExplorationSession::getPlayerId, playerId)
                .eq(PlayerExplorationSession::getStatus, "ACTIVE")
                .gt(PlayerExplorationSession::getExpiresAt, LocalDateTime.now())
                .orderByDesc(PlayerExplorationSession::getCreatedAt)
                .last("LIMIT 1"));
    }

    private ExploreStatusResponse toStatusResponse(PlayerExplorationState state, boolean hasActiveSession) {
        LocalDateTime now = LocalDateTime.now();
        long cooldownSeconds = state.getNextAvailableAt() == null || !state.getNextAvailableAt().isAfter(now)
                ? 0
                : Duration.between(now, state.getNextAvailableAt()).getSeconds();
        TileContext tileContext = currentTileContext(state.getPlayerId());
        return new ExploreStatusResponse(
                state.getDailyLimit(),
                state.getUsedCount(),
                Math.max(0, state.getDailyLimit() - state.getUsedCount()),
                state.getNextAvailableAt(),
                Math.max(0, cooldownSeconds),
                hasActiveSession,
                tileContext == null ? null : tileContext.tileId(),
                tileContext == null ? "" : tileContext.terrainType(),
                tileContext == null ? "" : tileContext.terrainName(),
                tileContext == null ? null : tileContext.riskLevel(),
                tileContext == null ? null : tileContext.spiritDensity(),
                tileContext == null ? "" : tileContext.specialLocationName(),
                tileContext == null ? null : tileContext.nodeId(),
                tileContext == null ? "" : tileContext.nodeName(),
                tileContext == null ? "" : tileContext.nodeType(),
                tileContext == null ? "" : tileContext.nodeTypeName(),
                tileContext == null ? "" : tileContext.continentName(),
                tileContext == null ? "" : tileContext.zoneName(),
                tileContext == null ? "" : tileContext.nodeDescription(),
                activeIntelRegionId(state),
                activeIntelReduction(state, state.getIntelRegionId()),
                activeIntelRewardHint(state),
                activeIntelExpiresAt(state)
        );
    }

    private ExploreEventResponse toResponse(Long sessionId, ExplorationEventTemplate event, PlayerExplorationState state, TileContext tileContext, List<ExploreSupply> supplies, Player player) {
        int supplyRiskReduction = totalSupplyRiskReduction(supplies);
        int rootRiskReduction = exploreBonusPercent(explorationSpiritRoot(player));
        return new ExploreEventResponse(
                sessionId,
                event.getId(),
                event.getCode(),
                event.getRegionId(),
                tileContext == null ? null : tileContext.tileId(),
                tileContext == null ? "" : tileContext.terrainType(),
                tileContext == null ? "" : tileContext.terrainName(),
                tileContext == null ? null : tileContext.riskLevel(),
                tileContext == null ? null : tileContext.spiritDensity(),
                tileContext == null ? "" : tileContext.specialLocationName(),
                event.getName(),
                event.getEventType(),
                event.getDescription(),
                toSupplyResponses(supplies),
                parseChoices(event.getChoicesJson(), state, event.getRegionId(), supplyRiskReduction + rootRiskReduction)
        );
    }

    private List<ExploreChoiceResponse> parseChoices(String choicesJson, PlayerExplorationState explorationState, Long regionId) {
        return parseChoices(choicesJson, explorationState, regionId, 0);
    }

    private List<ExploreChoiceResponse> parseChoices(String choicesJson, PlayerExplorationState explorationState, Long regionId, int supplyRiskReduction) {
        WorldStateResponse state = worldService.today();
        return choiceParser.parse(choicesJson).stream()
                .map(choice -> new ExploreChoiceResponse(
                        choice.code(),
                        choice.label(),
                        adjustedRisk(choice.risk(), state, explorationState, regionId, supplyRiskReduction),
                        choice.costSpiritStone(),
                        choice.rewardJson()
                ))
                .toList();
    }

    private int adjustedRisk(int baseRisk) {
        return adjustedRisk(baseRisk, worldService.today());
    }

    private int adjustedRisk(int baseRisk, WorldStateResponse state) {
        return adjustedRisk(baseRisk, state, null, null);
    }

    private int adjustedRisk(int baseRisk, WorldStateResponse state, PlayerExplorationState explorationState, Long regionId) {
        return adjustedRisk(baseRisk, state, explorationState, regionId, 0);
    }

    private int adjustedRisk(int baseRisk, WorldStateResponse state, PlayerExplorationState explorationState, Long regionId, int supplyRiskReduction) {
        BigDecimal multiplier = state == null || state.explorationRiskMultiplier() == null
                ? BigDecimal.ONE
                : state.explorationRiskMultiplier();
        int reducedRisk = Math.max(0, Math.min(100, baseRisk) - activeIntelReduction(explorationState, regionId) - Math.max(0, supplyRiskReduction));
        return BigDecimal.valueOf(reducedRisk)
                .multiply(multiplier)
                .setScale(0, RoundingMode.HALF_UP)
                .max(BigDecimal.ZERO)
                .min(BigDecimal.valueOf(100))
                .intValue();
    }

    private SpiritRootProfile explorationSpiritRoot(Player player) {
        if (player == null || player.getSpiritRoot() == null || player.getSpiritRoot().isBlank()) {
            return null;
        }
        return SpiritRootProfile.of(player.getSpiritRoot());
    }

    private int exploreBonusPercent(SpiritRootProfile spiritRoot) {
        return Math.max(0, spiritRoot == null ? 0 : spiritRoot.exploreBonusPercent());
    }

    private int activeIntelReduction(PlayerExplorationState state, Long regionId) {
        if (state == null || regionId == null || state.getIntelRegionId() == null || !state.getIntelRegionId().equals(regionId)) {
            return 0;
        }
        if (state.getIntelExpiresAt() == null || !state.getIntelExpiresAt().isAfter(LocalDateTime.now())) {
            return 0;
        }
        return Math.max(0, state.getIntelRiskReduction() == null ? 0 : state.getIntelRiskReduction());
    }

    private Long activeIntelRegionId(PlayerExplorationState state) {
        return activeIntelReduction(state, state.getIntelRegionId()) > 0 ? state.getIntelRegionId() : null;
    }

    private String activeIntelRewardHint(PlayerExplorationState state) {
        return activeIntelReduction(state, state.getIntelRegionId()) > 0 ? state.getIntelRewardHint() : "";
    }

    private LocalDateTime activeIntelExpiresAt(PlayerExplorationState state) {
        return activeIntelReduction(state, state.getIntelRegionId()) > 0 ? state.getIntelExpiresAt() : null;
    }

    private void clearIntel(Long playerId) {
        stateMapper.update(null, new UpdateWrapper<PlayerExplorationState>()
                .eq("player_id", playerId)
                .set("intel_region_id", null)
                .set("intel_risk_reduction", 0)
                .set("intel_reward_hint", "")
                .set("intel_expires_at", null));
    }

    private String buildRewardHint(Long regionId) {
        List<ExplorationEventTemplate> events = eventTemplateMapper.selectList(new LambdaQueryWrapper<ExplorationEventTemplate>()
                .eq(ExplorationEventTemplate::getRegionId, regionId)
                .eq(ExplorationEventTemplate::getEnabled, 1));
        List<String> hints = new ArrayList<>();
        for (ExplorationEventTemplate event : events) {
            for (ExploreChoiceSpec choice : choiceParser.parse(event.getChoicesJson())) {
                String rewardJson = choice.rewardJson();
                if (rewardJson.contains("\"exp\"") || rewardJson.contains("exp")) {
                    hints.add("修为");
                }
                if (rewardJson.contains("\"spiritStone\"") || rewardJson.contains("spiritStone")) {
                    hints.add("灵石");
                }
                if (rewardJson.contains("\"items\"") || rewardJson.contains("items")) {
                    hints.add("物品");
                }
            }
        }
        return hints.stream().distinct().limit(3).reduce((left, right) -> left + " / " + right).orElse("暂无明确收益");
    }

    private record ExploreSessionResult(boolean success, List<String> messages, List<String> narrative) {
    }

    private record ExploreSupply(Long itemTemplateId, String code, String name, String supplyType, int quantity, int riskReduction, String effectText) {
    }

    private record TileContext(
            Long tileId,
            Integer x,
            Integer y,
            String terrainType,
            String terrainName,
            Integer riskLevel,
            Integer spiritDensity,
            String specialLocationType,
            String specialLocationName,
            Long nodeId,
            String nodeName,
            String nodeType,
            String nodeTypeName,
            String continentName,
            String zoneName,
            String nodeDescription,
            String resourceTagsJson,
            String encounterTagsJson
    ) {
    }

    private record WeightedExplorationEvent(ExplorationEventTemplate event, int weight) {
    }

}
