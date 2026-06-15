package com.xiuxian.game.cultivation.service;

import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cultivation.dto.BreakthroughMaterialResponse;
import com.xiuxian.game.cultivation.dto.BreakthroughResponse;
import com.xiuxian.game.cultivation.dto.CultivationStatusResponse;
import com.xiuxian.game.facility.service.FacilityService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerStatusEffect;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realm.service.RealmService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CultivationService {

    // 闭关与打坐的气血/灵力恢复速率统一存放在 game_config，可由 GM 后台调整。
    // 打坐：专注调养气血灵力、不计修为，恢复速率明显高于闭关。

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerSkillMapper playerSkillMapper;
    private final PlayerStatusEffectMapper statusEffectMapper;
    private final WorldService worldService;
    private final GoalService goalService;
    private final RankingService rankingService;
    private final FacilityService facilityService;
    private final BreakthroughRequirementService breakthroughRequirementService;
    private final RealtimeEventService realtimeEventService;
    private final GameConfigService gameConfigService;
    private final RealmService realmService;

    public CultivationService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerSkillMapper playerSkillMapper,
            PlayerStatusEffectMapper statusEffectMapper,
            WorldService worldService,
            GoalService goalService,
            RankingService rankingService,
            FacilityService facilityService,
            BreakthroughRequirementService breakthroughRequirementService,
            RealtimeEventService realtimeEventService,
            GameConfigService gameConfigService,
            RealmService realmService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerSkillMapper = playerSkillMapper;
        this.statusEffectMapper = statusEffectMapper;
        this.worldService = worldService;
        this.goalService = goalService;
        this.rankingService = rankingService;
        this.facilityService = facilityService;
        this.breakthroughRequirementService = breakthroughRequirementService;
        this.realtimeEventService = realtimeEventService;
        this.gameConfigService = gameConfigService;
        this.realmService = realmService;
    }

    /** 闭关/打坐离线结算的最长时长（小时），超过不再累计。走 game_config 可热调，默认 10。 */
    private long maxOfflineHours() {
        return gameConfigService.longValue("cultivation.offline_settlement_max_hours", 10);
    }

    public CultivationStatusResponse status(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        long offlineSeconds = cultivationSeconds(player);
        CultivationRateContext rateContext = cultivationRateContext(player);
        long gain = calculateGain(rateContext.ratePerHour(), offlineSeconds);
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        int recoveredHp = calculateHpRecovery(stats, offlineSeconds);
        int recoveredMp = calculateMpRecovery(stats, offlineSeconds);
        return toStatusResponse(player, offlineSeconds, gain, recoveredHp, recoveredMp, false, rateContext);
    }

    @Transactional
    public CultivationStatusResponse start(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        if (playerService.isResting(player)) {
            throw new BusinessException("正在打坐中，请先收功再闭关");
        }
        if (playerService.isInCultivation(player)) {
            long offlineSeconds = cultivationSeconds(player);
            CultivationRateContext rateContext = cultivationRateContext(player);
            long gain = calculateGain(rateContext.ratePerHour(), offlineSeconds);
            EffectivePlayerStats stats = playerService.effectiveStats(player);
            int recoveredHp = calculateHpRecovery(stats, offlineSeconds);
            int recoveredMp = calculateMpRecovery(stats, offlineSeconds);
            return toStatusResponse(player, offlineSeconds, gain, recoveredHp, recoveredMp, false, rateContext);
        }
        LocalDateTime startedAt = LocalDateTime.now();
        int updated = playerMapper.startCultivation(playerId, startedAt);
        if (updated != 1) {
            throw new BusinessException("闭关状态已变化，请重试");
        }
        player.setCultivationStatus("CULTIVATING");
        player.setCultivationStartedAt(startedAt);
        notifyPlayerState(playerId);
        return toStatusResponse(player, 0, 0, 0, 0, false, cultivationRateContext(player));
    }

    @Transactional
    public CultivationStatusResponse settle(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        if (!playerService.isInCultivation(player)) {
            throw new BusinessException("尚未闭关，无需出关");
        }
        long offlineSeconds = cultivationSeconds(player);
        CultivationRateContext rateContext = cultivationRateContext(player);
        long gain = calculateGain(rateContext.ratePerHour(), offlineSeconds);
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        int recoveredHp = calculateHpRecovery(stats, offlineSeconds);
        int recoveredMp = calculateMpRecovery(stats, offlineSeconds);
        LocalDateTime startedAt = player.getCultivationStartedAt();
        LocalDateTime settledAt = LocalDateTime.now();
        int updated = playerMapper.settleCultivation(playerId, gain, recoveredHp, recoveredMp, stats.maxHp(), stats.maxMp(), startedAt, settledAt);
        if (updated != 1) {
            throw new BusinessException("修炼状态已变化，请重试");
        }
        player.setExp(player.getExp() + gain);
        player.setHp(Math.min(stats.maxHp(), player.getHp() + recoveredHp));
        player.setMp(Math.min(stats.maxMp(), player.getMp() + recoveredMp));
        player.setLastOnlineAt(settledAt);
        player.setCultivationStatus("IDLE");
        player.setCultivationStartedAt(null);
        rankingService.evict("exp");
        notifyPlayerState(playerId);
        return toStatusResponse(player, offlineSeconds, gain, recoveredHp, recoveredMp, true, rateContext);
    }

    public CultivationStatusResponse restStatus(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        long restSeconds = restingSeconds(player);
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        int recoveredHp = calculateHpRecovery(stats, restSeconds,
                gameConfigService.requiredDouble("cultivation.rest_hp_recovery_ratio_per_hour"));
        int recoveredMp = calculateMpRecovery(stats, restSeconds,
                gameConfigService.requiredDouble("cultivation.rest_mp_recovery_ratio_per_hour"));
        return toRestStatusResponse(player, restSeconds, recoveredHp, recoveredMp, false);
    }

    @Transactional
    public CultivationStatusResponse startRest(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        if (playerService.isResting(player)) {
            return restStatus(playerId);
        }
        if (playerService.isInCultivation(player)) {
            throw new BusinessException("正在闭关中，请先出关再打坐");
        }
        LocalDateTime startedAt = LocalDateTime.now();
        int updated = playerMapper.startResting(playerId, startedAt);
        if (updated != 1) {
            throw new BusinessException("打坐状态已变化，请重试");
        }
        player.setCultivationStatus("RESTING");
        player.setCultivationStartedAt(startedAt);
        notifyPlayerState(playerId);
        return toRestStatusResponse(player, 0, 0, 0, false);
    }

    @Transactional
    public CultivationStatusResponse settleRest(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        if (!playerService.isResting(player)) {
            throw new BusinessException("尚未打坐，无需收功");
        }
        long restSeconds = restingSeconds(player);
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        int recoveredHp = calculateHpRecovery(stats, restSeconds,
                gameConfigService.requiredDouble("cultivation.rest_hp_recovery_ratio_per_hour"));
        int recoveredMp = calculateMpRecovery(stats, restSeconds,
                gameConfigService.requiredDouble("cultivation.rest_mp_recovery_ratio_per_hour"));
        LocalDateTime startedAt = player.getCultivationStartedAt();
        LocalDateTime settledAt = LocalDateTime.now();
        int updated = playerMapper.settleResting(playerId, recoveredHp, recoveredMp, stats.maxHp(), stats.maxMp(), startedAt, settledAt);
        if (updated != 1) {
            throw new BusinessException("打坐状态已变化，请重试");
        }
        player.setHp(Math.min(stats.maxHp(), player.getHp() + recoveredHp));
        player.setMp(Math.min(stats.maxMp(), player.getMp() + recoveredMp));
        player.setLastOnlineAt(settledAt);
        player.setCultivationStatus("IDLE");
        player.setCultivationStartedAt(null);
        notifyPlayerState(playerId);
        return toRestStatusResponse(player, restSeconds, recoveredHp, recoveredMp, true);
    }

    private long restingSeconds(Player player) {
        if (!playerService.isResting(player)) {
            return 0;
        }
        long seconds = Duration.between(player.getCultivationStartedAt(), LocalDateTime.now()).toSeconds();
        return Math.max(0, Math.min(seconds, maxOfflineHours() * 3600));
    }

    private CultivationStatusResponse toRestStatusResponse(Player player, long restSeconds, int recoveredHp, int recoveredMp, boolean settled) {
        return new CultivationStatusResponse(
                playerService.toProfile(player),
                restSeconds,
                0,
                0,
                0,
                0,
                breakthroughRequirementService.materialStatus(player.getId(), player),
                "REST",
                buildRestNarrative(player, restSeconds, recoveredHp, recoveredMp, settled),
                settled,
                false,
                playerService.isResting(player),
                player.getCultivationStartedAt() == null ? null : player.getCultivationStartedAt().toString(),
                recoveredHp,
                recoveredMp
        );
    }

    private List<String> buildRestNarrative(Player player, long restSeconds, int recoveredHp, int recoveredMp, boolean settled) {
        List<String> narrative = new ArrayList<>();
        if (!playerService.isResting(player) && !settled) {
            narrative.add("你尚未开始打坐。打坐专注调养气血与灵力，恢复远快于平日吐纳，但不积累修为。");
            narrative.add("打坐期间与闭关一样会锁定探索、战斗、服丹等行动，收功后即可继续行动。");
            return narrative;
        }
        narrative.add("你就地盘膝打坐 " + formatDuration(restSeconds) + "，摒除杂念，引导真气温养经脉。");
        if (recoveredHp > 0) {
            narrative.add("气血翻涌渐平，本次可" + (settled ? "恢复" : "预期恢复") + "气血 " + recoveredHp + " 点。");
        }
        if (recoveredMp > 0) {
            narrative.add("灵力顺经回流，本次可" + (settled ? "恢复" : "预期恢复") + "灵力 " + recoveredMp + " 点。");
        }
        if (recoveredHp <= 0 && recoveredMp <= 0) {
            narrative.add(settled ? "气血灵力本已充盈，这次打坐权当静心。" : "气血灵力已接近圆满，继续打坐收益有限。");
        }
        narrative.add(settled ? "你缓缓收功起身，神完气足。" : "收功后，恢复的气血与灵力会立即归位。");
        return narrative;
    }

    @Transactional
    public BreakthroughResponse breakthrough(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        if (playerService.isInCultivation(player)) {
            throw new BusinessException("正在闭关中，请先出关");
        }
        if (playerService.isResting(player)) {
            throw new BusinessException("正在打坐中，请先收功");
        }
        long requiredExp = playerService.nextBreakthroughExp(player);
        long requiredStone = gameConfigService.longValue("cultivation.breakthrough_stone_base", 50L)
                * Math.max(1, player.getRealmLevel()) * (playerService.realmIndex(player.getRealm()) + 1);
        String beforeRealm = player.getRealm();
        Integer beforeLevel = player.getRealmLevel();
        LocalDateTime previousLastOnlineAt = player.getLastOnlineAt();
        if (player.getExp() < requiredExp) {
            throw new BusinessException("修为不足，无法突破");
        }
        if (player.getSpiritStone() < requiredStone) {
            throw new BusinessException("灵石不足，无法突破");
        }
        List<BreakthroughMaterialResponse> requiredMaterials = breakthroughRequirementService.materialStatus(playerId, player);
        breakthroughRequirementService.consume(playerId, player);

        player.setSpiritStone(player.getSpiritStone() - requiredStone);
        player.setExp(player.getExp() - requiredExp);
        double baseRate = Math.min(0.95, 0.72 + player.getRealmLevel() * 0.02 + playerService.spiritRootBreakthroughRatePercent(player) / 100.0);
        // 0h：高境界突破额外难度（每大境界递减的百分点），默认 0=维持现公式；渡劫/飞升可经 game_config 调高。
        double realmPenalty = gameConfigService.intValue("cultivation.breakthrough.realm_penalty_per_order", 0)
                * playerService.realmIndex(player.getRealm()) / 100.0;
        baseRate = Math.max(0.05, baseRate - realmPenalty);
        int toxinPenalty = breakthroughToxinPenaltyPercent(player);
        double successRate = baseRate * (1.0 - toxinPenalty / 100.0);
        boolean success = ThreadLocalRandom.current().nextDouble() < successRate;
        String event;
        if (success) {
            advanceRealm(player);
            event = "天劫已过，境界提升";
        } else {
            player.setHp(Math.max(1, player.getMaxHp() / 2));
            event = "天劫失败，气血受损";
        }
        LocalDateTime settledAt = LocalDateTime.now();
        player.setLastOnlineAt(settledAt);
        int updated = playerMapper.applyBreakthroughResult(
                playerId,
                requiredExp,
                requiredStone,
                beforeRealm,
                beforeLevel,
                previousLastOnlineAt,
                settledAt,
                player.getRealm(),
                player.getRealmLevel(),
                player.getHp(),
                player.getMaxHp(),
                player.getMp(),
                player.getMaxMp(),
                player.getAttack(),
                player.getDefense()
        );
        if (updated != 1) {
            throw new BusinessException("突破状态已变化，请重试");
        }
        goalService.recordAction(playerId, "BREAKTHROUGH", 1, JsonText.of("success", success));
        rankingService.evictAll();
        List<String> narrative = buildBreakthroughNarrative(player, beforeRealm, beforeLevel, success, requiredStone, successRate, toxinPenalty, requiredMaterials);
        worldService.recordChronicle(
                playerId,
                success ? "BREAKTHROUGH_SUCCESS" : "BREAKTHROUGH_FAILED",
                success ? player.getNickname() + "破境有成" : player.getNickname() + "冲关受阻",
                success
                        ? player.getNickname() + "自" + realmName(beforeRealm) + " " + beforeLevel + " 层破关，境界稳固在" + realmName(player.getRealm()) + " " + player.getRealmLevel() + " 层。"
                        : player.getNickname() + "尝试冲击" + realmName(beforeRealm) + "瓶颈，气血受损后暂且收功。",
                JsonText.of("fromRealm", beforeRealm, "fromLevel", beforeLevel,
                        "toRealm", player.getRealm(), "toLevel", player.getRealmLevel(), "success", success)
        );
        notifyPlayerState(playerId);
        return new BreakthroughResponse(success, event, narrative, playerService.toProfile(player));
    }

    private void notifyPlayerState(Long playerId) {
        realtimeEventService.sendPlayerInventoryChanged(playerId,
                RealtimeEventService.GOALS_UPDATED,
                RealtimeEventService.RANKING_UPDATED);
    }

    private List<String> buildBreakthroughNarrative(Player player, String beforeRealm, Integer beforeLevel, boolean success, long requiredStone, double successRate, int toxinPenalty, List<BreakthroughMaterialResponse> requiredMaterials) {
        List<String> narrative = new ArrayList<>();
        String before = realmName(beforeRealm) + " " + beforeLevel + " 层";
        String after = realmName(player.getRealm()) + " " + player.getRealmLevel() + " 层";
        narrative.add("你封闭洞府门户，收束杂念，将" + before + "的修为压入丹田深处。");
        if (!requiredMaterials.isEmpty()) {
            narrative.add("这次冲关耗去" + formatMaterialSummary(requiredMaterials) + "，用以护持瓶颈处的灵机。");
        }
        if (toxinPenalty > 0) {
            narrative.add("丹毒仍滞留经脉，灵机不畅，本次突破成功率被压制了 " + toxinPenalty + "%。");
        }
        narrative.add(requiredStone + " 枚灵石依次嵌入阵眼，灵气沿经脉回涌，突破成功率约为 " + Math.round(successRate * 100) + "%。");
        if (success) {
            narrative.add(successBreakthroughText(beforeRealm, playerService.spiritRootName(player.getSpiritRoot())));
            narrative.add("气海重新归位，境界稳固在" + after + "。你能感觉到肉身与灵力上限都被推开了一线。");
            return narrative;
        }
        narrative.add(failedBreakthroughText(beforeRealm, playerService.spiritRootName(player.getSpiritRoot())));
        narrative.add("冲关失败后，你强行压住翻涌气血，当前气血跌至 " + player.getHp() + " / " + player.getMaxHp() + "。瓶颈仍在，但这次经验不会白费。");
        return narrative;
    }

    private String formatMaterialSummary(List<BreakthroughMaterialResponse> materials) {
        return materials.stream()
                .map(material -> material.name() + " x" + material.requiredQuantity())
                .reduce((left, right) -> left + "、" + right)
                .orElse("突破材料");
    }

    private String successBreakthroughText(String realm, String spiritRoot) {
        // 数据驱动：按源境界取突破文案模板，缺则用通用 default（新境界不空，父 spec §2.2）。{root} 插值灵根名。
        String tpl = gameConfigService.value("cultivation.breakthrough.success_text." + realm,
                gameConfigService.value("cultivation.breakthrough.success_text.default",
                        "{root}灵根微微发烫，周身窍穴同时洞开，桎梏如薄冰般裂开，境界稳步推进。"));
        return tpl.replace("{root}", spiritRoot == null ? "" : spiritRoot);
    }

    private String failedBreakthroughText(String realm, String spiritRoot) {
        String tpl = gameConfigService.value("cultivation.breakthrough.failed_text." + realm,
                gameConfigService.value("cultivation.breakthrough.failed_text.default",
                        "灵力冲到瓶颈前忽然散乱，{root}灵根护住心脉，却没能撑开最后一线关口。"));
        return tpl.replace("{root}", spiritRoot == null ? "" : spiritRoot);
    }

    private String realmName(String realm) {
        // 数据驱动：境界名取 realm_template，新境界自动正确显示（父 spec §2.2）。
        return realmService.getRealmName(realm);
    }

    public double ratePerHour(Player player) {
        return cultivationRateContext(player).ratePerHour();
    }

    private CultivationRateContext cultivationRateContext(Player player) {
        double baseRatePerHour = baseRatePerHour(player);
        int toxicityPenaltyPercent = toxicityPenaltyPercent(player);
        BigDecimal penaltyRate = BigDecimal.valueOf(1.0 - toxicityPenaltyPercent / 100.0);
        double ratePerHour = BigDecimal.valueOf(baseRatePerHour)
                .multiply(penaltyRate)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
        return new CultivationRateContext(ratePerHour, baseRatePerHour, toxicityPenaltyPercent);
    }

    public double baseRatePerHour(Player player) {
        BigDecimal regionRate = worldService.cultivationRate(player.getCurrentRegionId());
        double realmRatePerOrder = gameConfigService.doubleValue("cultivation.realm_rate_per_order", 0.65);
        double levelRatePerSublevel = gameConfigService.doubleValue("cultivation.level_rate_per_sublevel", 0.08);
        BigDecimal realmRate = BigDecimal.valueOf(1.0 + playerService.realmIndex(player.getRealm()) * realmRatePerOrder);
        BigDecimal levelRate = BigDecimal.valueOf(1.0 + Math.max(0, player.getRealmLevel() - 1) * levelRatePerSublevel);
        BigDecimal skillRate = BigDecimal.valueOf(1.0 + playerService.cultivationSkillRatePercent(player.getId()) / 100.0);
        BigDecimal spiritRootRate = BigDecimal.valueOf(1.0 + playerService.spiritRootCultivationRatePercent(player) / 100.0);
        BigDecimal facilityRate = BigDecimal.valueOf(1.0 + facilityService.cultivationBonusPercent(player.getId()) / 100.0);
        BigDecimal buffRate = player.getMp() >= player.getMaxMp() * 0.8
                ? BigDecimal.valueOf(gameConfigService.doubleValue("cultivation.full_mp_buff_rate", 1.05)) : BigDecimal.ONE;
        return BigDecimal.valueOf(gameConfigService.doubleValue("cultivation.base_rate_per_hour", 240))
                .multiply(regionRate)
                .multiply(realmRate)
                .multiply(levelRate)
                .multiply(skillRate)
                .multiply(spiritRootRate)
                .multiply(facilityRate)
                .multiply(buffRate)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private int toxicityPenaltyPercent(Player player) {
        return Math.min(45, currentPillToxinStack(player) * 3);
    }

    /** 丹毒按 ×2%/层 压制突破成功率，上限默认 30%，走 game_config 可调。 */
    private int breakthroughToxinPenaltyPercent(Player player) {
        int per = gameConfigService.intValue("pill.toxin.breakthrough_penalty_per_stack", 2);
        int cap = gameConfigService.intValue("pill.toxin.breakthrough_penalty_cap", 30);
        return Math.min(cap, currentPillToxinStack(player) * per);
    }

    /** 当前有效（未过期）丹毒层数；无丹毒返回 0。修炼减速与突破惩罚共用。 */
    private int currentPillToxinStack(Player player) {
        PlayerStatusEffect toxin = statusEffectMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PlayerStatusEffect>()
                .eq(PlayerStatusEffect::getPlayerId, player.getId())
                .eq(PlayerStatusEffect::getEffectCode, "PILL_TOXIN")
                .and(wrapper -> wrapper.isNull(PlayerStatusEffect::getExpiresAt)
                        .or()
                        .gt(PlayerStatusEffect::getExpiresAt, LocalDateTime.now())));
        if (toxin == null || toxin.getStackCount() == null) {
            return 0;
        }
        return Math.max(0, toxin.getStackCount());
    }

    private long cultivationSeconds(Player player) {
        if (!playerService.isInCultivation(player)) {
            return 0;
        }
        long seconds = Duration.between(player.getCultivationStartedAt(), LocalDateTime.now()).toSeconds();
        return Math.max(0, Math.min(seconds, maxOfflineHours() * 3600));
    }

    private long calculateGain(Player player, long seconds) {
        return calculateGain(ratePerHour(player), seconds);
    }

    private long calculateGain(double ratePerHour, long seconds) {
        return Math.max(0, Math.round(ratePerHour * seconds / 3600.0));
    }

    private int calculateHpRecovery(EffectivePlayerStats stats, long seconds) {
        return calculateHpRecovery(stats, seconds,
                gameConfigService.requiredDouble("cultivation.hp_recovery_ratio_per_hour"));
    }

    private int calculateHpRecovery(EffectivePlayerStats stats, long seconds, double ratePerHour) {
        if (seconds < 60) {
            return 0;
        }
        int maxHp = Math.max(1, stats.maxHp());
        int currentHp = Math.max(0, stats.hp());
        int missingHp = Math.max(0, maxHp - currentHp);
        if (missingHp <= 0) {
            return 0;
        }
        int recoveredHp = (int) Math.floor(maxHp * ratePerHour * seconds / 3600.0);
        return Math.min(missingHp, Math.max(0, recoveredHp));
    }

    private int calculateMpRecovery(EffectivePlayerStats stats, long seconds) {
        return calculateMpRecovery(stats, seconds,
                gameConfigService.requiredDouble("cultivation.mp_recovery_ratio_per_hour"));
    }

    private int calculateMpRecovery(EffectivePlayerStats stats, long seconds, double ratePerHour) {
        if (seconds < 60) {
            return 0;
        }
        int maxMp = Math.max(1, stats.maxMp());
        int currentMp = Math.max(0, stats.mp());
        int missingMp = Math.max(0, maxMp - currentMp);
        if (missingMp <= 0) {
            return 0;
        }
        int recoveredMp = (int) Math.floor(maxMp * ratePerHour * seconds / 3600.0);
        return Math.min(missingMp, Math.max(0, recoveredMp));
    }

    private CultivationStatusResponse toStatusResponse(Player player, long offlineSeconds, long gain, int recoveredHp, int recoveredMp, boolean settled, CultivationRateContext rateContext) {
        String eventType = cultivationEventType(player, offlineSeconds, gain, rateContext.toxicityPenaltyPercent());
        return new CultivationStatusResponse(
                playerService.toProfile(player),
                offlineSeconds,
                gain,
                rateContext.ratePerHour(),
                rateContext.baseRatePerHour(),
                rateContext.toxicityPenaltyPercent(),
                breakthroughRequirementService.materialStatus(player.getId(), player),
                eventType,
                buildCultivationNarrative(player, offlineSeconds, gain, recoveredHp, recoveredMp, eventType, settled, rateContext.ratePerHour()),
                settled,
                playerService.isInCultivation(player),
                playerService.isResting(player),
                player.getCultivationStartedAt() == null ? null : player.getCultivationStartedAt().toString(),
                recoveredHp,
                recoveredMp
        );
    }

    private String cultivationEventType(Player player, long offlineSeconds, long gain, int toxicityPenaltyPercent) {
        if (offlineSeconds < 60 || gain <= 0) {
            return "IDLE";
        }
        if (toxicityPenaltyPercent > 0) {
            return "TOXIN";
        }
        long roll = Math.floorMod(player.getId() + offlineSeconds + gain, 100);
        if (roll >= 94) {
            return "INSIGHT";
        }
        if (roll >= 84) {
            return "AURA_TIDE";
        }
        return "NORMAL";
    }

    private List<String> buildCultivationNarrative(Player player, long offlineSeconds, long gain, int recoveredHp, int recoveredMp, String eventType, boolean settled, double ratePerHour) {
        List<String> narrative = new ArrayList<>();
        if (!playerService.isInCultivation(player) && !settled) {
            narrative.add("你尚未开始闭关。点击闭关后，修为会从入定时刻开始累积。");
            narrative.add("闭关期间只能查看状态，探索、战斗、服丹、突破等行动会暂时锁定。");
            return narrative;
        }
        narrative.add("你在洞府中闭关 " + formatDuration(offlineSeconds) + "，外界尘声渐远，只余灵气沿经脉周天流转。");
        narrative.add("当前修炼速率为每时辰 " + ratePerHour + " 点修为，本次可" + (settled ? "获得" : "预期获得") + "修为 " + gain + " 点。");
        if (recoveredHp > 0) {
            narrative.add("静养调息令气血回稳，本次可" + (settled ? "恢复" : "预期恢复") + "气血 " + recoveredHp + " 点。");
        }
        if (recoveredMp > 0) {
            narrative.add("吐纳间灵力缓缓充盈经脉，本次可" + (settled ? "恢复" : "预期恢复") + "灵力 " + recoveredMp + " 点。");
        }
        narrative.add(switch (eventType) {
            case "INSIGHT" -> "静坐至深处时，一缕明悟从识海浮现。你没有急着破境，而是将这份感悟沉入道基。";
            case "AURA_TIDE" -> "夜半灵气潮汐掠过洞府，阵纹短暂亮起，吐纳效率比平日更顺。";
            case "TOXIN" -> "丹毒仍在经脉间滞留，部分灵气被迫绕行，修炼收益受到压制。";
            case "IDLE" -> "闭关时间尚短，灵气还未形成完整周天，收获有限。";
            default -> "这次闭关平稳无波，胜在气息绵长，修为一寸寸向前推进。";
        });
        narrative.add(settled ? "你收功起身，将这次闭关所得尽数归入丹田。" : "出关后，闭关所得会立即归入当前修为。");
        return narrative;
    }

    private String formatDuration(long seconds) {
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        if (hours > 0) {
            return hours + " 小时 " + minutes + " 分钟";
        }
        if (minutes > 0) {
            return minutes + " 分钟";
        }
        return seconds + " 秒";
    }

    private void advanceRealm(Player player) {
        if (player.getRealmLevel() < 9) {
            // 小境界（境界内 1→9 层）也给少量属性，避免境界内成长完全依赖装备。
            // 增量走 game_config 可热调；若调为 0 则恢复「小境界仅升层、不加属性」的旧行为。
            player.setRealmLevel(player.getRealmLevel() + 1);
            player.setMaxHp(player.getMaxHp() + gameConfigService.intValue("progression.minor_breakthrough.hp_gain", 5));
            player.setMaxMp(player.getMaxMp() + gameConfigService.intValue("progression.minor_breakthrough.mp_gain", 4));
            player.setAttack(player.getAttack() + gameConfigService.intValue("progression.minor_breakthrough.attack_gain", 1));
            player.setDefense(player.getDefense() + gameConfigService.intValue("progression.minor_breakthrough.defense_gain", 1));
            player.setHp(player.getMaxHp());
            player.setMp(player.getMaxMp());
            return;
        }
        // 大境界突破：下一境界与增量均数据驱动（父 spec §2.2 加境界零代码改）。
        int currentOrder = realmService.getRealmOrder(player.getRealm());
        String nextRealm = realmService.getRealmCodeByOrder(currentOrder + 1);
        if (nextRealm == null || nextRealm.equals(player.getRealm())) {
            // 顶境界（如飞升 9 层）已无更高境界，无法继续晋升。
            throw new BusinessException("已至当世最高境界，无法继续晋升：" + realmService.getRealmName(player.getRealm()));
        }
        // 大境界突破增量按"源境界"取 game_config，默认 40/30/8/5（与历史行为及 canonical 曲线对齐）。
        String key = "progression.major_breakthrough." + player.getRealm() + ".";
        RealmAdvancement.apply(player, nextRealm, new RealmAdvancement.Gains(
                gameConfigService.intValue(key + "hp", 40),
                gameConfigService.intValue(key + "mp", 30),
                gameConfigService.intValue(key + "attack", 8),
                gameConfigService.intValue(key + "defense", 5)));
    }

    private record CultivationRateContext(double ratePerHour, double baseRatePerHour, int toxicityPenaltyPercent) {
    }
}
