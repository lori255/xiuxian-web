package com.xiuxian.game.tower.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.battle.event.TowerBattleFinishedEvent;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.service.BattleService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.material.service.AuxiliaryMaterialRewardService;
import com.xiuxian.game.material.service.MaterialCapResult;
import com.xiuxian.game.material.service.MaterialCapService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import com.xiuxian.game.tower.entity.PlayerTowerProgress;
import com.xiuxian.game.tower.entity.TowerModifierTemplate;
import com.xiuxian.game.tower.mapper.PlayerTowerProgressMapper;
import com.xiuxian.game.tower.mapper.TowerModifierTemplateMapper;
import com.xiuxian.game.tower.mapper.TowerWeekMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TowerService {

    private final PlayerTowerProgressMapper progressMapper;
    @SuppressWarnings("unused")
    private final TowerWeekMapper weekMapper;
    private final TowerModifierTemplateMapper modifierMapper;
    private final PlayerService playerService;
    private final DirectRewardGrantService directRewardGrantService;
    private final MaterialCapService materialCapService;
    private final AuxiliaryMaterialRewardService auxiliaryMaterialRewardService;
    private final GameConfigService gameConfigService;
    private final BattleService battleService;
    private final TowerEncounterService towerEncounterService;
    private final Clock clock;

    public TowerService(
            PlayerTowerProgressMapper progressMapper,
            TowerWeekMapper weekMapper,
            TowerModifierTemplateMapper modifierMapper,
            PlayerService playerService,
            DirectRewardGrantService directRewardGrantService,
            MaterialCapService materialCapService,
            AuxiliaryMaterialRewardService auxiliaryMaterialRewardService,
            GameConfigService gameConfigService,
            BattleService battleService,
            TowerEncounterService towerEncounterService,
            Clock clock
    ) {
        this.progressMapper = progressMapper;
        this.weekMapper = weekMapper;
        this.modifierMapper = modifierMapper;
        this.playerService = playerService;
        this.directRewardGrantService = directRewardGrantService;
        this.materialCapService = materialCapService;
        this.auxiliaryMaterialRewardService = auxiliaryMaterialRewardService;
        this.gameConfigService = gameConfigService;
        this.battleService = battleService;
        this.towerEncounterService = towerEncounterService;
        this.clock = clock;
    }

    @Transactional
    public TowerStatusResponse status(Long playerId) {
        PlayerTowerProgress progress = ensureProgress(playerId);
        return new TowerStatusResponse(
                toProgress(progress),
                safeFloor(progress.getHighestFloor()) + 1,
                sweepTarget(progress),
                weeklyAuxiliary(progress),
                modifiers()
        );
    }

    /**
     * 一键速结：用真实战斗引擎自动推演下一层（满状态、不消耗真实气血/灵力）。
     * 胜负与层数推进、首通灵石均由 {@link #onTowerBattleFinished} 在监听战斗结束事件时处理，
     * 与交互式（BattleView 手动出招）路径共用同一套结算，保证两条入口口径一致。
     */
    @Transactional
    public TowerChallengeResponse challenge(Long playerId) {
        playerService.requirePlayer(playerId);
        PlayerTowerProgress progress = ensureProgress(playerId);
        int nextFloor = safeFloor(progress.getHighestFloor()) + 1;
        String sourceId = weekKey() + ":" + nextFloor;
        NpcTemplate scaledNpc = towerEncounterService.encounterFor(nextFloor);
        BattleRoom room = battleService.autoResolveTowerBattle(playerId, scaledNpc, sourceId, towerEncounterService.encounterName(nextFloor));
        boolean success = room.winnerId() != null;
        // 监听器已在同一事务内推进层数并发首通灵石；重新读取拿到最新进度。
        PlayerTowerProgress latest = ensureProgress(playerId);
        List<String> messages = new ArrayList<>();
        long stones = 0L;
        if (success) {
            stones = firstClearStones(nextFloor);
            messages.add("通过心魔塔第 " + nextFloor + " 层");
        } else {
            messages.add("心魔塔第 " + nextFloor + " 层挑战失败，可继续重试。");
        }
        if (room.summary() != null && room.summary().narrative() != null) {
            messages.addAll(room.summary().narrative());
        }
        return new TowerChallengeResponse(success, toProgress(latest), stones, List.copyOf(messages));
    }

    /**
     * 战斗结束事件统一入口：胜利则推进层数（仅当该层确为"下一层"，幂等防重复推进）并发该层首通灵石。
     * 交互式 BattleView 与一键速结都走这里，避免两处各写一份推进逻辑。
     */
    @EventListener
    @Transactional
    public void onTowerBattleFinished(TowerBattleFinishedEvent event) {
        if (!event.victory()) {
            return;
        }
        int floor = parseFloor(event.sourceId());
        if (floor <= 0) {
            return;
        }
        PlayerTowerProgress progress = ensureProgress(event.playerId());
        int expectedNext = safeFloor(progress.getHighestFloor()) + 1;
        if (floor != expectedNext) {
            // 只接受"恰好下一层"的胜利，跳层 / 重复事件 / 旧周事件一律忽略。
            return;
        }
        progress.setHighestFloor(floor);
        progress.setUpdatedAt(LocalDateTime.now(clock));
        progressMapper.updateById(progress);
        long stones = firstClearStones(floor);
        directRewardGrantService.grant(event.playerId(), "TOWER", weekKey() + ":" + floor,
                "Tower first clear", 0, stones, List.of());
    }

    private int parseFloor(String sourceId) {
        if (sourceId == null || sourceId.isBlank()) {
            return 0;
        }
        String tail = sourceId.contains(":") ? sourceId.substring(sourceId.lastIndexOf(':') + 1) : sourceId;
        try {
            return Math.max(0, Integer.parseInt(tail.trim()));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    @Transactional
    public TowerStatusResponse sweep(Long playerId) {
        PlayerTowerProgress progress = ensureProgress(playerId);
        if (Integer.valueOf(1).equals(progress.getSweepUsed())) {
            throw new BusinessException("本周已经扫荡过试炼塔");
        }
        int target = sweepTarget(progress);
        if (target <= safeFloor(progress.getHighestFloor())) {
            progress.setSweepUsed(1);
            progress.setUpdatedAt(LocalDateTime.now(clock));
            progressMapper.updateById(progress);
            return status(playerId);
        }
        progress.setHighestFloor(target);
        progress.setSweepUsed(1);
        progress.setUpdatedAt(LocalDateTime.now(clock));
        progressMapper.updateById(progress);
        long stones = 0L;
        for (int floor = 1; floor <= target; floor++) {
            stones += Math.floorDiv(firstClearStones(floor), 2L);
        }
        directRewardGrantService.grant(playerId, "TOWER_SWEEP", weekKey(), "Tower weekly sweep", 0, stones, List.of());
        return status(playerId);
    }

    @Transactional
    public TowerWeeklyRewardResponse claimWeekly(Long playerId) {
        PlayerTowerProgress progress = ensureProgress(playerId);
        if (Integer.valueOf(1).equals(progress.getWeeklyRewardClaimed())) {
            throw new BusinessException("本周试炼塔奖励已领取");
        }
        int requested = weeklyAuxiliary(progress);
        MaterialCapResult cap = materialCapService.tryGrantAuxiliary(playerId, requested);
        RewardSummary itemReward = auxiliaryMaterialRewardService == null
                ? new RewardSummary(0L, 0L, List.of(), List.of())
                : auxiliaryMaterialRewardService.grantAuxiliaryMaterials(playerId, "TOWER_WEEKLY", progress.getWeekKey(), "Tower weekly auxiliary", cap.grantedCount());
        if (itemReward == null) {
            itemReward = new RewardSummary(0L, 0L, List.of(), List.of());
        }
        progress.setWeeklyRewardClaimed(1);
        progress.setUpdatedAt(LocalDateTime.now(clock));
        progressMapper.updateById(progress);
        List<String> messages = new ArrayList<>(cap.messages());
        messages.addAll(itemReward.messages());
        return new TowerWeeklyRewardResponse(
                toProgress(progress),
                cap.grantedCount(),
                cap.convertedCount(),
                cap.spiritStone(),
                List.copyOf(messages)
        );
    }

    public List<TowerRankingEntryResponse> ranking() {
        List<PlayerTowerProgress> rows = progressMapper.topByWeek(weekKey(), gameConfigService.intValue("ranking.list_limit", 50));
        List<TowerRankingEntryResponse> entries = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            PlayerTowerProgress row = rows.get(i);
            Player player = playerService.requirePlayer(row.getPlayerId());
            entries.add(new TowerRankingEntryResponse(i + 1, row.getPlayerId(), player.getNickname(), safeFloor(row.getHighestFloor()),
                    row.getUpdatedAt() == null ? "" : row.getUpdatedAt().toString()));
        }
        return entries;
    }

    private PlayerTowerProgress ensureProgress(Long playerId) {
        String weekKey = weekKey();
        PlayerTowerProgress progress = progressMapper.selectOne(new LambdaQueryWrapper<PlayerTowerProgress>()
                .eq(PlayerTowerProgress::getPlayerId, playerId)
                .eq(PlayerTowerProgress::getWeekKey, weekKey)
                .last("LIMIT 1"));
        if (progress != null) {
            return progress;
        }
        PlayerTowerProgress created = new PlayerTowerProgress();
        created.setId(IdWorker.getId());
        created.setPlayerId(playerId);
        created.setWeekKey(weekKey);
        created.setHighestFloor(0);
        created.setPreviousHighestFloor(0);
        created.setSweepUsed(0);
        created.setWeeklyRewardClaimed(0);
        created.setUpdatedAt(LocalDateTime.now(clock));
        progressMapper.insert(created);
        return created;
    }

    private int weeklyAuxiliary(PlayerTowerProgress progress) {
        return Math.min(10, Math.floorDiv(safeFloor(progress.getHighestFloor()), 5));
    }

    private int sweepTarget(PlayerTowerProgress progress) {
        return Math.max(0, (int) Math.floor(safeFloor(progress.getPreviousHighestFloor()) * 0.8));
    }

    private List<TowerModifierResponse> modifiers() {
        return modifierMapper.selectList(new LambdaQueryWrapper<TowerModifierTemplate>()
                        .eq(TowerModifierTemplate::getEnabled, 1))
                .stream()
                .map(modifier -> new TowerModifierResponse(modifier.getCode(), modifier.getName(), modifier.getDescription()))
                .toList();
    }

    private TowerProgressResponse toProgress(PlayerTowerProgress progress) {
        return new TowerProgressResponse(
                progress.getWeekKey(),
                safeFloor(progress.getHighestFloor()),
                safeFloor(progress.getPreviousHighestFloor()),
                Integer.valueOf(1).equals(progress.getSweepUsed()),
                Integer.valueOf(1).equals(progress.getWeeklyRewardClaimed())
        );
    }

    private int safeFloor(Integer value) {
        return value == null ? 0 : Math.max(0, value);
    }

    /** 试炼塔某层首通灵石 = base + per_floor * 层（参数走 game_config）。 */
    private long firstClearStones(long floor) {
        long base = gameConfigService.longValue("tower.first_clear.base_stones", 15L);
        long perFloor = gameConfigService.longValue("tower.first_clear.per_floor_stones", 5L);
        return base + perFloor * floor;
    }

    private String weekKey() {
        LocalDate today = LocalDate.now(clock);
        WeekFields fields = WeekFields.ISO;
        return "%04d-W%02d".formatted(today.get(fields.weekBasedYear()), today.get(fields.weekOfWeekBasedYear()));
    }
}
