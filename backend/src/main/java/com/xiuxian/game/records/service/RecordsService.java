package com.xiuxian.game.records.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.exploration.entity.PlayerExplorationSession;
import com.xiuxian.game.exploration.mapper.PlayerExplorationSessionMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItemUseLog;
import com.xiuxian.game.inventory.entity.RewardRecord;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemUseLogMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.meta.service.DisplayNameService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.entity.PlayerActionLog;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.progression.dto.GameResultCardResponse;
import com.xiuxian.game.records.dto.TimelineRecordResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class RecordsService {

    private final PlayerService playerService;
    private final RewardRecordMapper rewardRecordMapper;
    private final BattleRecordMapper battleRecordMapper;
    private final PlayerExplorationSessionMapper explorationSessionMapper;
    private final PlayerItemUseLogMapper itemUseLogMapper;
    private final PlayerActionLogMapper actionLogMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final DisplayNameService displayNameService;
    private final GameConfigService gameConfigService;

    public RecordsService(
            PlayerService playerService,
            RewardRecordMapper rewardRecordMapper,
            BattleRecordMapper battleRecordMapper,
            PlayerExplorationSessionMapper explorationSessionMapper,
            PlayerItemUseLogMapper itemUseLogMapper,
            PlayerActionLogMapper actionLogMapper,
            ItemTemplateMapper itemTemplateMapper,
            DisplayNameService displayNameService,
            GameConfigService gameConfigService
    ) {
        this.playerService = playerService;
        this.rewardRecordMapper = rewardRecordMapper;
        this.battleRecordMapper = battleRecordMapper;
        this.explorationSessionMapper = explorationSessionMapper;
        this.itemUseLogMapper = itemUseLogMapper;
        this.actionLogMapper = actionLogMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.displayNameService = displayNameService;
        this.gameConfigService = gameConfigService;
    }

    private long perSourceLimit() {
        return gameConfigService.requiredPositiveInt("records.per_source_limit");
    }

    private int timelineLimit() {
        return gameConfigService.requiredPositiveInt("records.timeline_limit");
    }

    public List<TimelineRecordResponse> timeline(Long playerId) {
        playerService.requirePlayer(playerId);
        List<TimelineRecordResponse> records = new ArrayList<>();
        appendRewards(playerId, records);
        appendBattles(playerId, records);
        appendExploration(playerId, records);
        appendItemUses(playerId, records);
        appendActions(playerId, records);
        return records.stream()
                .sorted(Comparator.comparing(TimelineRecordResponse::createdAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .limit(timelineLimit())
                .toList();
    }

    private void appendRewards(Long playerId, List<TimelineRecordResponse> records) {
        rewardRecordMapper.selectPage(Page.of(1, perSourceLimit()), new LambdaQueryWrapper<RewardRecord>()
                        .eq(RewardRecord::getPlayerId, playerId)
                        .orderByDesc(RewardRecord::getCreatedAt))
                .getRecords()
                .forEach(record -> records.add(new TimelineRecordResponse(
                        "reward:" + record.getId(),
                        "REWARD",
                        "获得奖励",
                        displayNameService.sourceTypeLabel(record.getSourceType()) + " · " + displayNameService.sourceLabel(record.getSourceType(), record.getSourceId()),
                        record.getRewardJson(),
                        record.getCreatedAt(),
                        resultCard("REWARD", "奖励记录", "获得奖励", displayNameService.sourceLabel(record.getSourceType(), record.getSourceId()), record.getSourceType(), record.getSourceId(), record.getRewardJson(), List.of(displayNameService.sourceTypeLabel(record.getSourceType())), List.of("/inventory", "/market"))
                )));
    }

    private void appendBattles(Long playerId, List<TimelineRecordResponse> records) {
        battleRecordMapper.selectPage(Page.of(1, perSourceLimit()), new LambdaQueryWrapper<BattleRecord>()
                        .eq(BattleRecord::getAttackerId, playerId)
                        .orderByDesc(BattleRecord::getCreatedAt))
                .getRecords()
                .forEach(record -> records.add(new TimelineRecordResponse(
                        "battle:" + record.getId(),
                        "BATTLE",
                        "战斗记录",
                        record.getWinnerId() == null ? "战败" : "胜利",
                        record.getBattleLogJson(),
                        record.getCreatedAt(),
                        resultCard("BATTLE", "战斗记录", record.getWinnerId() == null ? "战斗失败" : "战斗胜利", record.getWinnerId() == null ? "战斗受挫，建议回世界地标重新备战。" : "战斗完成，战利品和记录已归档。", "BATTLE", String.valueOf(record.getId()), record.getBattleLogJson(), List.of("斗法", "战利品", "记录"), List.of("/world?intent=ENCOUNTER", "/records"))
                )));
    }

    private void appendExploration(Long playerId, List<TimelineRecordResponse> records) {
        explorationSessionMapper.selectPage(Page.of(1, perSourceLimit()), new LambdaQueryWrapper<PlayerExplorationSession>()
                        .eq(PlayerExplorationSession::getPlayerId, playerId)
                        .orderByDesc(PlayerExplorationSession::getCreatedAt))
                .getRecords()
                .forEach(session -> records.add(new TimelineRecordResponse(
                        "explore:" + session.getId(),
                        "EXPLORE",
                        "探索记录",
                        displayNameService.statusLabel(session.getStatus()) + (session.getSelectedChoice() == null ? "" : " · 已决断"),
                        session.getResultJson(),
                        session.getResolvedAt() == null ? session.getCreatedAt() : session.getResolvedAt(),
                        resultCard("EXPLORE", "探索记录", "探索记录", displayNameService.statusLabel(session.getStatus()) + (session.getSelectedChoice() == null ? "" : " · 已决断"), "EXPLORE", String.valueOf(session.getId()), session.getResultJson(), List.of("探索", "情报", "记录"), List.of("/world?intent=CLUE", "/world"))
                )));
    }

    private void appendItemUses(Long playerId, List<TimelineRecordResponse> records) {
        itemUseLogMapper.selectPage(Page.of(1, perSourceLimit()), new LambdaQueryWrapper<PlayerItemUseLog>()
                        .eq(PlayerItemUseLog::getPlayerId, playerId)
                        .orderByDesc(PlayerItemUseLog::getCreatedAt))
                .getRecords()
                .forEach(log -> {
                    ItemTemplate template = itemTemplateMapper.selectById(log.getItemTemplateId());
                    String itemName = template == null ? "未知物品" : template.getName();
                    records.add(new TimelineRecordResponse(
                            "item:" + log.getId(),
                            "ITEM_USE",
                            "服用" + itemName,
                            "数量 x" + log.getQuantity(),
                            log.getEffectResultJson(),
                            log.getCreatedAt(),
                            resultCard("ITEM_USE", "服丹记录", "服用" + itemName, "数量 x" + log.getQuantity(), "ITEM_USE", String.valueOf(log.getId()), log.getEffectResultJson(), List.of("背包", "状态"), List.of("/inventory"))
                    ));
                });
    }

    private void appendActions(Long playerId, List<TimelineRecordResponse> records) {
        actionLogMapper.selectPage(Page.of(1, perSourceLimit()), new LambdaQueryWrapper<PlayerActionLog>()
                        .eq(PlayerActionLog::getPlayerId, playerId)
                        .orderByDesc(PlayerActionLog::getCreatedAt))
                .getRecords()
                .forEach(log -> records.add(new TimelineRecordResponse(
                        "action:" + log.getId(),
                        "ACTION",
                        "行为记录",
                        displayNameService.actionTypeLabel(log.getActionType()) + " x" + log.getActionValue(),
                        log.getDetailJson(),
                        log.getCreatedAt(),
                        resultCard("ACTION", "行为记录", displayNameService.actionTypeLabel(log.getActionType()), displayNameService.actionTypeLabel(log.getActionType()) + " x" + log.getActionValue(), "ACTION", String.valueOf(log.getId()), log.getDetailJson(), List.of(displayNameService.actionTypeLabel(log.getActionType()), "记录"), actionRoutes(log.getActionType()))
                )));
    }

    private GameResultCardResponse resultCard(String resultType, String resultTypeName, String title, String summary, String sourceType, String sourceId, String detailJson, List<String> linkedSystems, List<String> nextRoutes) {
        Map<String, Object> effects = new LinkedHashMap<>();
        effects.put("detailAvailable", detailJson != null && !detailJson.isBlank());
        effects.put("detailPreview", detailJson == null || detailJson.length() <= 180 ? detailJson : detailJson.substring(0, 180));
        effects.put("linkedSystems", linkedSystems);
        effects.put("nextRoutes", nextRoutes);
        return new GameResultCardResponse(
                resultType,
                resultTypeName,
                title,
                summary == null || summary.isBlank() ? "明细已归档" : summary,
                sourceType,
                sourceId,
                displayNameService.sourceLabel(sourceType, sourceId),
                nextRoutes.isEmpty() ? "" : nextRoutes.get(0),
                detailHighlights(detailJson),
                linkedSystems,
                nextRoutes,
                effects,
                sourceType + ":" + sourceId + ":" + resultType
        );
    }

    private List<String> detailHighlights(String detailJson) {
        if (detailJson == null || detailJson.isBlank()) {
            return List.of("明细已记录");
        }
        List<String> highlights = new ArrayList<>();
        if (detailJson.contains("success")) {
            highlights.add(detailJson.contains("true") ? "结果：成功" : "结果：失败");
        }
        if (detailJson.contains("messages")) {
            highlights.add("包含过程消息");
        }
        if (detailJson.contains("exp")) {
            highlights.add("包含修为变化");
        }
        if (detailJson.contains("spiritStone")) {
            highlights.add("包含灵石变化");
        }
        if (detailJson.contains("nodeId")) {
            highlights.add("关联世界地标");
        }
        return highlights.isEmpty() ? List.of("明细已记录") : highlights.stream().limit(4).toList();
    }

    private List<String> actionRoutes(String actionType) {
        return switch (actionType == null ? "" : actionType) {
            case "EXPLORE" -> List.of("/world?intent=CLUE", "/world");
            case "BATTLE" -> List.of("/world?intent=ENCOUNTER");
            case "ITEM_USE", "USE_PILL" -> List.of("/inventory");
            case "SECT", "SECT_CONTRIBUTION", "SECT_SHOP_PURCHASE" -> List.of("/sect");
            default -> List.of("/records");
        };
    }
}
