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
import com.xiuxian.game.exploration.dto.ExplorationHistoryResponse;
import com.xiuxian.game.exploration.entity.ExplorationEventTemplate;
import com.xiuxian.game.exploration.entity.PlayerExplorationSession;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.mapper.ExplorationEventTemplateMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationSessionMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExplorationService {
    private static final int DAILY_EXPLORE_LIMIT = 5;
    private static final int EXPLORE_COOLDOWN_SECONDS = 60;
    private static final int INTEL_COST_SPIRIT_STONE = 18;
    private static final int INTEL_RISK_REDUCTION = 12;

    private final ExplorationEventTemplateMapper eventTemplateMapper;
    private final PlayerExplorationSessionMapper sessionMapper;
    private final PlayerExplorationStateMapper stateMapper;
    private final MapRegionMapper mapRegionMapper;
    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final RewardService rewardService;
    private final GoalService goalService;
    private final RankingService rankingService;
    private final WorldService worldService;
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
            GoalService goalService,
            RankingService rankingService,
            WorldService worldService,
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
        this.goalService = goalService;
        this.rankingService = rankingService;
        this.worldService = worldService;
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
        Player player = playerService.requirePlayer(playerId);
        playerService.requireNotInCultivation(playerId);
        Long targetRegionId = regionId == null ? 2002L : regionId;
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
        Player player = playerService.requirePlayer(playerId);
        playerService.requireNotInCultivation(playerId);
        PlayerExplorationState state = ensureTodayState(playerId);
        validateStartAvailability(playerId, state);
        Long targetRegionId = regionId == null ? 2002L : regionId;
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
        ExplorationEventTemplate event = weightedPick(events);
        PlayerExplorationSession session = new PlayerExplorationSession();
        session.setId(IdWorker.getId());
        session.setPlayerId(playerId);
        session.setRegionId(targetRegionId);
        session.setEventTemplateId(event.getId());
        session.setStatus("ACTIVE");
        session.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        sessionMapper.insert(session);
        consumeExploreAttempt(state);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.EXPLORE_UPDATED);
        return toResponse(session.getId(), event, state);
    }

    @Transactional
    public ExploreResolveResponse resolve(Long playerId, Long sessionId, String choiceCode) {
        Player player = playerService.requirePlayer(playerId);
        playerService.requireNotInCultivation(playerId);
        PlayerExplorationSession session = sessionMapper.selectById(sessionId);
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
                .eq("id", sessionId)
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
        int risk = adjustedRisk(choice.risk(), worldService.today(), state, session.getRegionId());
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
        if (success) {
            messages.add("探索成功：" + label);
        } else {
            int damage = Math.max(8, risk / 2);
            int damaged = playerMapper.damageHpFloorOne(playerId, damage);
            if (damaged != 1) {
                throw new BusinessException("探索伤害保存失败");
            }
            messages.add("探索受阻，气血损失 " + damage);
        }

        RewardSummary reward = new RewardSummary(0, 0, List.of(), List.of());
        if (success && choice.hasReward()) {
            reward = rewardService.grant(
                    playerId,
                    choice.rewardJson(),
                    "EXPLORE",
                    event.getCode() + ":" + choiceCode,
                    worldService.today().explorationRewardMultiplier()
            );
            messages.addAll(reward.messages());
        }
        List<String> narrative = buildNarrative(player, event, label, success, costSpiritStone, risk, reward);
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
        goalService.recordAction(playerId, "EXPLORE", 1, explorationActionDetail(event, choice, choiceCode, success));
        rankingService.evict("explore");
        recordExploreChronicle(player, event, label, success, risk, reward);
        notifyExploreState(playerId);
        return new ExploreResolveResponse(event.getName(), label, success, narrative, messages, reward, playerService.profile(playerId));
    }

    private void notifyExploreState(Long playerId) {
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.PLAYER_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.INVENTORY_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.GOALS_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.EXPLORE_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.RANKING_UPDATED);
    }

    private String explorationActionDetail(ExplorationEventTemplate event, ExploreChoiceSpec choice, String choiceCode, boolean success) {
        try {
            String rewardItem = firstRewardItemCode(choice.rewardJson());
            return objectMapper.writeValueAsString(new ExploreActionDetail(
                    event.getCode(),
                    event.getEventType(),
                    String.valueOf(event.getRegionId()),
                    choiceCode,
                    String.valueOf(success),
                    rewardItem
            ));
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

    private void recordExploreChronicle(Player player, ExplorationEventTemplate event, String choiceLabel, boolean success, int risk, RewardSummary reward) {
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
                    objectMapper.writeValueAsString(java.util.Map.of(
                            "eventCode", event.getCode(),
                            "eventType", event.getEventType(),
                            "regionId", event.getRegionId(),
                            "choice", choiceLabel,
                            "risk", risk,
                            "success", success,
                            "rewardMessages", reward.messages()
                    ))
            );
        } catch (Exception exception) {
            throw new BusinessException("世界纪事保存失败");
        }
    }

    private List<String> buildNarrative(Player player, ExplorationEventTemplate event, String choiceLabel, boolean success, long costSpiritStone, int risk, RewardSummary reward) {
        List<String> narrative = new ArrayList<>();
        narrative.add("你踏入" + event.getName() + "，压低气息观察四周。此地灵机浮动，" + event.getDescription());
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

    private ExplorationEventTemplate weightedPick(List<ExplorationEventTemplate> events) {
        int totalWeight = events.stream().mapToInt(this::eventWeight).sum();
        int cursor = ThreadLocalRandom.current().nextInt(totalWeight);
        for (ExplorationEventTemplate event : events) {
            cursor -= eventWeight(event);
            if (cursor < 0) {
                return event;
            }
        }
        return events.get(0);
    }

    private int eventWeight(ExplorationEventTemplate event) {
        return Math.max(1, event.getWeight() == null ? 1 : event.getWeight());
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

    private ExploreStatusResponse toStatusResponse(PlayerExplorationState state, boolean hasActiveSession) {
        LocalDateTime now = LocalDateTime.now();
        long cooldownSeconds = state.getNextAvailableAt() == null || !state.getNextAvailableAt().isAfter(now)
                ? 0
                : Duration.between(now, state.getNextAvailableAt()).getSeconds();
        return new ExploreStatusResponse(
                state.getDailyLimit(),
                state.getUsedCount(),
                Math.max(0, state.getDailyLimit() - state.getUsedCount()),
                state.getNextAvailableAt(),
                Math.max(0, cooldownSeconds),
                hasActiveSession,
                activeIntelRegionId(state),
                activeIntelReduction(state, state.getIntelRegionId()),
                activeIntelRewardHint(state),
                activeIntelExpiresAt(state)
        );
    }

    private ExploreEventResponse toResponse(Long sessionId, ExplorationEventTemplate event, PlayerExplorationState state) {
        return new ExploreEventResponse(
                sessionId,
                event.getId(),
                event.getCode(),
                event.getRegionId(),
                event.getName(),
                event.getEventType(),
                event.getDescription(),
                parseChoices(event.getChoicesJson(), state, event.getRegionId())
        );
    }

    private List<ExploreChoiceResponse> parseChoices(String choicesJson, PlayerExplorationState explorationState, Long regionId) {
        WorldStateResponse state = worldService.today();
        return choiceParser.parse(choicesJson).stream()
                .map(choice -> new ExploreChoiceResponse(
                        choice.code(),
                        choice.label(),
                        adjustedRisk(choice.risk(), state, explorationState, regionId),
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
        BigDecimal multiplier = state == null || state.explorationRiskMultiplier() == null
                ? BigDecimal.ONE
                : state.explorationRiskMultiplier();
        int reducedRisk = Math.max(0, Math.min(100, baseRisk) - activeIntelReduction(explorationState, regionId));
        return BigDecimal.valueOf(reducedRisk)
                .multiply(multiplier)
                .setScale(0, RoundingMode.HALF_UP)
                .max(BigDecimal.ZERO)
                .min(BigDecimal.valueOf(100))
                .intValue();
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

    private record ExploreActionDetail(String event, String eventType, String regionId, String choice, String success, String rewardItem) {
    }
}
