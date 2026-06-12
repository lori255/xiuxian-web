package com.xiuxian.game.tower.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.material.service.AuxiliaryMaterialRewardService;
import com.xiuxian.game.material.service.MaterialCapResult;
import com.xiuxian.game.material.service.MaterialCapService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.EffectivePlayerStats;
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

    @Transactional
    public TowerChallengeResponse challenge(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        PlayerTowerProgress progress = ensureProgress(playerId);
        int nextFloor = safeFloor(progress.getHighestFloor()) + 1;
        boolean success = canClear(stats, nextFloor);
        List<String> messages = new ArrayList<>();
        long stones = 0L;
        if (success) {
            progress.setHighestFloor(nextFloor);
            progress.setUpdatedAt(LocalDateTime.now(clock));
            progressMapper.updateById(progress);
            stones = 15L + 5L * nextFloor;
            RewardSummary reward = directRewardGrantService.grant(playerId, "TOWER", weekKey() + ":" + nextFloor,
                    "Tower first clear", 0, stones, List.of());
            messages.add("通过心魔塔第 " + nextFloor + " 层");
            messages.addAll(reward.messages());
        } else {
            messages.add("心魔塔第 " + nextFloor + " 层挑战失败，可继续重试。");
        }
        return new TowerChallengeResponse(success, toProgress(progress), stones, List.copyOf(messages));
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
            stones += Math.floorDiv(15L + 5L * floor, 2L);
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

    private boolean canClear(EffectivePlayerStats stats, int floor) {
        int hpGrowth = gameConfigService.intValue("tower.hp_growth_percent", 15);
        int attackGrowth = gameConfigService.intValue("tower.attack_growth_percent", 10);
        int defenseGrowth = gameConfigService.intValue("tower.defense_growth_percent", 8);
        int difficulty = 220
                + Math.round(120 * (1 + hpGrowth * floor / 100.0f) / 4.0f)
                + Math.round(18 * (1 + attackGrowth * floor / 100.0f) * 5.0f)
                + Math.round(8 * (1 + defenseGrowth * floor / 100.0f) * 3.0f);
        int playerScore = stats.attack() * 2
                + stats.defense()
                + stats.maxHp() / 10
                + stats.maxMp() / 10;
        return playerScore >= difficulty;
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

    private String weekKey() {
        LocalDate today = LocalDate.now(clock);
        WeekFields fields = WeekFields.ISO;
        return "%04d-W%02d".formatted(today.get(fields.weekBasedYear()), today.get(fields.weekOfWeekBasedYear()));
    }
}
