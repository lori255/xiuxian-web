package com.xiuxian.game.tower.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import com.xiuxian.game.tower.entity.PlayerTowerProgress;
import com.xiuxian.game.tower.entity.TowerSeasonSettlement;
import com.xiuxian.game.tower.mapper.PlayerTowerProgressMapper;
import com.xiuxian.game.tower.mapper.TowerSeasonSettlementMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.WeekFields;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 试炼塔周排名结算（飞升顶点可持续循环 · 主路线图 §13.4 选项A）。
 *
 * <p>塔已无限层、飞升玩家(战斗等级>36)经过顶成长仍有挑战，缺的只是"周排名发奖"这一产出闭环。
 * 本服务每周一结算上一周排行榜 Top-N，按名次倍率发灵石，给满级/飞升玩家可重复的循环目标。
 * 幂等：每 week_key 仅结算一次（tower_season_settlement 唯一键 + 事务），定时器重触发/应用重启安全。
 */
@Service
public class TowerSeasonSettlementService {

    private static final Logger log = LoggerFactory.getLogger(TowerSeasonSettlementService.class);

    private final PlayerTowerProgressMapper progressMapper;
    private final TowerSeasonSettlementMapper settlementMapper;
    private final DirectRewardGrantService directRewardGrantService;
    private final GameConfigService gameConfigService;
    private final Clock clock;

    public TowerSeasonSettlementService(
            PlayerTowerProgressMapper progressMapper,
            TowerSeasonSettlementMapper settlementMapper,
            DirectRewardGrantService directRewardGrantService,
            GameConfigService gameConfigService,
            Clock clock
    ) {
        this.progressMapper = progressMapper;
        this.settlementMapper = settlementMapper;
        this.directRewardGrantService = directRewardGrantService;
        this.gameConfigService = gameConfigService;
        this.clock = clock;
    }

    /** 每周一 00:05 结算上一周排行榜（cron 走本地时区）。 */
    @Scheduled(cron = "${game.tower.settlement-cron:0 5 0 * * MON}")
    public void scheduledSettleLastWeek() {
        try {
            settleWeek(previousWeekKey());
        } catch (Exception e) {
            log.warn("试炼塔周排名结算失败：{}", e.getMessage(), e);
        }
    }

    /**
     * 结算指定周的排行榜并发奖。幂等：已结算过的 week_key 直接跳过。
     *
     * @return 实际发奖玩家数；已结算或开关关闭返回 0。
     */
    @Transactional
    public int settleWeek(String weekKey) {
        if (gameConfigService.intValue("tower.ranking.settlement_enabled", 1) != 1) {
            return 0;
        }
        // 幂等先占位：唯一键冲突说明已结算。
        if (settlementMapper.selectOne(new LambdaQueryWrapper<TowerSeasonSettlement>()
                .eq(TowerSeasonSettlement::getWeekKey, weekKey).last("LIMIT 1")) != null) {
            return 0;
        }
        int topN = Math.max(1, gameConfigService.intValue("tower.ranking.reward_top_n", 10));
        long baseStone = gameConfigService.longValue("tower.ranking.reward_base_stone", 2000L);
        double[] multipliers = parseMultipliers(
                gameConfigService.value("tower.ranking.tier_multipliers", "5.0,4.0,3.2,2.6,2.2,1.8,1.5,1.3,1.15,1.0"));

        List<PlayerTowerProgress> top = progressMapper.topByWeek(weekKey, topN);
        int settled = 0;
        for (int i = 0; i < top.size(); i++) {
            double mult = i < multipliers.length ? multipliers[i] : multipliers[multipliers.length - 1];
            long stone = Math.round(baseStone * mult);
            if (stone <= 0) {
                continue;
            }
            // sourceType+sourceId 唯一标识本次结算的该名次奖励（额外可读幂等线索）。
            directRewardGrantService.grant(
                    top.get(i).getPlayerId(),
                    "TOWER_RANK",
                    weekKey + ":rank_" + (i + 1),
                    "试炼塔周排名结算 第" + (i + 1) + "名",
                    0L, stone, List.of());
            settled++;
        }

        TowerSeasonSettlement record = new TowerSeasonSettlement();
        record.setId(IdWorker.getId());
        record.setWeekKey(weekKey);
        record.setSettledCount(settled);
        record.setSettledAt(LocalDateTime.now(clock));
        try {
            settlementMapper.insert(record);
        } catch (DuplicateKeyException concurrent) {
            // 并发下另一实例已结算；本次发奖已幂等（sourceType+sourceId 相同），记账冲突可忽略。
            log.info("试炼塔周 {} 已被并发结算", weekKey);
        }
        log.info("试炼塔周 {} 排名结算完成，发奖 {} 人", weekKey, settled);
        return settled;
    }

    private double[] parseMultipliers(String csv) {
        String[] parts = csv.split(",");
        double[] result = new double[parts.length];
        for (int i = 0; i < parts.length; i++) {
            result[i] = Double.parseDouble(parts[i].trim());
        }
        return result;
    }

    /** 上一周的 ISO 周标识。 */
    String previousWeekKey() {
        LocalDate lastWeek = LocalDate.now(clock).minusWeeks(1);
        WeekFields fields = WeekFields.ISO;
        return "%04d-W%02d".formatted(lastWeek.get(fields.weekBasedYear()), lastWeek.get(fields.weekOfWeekBasedYear()));
    }
}
