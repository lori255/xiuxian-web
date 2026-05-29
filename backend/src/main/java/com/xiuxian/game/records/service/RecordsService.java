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
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.entity.PlayerActionLog;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import com.xiuxian.game.records.dto.TimelineRecordResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RecordsService {

    private static final long PER_SOURCE_LIMIT = 20;
    private static final int TIMELINE_LIMIT = 50;

    private final PlayerService playerService;
    private final RewardRecordMapper rewardRecordMapper;
    private final BattleRecordMapper battleRecordMapper;
    private final PlayerExplorationSessionMapper explorationSessionMapper;
    private final PlayerItemUseLogMapper itemUseLogMapper;
    private final PlayerActionLogMapper actionLogMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final DisplayNameService displayNameService;

    public RecordsService(
            PlayerService playerService,
            RewardRecordMapper rewardRecordMapper,
            BattleRecordMapper battleRecordMapper,
            PlayerExplorationSessionMapper explorationSessionMapper,
            PlayerItemUseLogMapper itemUseLogMapper,
            PlayerActionLogMapper actionLogMapper,
            ItemTemplateMapper itemTemplateMapper,
            DisplayNameService displayNameService
    ) {
        this.playerService = playerService;
        this.rewardRecordMapper = rewardRecordMapper;
        this.battleRecordMapper = battleRecordMapper;
        this.explorationSessionMapper = explorationSessionMapper;
        this.itemUseLogMapper = itemUseLogMapper;
        this.actionLogMapper = actionLogMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.displayNameService = displayNameService;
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
                .limit(TIMELINE_LIMIT)
                .toList();
    }

    private void appendRewards(Long playerId, List<TimelineRecordResponse> records) {
        rewardRecordMapper.selectPage(Page.of(1, PER_SOURCE_LIMIT), new LambdaQueryWrapper<RewardRecord>()
                        .eq(RewardRecord::getPlayerId, playerId)
                        .orderByDesc(RewardRecord::getCreatedAt))
                .getRecords()
                .forEach(record -> records.add(new TimelineRecordResponse(
                        "reward:" + record.getId(),
                        "REWARD",
                        "获得奖励",
                        displayNameService.sourceTypeLabel(record.getSourceType()) + " · " + displayNameService.sourceLabel(record.getSourceType(), record.getSourceId()),
                        record.getRewardJson(),
                        record.getCreatedAt()
                )));
    }

    private void appendBattles(Long playerId, List<TimelineRecordResponse> records) {
        battleRecordMapper.selectPage(Page.of(1, PER_SOURCE_LIMIT), new LambdaQueryWrapper<BattleRecord>()
                        .eq(BattleRecord::getAttackerId, playerId)
                        .orderByDesc(BattleRecord::getCreatedAt))
                .getRecords()
                .forEach(record -> records.add(new TimelineRecordResponse(
                        "battle:" + record.getId(),
                        "BATTLE",
                        "战斗记录",
                        record.getWinnerId() == null ? "战败" : "胜利",
                        record.getBattleLogJson(),
                        record.getCreatedAt()
                )));
    }

    private void appendExploration(Long playerId, List<TimelineRecordResponse> records) {
        explorationSessionMapper.selectPage(Page.of(1, PER_SOURCE_LIMIT), new LambdaQueryWrapper<PlayerExplorationSession>()
                        .eq(PlayerExplorationSession::getPlayerId, playerId)
                        .orderByDesc(PlayerExplorationSession::getCreatedAt))
                .getRecords()
                .forEach(session -> records.add(new TimelineRecordResponse(
                        "explore:" + session.getId(),
                        "EXPLORE",
                        "探索记录",
                        displayNameService.statusLabel(session.getStatus()) + (session.getSelectedChoice() == null ? "" : " · 已决断"),
                        session.getResultJson(),
                        session.getResolvedAt() == null ? session.getCreatedAt() : session.getResolvedAt()
                )));
    }

    private void appendItemUses(Long playerId, List<TimelineRecordResponse> records) {
        itemUseLogMapper.selectPage(Page.of(1, PER_SOURCE_LIMIT), new LambdaQueryWrapper<PlayerItemUseLog>()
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
                            log.getCreatedAt()
                    ));
                });
    }

    private void appendActions(Long playerId, List<TimelineRecordResponse> records) {
        actionLogMapper.selectPage(Page.of(1, PER_SOURCE_LIMIT), new LambdaQueryWrapper<PlayerActionLog>()
                        .eq(PlayerActionLog::getPlayerId, playerId)
                        .orderByDesc(PlayerActionLog::getCreatedAt))
                .getRecords()
                .forEach(log -> records.add(new TimelineRecordResponse(
                        "action:" + log.getId(),
                        "ACTION",
                        "行为记录",
                        displayNameService.actionTypeLabel(log.getActionType()) + " x" + log.getActionValue(),
                        log.getDetailJson(),
                        log.getCreatedAt()
                )));
    }
}
