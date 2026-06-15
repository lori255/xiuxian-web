package com.xiuxian.game.worldboss.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.reward.service.RewardCostRulePreviewService;
import com.xiuxian.game.reward.service.RewardRuleGrantService;
import com.xiuxian.game.world.service.WorldService;
import com.xiuxian.game.worldboss.dto.WorldBossClaimResponse;
import com.xiuxian.game.worldboss.dto.WorldBossContributionResponse;
import com.xiuxian.game.worldboss.dto.WorldBossCurrentResponse;
import com.xiuxian.game.worldboss.dto.WorldBossRewardTierResponse;
import com.xiuxian.game.worldboss.entity.WorldBossAttackLog;
import com.xiuxian.game.worldboss.entity.WorldBossContribution;
import com.xiuxian.game.worldboss.entity.WorldBossRewardTier;
import com.xiuxian.game.worldboss.entity.WorldBossSpawn;
import com.xiuxian.game.worldboss.entity.WorldBossTemplate;
import com.xiuxian.game.worldboss.mapper.WorldBossAttackLogMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossContributionMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossRewardTierMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossSpawnMapper;
import com.xiuxian.game.worldboss.mapper.WorldBossTemplateMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorldBossService {

    private final WorldBossTemplateMapper templateMapper;
    private final WorldBossSpawnMapper spawnMapper;
    private final WorldBossContributionMapper contributionMapper;
    private final WorldBossAttackLogMapper attackLogMapper;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final RewardRuleGrantService rewardRuleGrantService;
    private final RewardCostRulePreviewService rulePreviewService;
    private final WorldBossRewardTierMapper rewardTierMapper;
    private final WorldService worldService;
    private final RealtimeEventService realtimeEventService;
    private final ChatService chatService;
    private final GameConfigService gameConfigService;
    private final com.xiuxian.game.natal.service.NatalArtifactService natalArtifactService;
    private final com.xiuxian.game.realm.service.RealmService realmService;

    public WorldBossService(
            WorldBossTemplateMapper templateMapper,
            WorldBossSpawnMapper spawnMapper,
            WorldBossContributionMapper contributionMapper,
            WorldBossAttackLogMapper attackLogMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            RewardRuleGrantService rewardRuleGrantService,
            RewardCostRulePreviewService rulePreviewService,
            WorldBossRewardTierMapper rewardTierMapper,
            WorldService worldService,
            RealtimeEventService realtimeEventService,
            ChatService chatService,
            GameConfigService gameConfigService,
            com.xiuxian.game.natal.service.NatalArtifactService natalArtifactService,
            com.xiuxian.game.realm.service.RealmService realmService
    ) {
        this.templateMapper = templateMapper;
        this.spawnMapper = spawnMapper;
        this.contributionMapper = contributionMapper;
        this.attackLogMapper = attackLogMapper;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.rewardRuleGrantService = rewardRuleGrantService;
        this.rulePreviewService = rulePreviewService;
        this.rewardTierMapper = rewardTierMapper;
        this.worldService = worldService;
        this.realtimeEventService = realtimeEventService;
        this.chatService = chatService;
        this.gameConfigService = gameConfigService;
        this.natalArtifactService = natalArtifactService;
        this.realmService = realmService;
    }

    private int dailyAttackLimit() {
        return gameConfigService.requiredPositiveInt("worldboss.daily_attack_limit");
    }

    private int topLimit() {
        return gameConfigService.requiredPositiveInt("worldboss.top_limit");
    }

    @Transactional
    public WorldBossCurrentResponse current(Long playerId) {
        WorldBossSpawn spawn = ensureActiveSpawn(LocalDateTime.now());
        return buildCurrent(playerId, spawn);
    }

    @Transactional
    public BattleStartSpec prepareBattleStart(Long playerId, Long spawnId) {
        playerService.requirePlayer(playerId);
        LocalDateTime now = LocalDateTime.now();
        WorldBossSpawn active = ensureActiveSpawn(now);
        if (!active.getId().equals(spawnId)) {
            throw new BusinessException("世界 Boss 已刷新，请重新进入", "WORLD_BOSS_CHANGED");
        }
        if (!"ACTIVE".equals(active.getStatus())) {
            throw new BusinessException("世界 Boss 当前不可挑战", "WORLD_BOSS_NOT_ACTIVE");
        }
        WorldBossTemplate template = requireTemplate(active.getBossCode());
        int todayAttacks = todayAttackCount(playerId, now);
        if (todayAttacks >= dailyAttackLimit()) {
            throw new BusinessException("今日世界 Boss 挑战次数已用尽", "WORLD_BOSS_DAILY_LIMIT");
        }
        if (template.getNpcTemplateId() == null || template.getNpcTemplateId() <= 0) {
            throw new BusinessException("世界 Boss 战斗模板未配置", "WORLD_BOSS_NPC_TEMPLATE_MISSING");
        }
        return new BattleStartSpec(active.getId(), active.getBossCode(), template.getNpcTemplateId(), template.getName());
    }

    @Transactional
    public WorldBossCurrentResponse recordBattleAttempt(Long playerId, BattleStartSpec spec, String battleRoomId) {
        playerService.requirePlayer(playerId);
        LocalDateTime now = LocalDateTime.now();
        WorldBossSpawn active = spawnMapper.selectByIdForUpdate(spec.spawnId());
        if (active == null || !"ACTIVE".equals(active.getStatus())) {
            throw new BusinessException("世界 Boss 当前不可挑战", "WORLD_BOSS_NOT_ACTIVE");
        }
        if (!active.getBossCode().equals(spec.bossCode())) {
            throw new BusinessException("世界 Boss 已刷新，请重新进入", "WORLD_BOSS_CHANGED");
        }
        int todayAttacks = todayAttackCount(playerId, now);
        if (todayAttacks >= dailyAttackLimit()) {
            throw new BusinessException("今日世界 Boss 挑战次数已用尽", "WORLD_BOSS_DAILY_LIMIT");
        }

        WorldBossAttackLog log = new WorldBossAttackLog();
        log.setId(IdWorker.getId());
        log.setSpawnId(active.getId());
        log.setPlayerId(playerId);
        log.setBattleRoomId(battleRoomId);
        log.setDamage(0L);
        log.setBossRemainingHp(active.getRemainingHp());
        log.setSettled(0);
        log.setCreatedAt(now);
        int inserted = attackLogMapper.insert(log);
        if (inserted != 1) {
            throw new BusinessException("世界 Boss 挑战记录保存失败", "WORLD_BOSS_ATTACK_LOG_SAVE_FAILED");
        }
        int counted = contributionMapper.addAttackCount(IdWorker.getId(), active.getId(), playerId, now);
        if (counted < 1) {
            throw new BusinessException("世界 Boss 贡献记录保存失败", "WORLD_BOSS_CONTRIBUTION_SAVE_FAILED");
        }
        return buildCurrent(playerId, active);
    }

    @Transactional
    public BattleContributionResult recordBattleDamage(Long playerId, Long spawnId, String battleRoomId, long damageDelta) {
        if (damageDelta <= 0) {
            return new BattleContributionResult(0, 0, "");
        }
        Player player = playerService.requirePlayer(playerId);
        WorldBossSpawn spawn = spawnMapper.selectByIdForUpdate(spawnId);
        if (spawn == null) {
            return new BattleContributionResult(0, 0, "世界 Boss：本阶段 Boss 已不存在，后续伤害未登记。");
        }
        WorldBossTemplate template = requireTemplate(spawn.getBossCode());
        if (!"ACTIVE".equals(spawn.getStatus()) || safeLong(spawn.getRemainingHp()) <= 0) {
            return new BattleContributionResult(0, safeLong(spawn.getRemainingHp()), "世界 Boss：Boss 已被击退，后续伤害不再计入贡献。");
        }
        LocalDateTime now = LocalDateTime.now();
        long actualDamage = Math.max(0, Math.min(damageDelta, safeLong(spawn.getRemainingHp())));
        long remainingHp = Math.max(0, safeLong(spawn.getRemainingHp()) - actualDamage);
        if (actualDamage <= 0) {
            return new BattleContributionResult(0, remainingHp, "世界 Boss：Boss 已被击退，后续伤害不再计入贡献。");
        }
        int logged = attackLogMapper.addBattleDamage(battleRoomId, actualDamage, remainingHp);
        if (logged != 1) {
            return new BattleContributionResult(0, remainingHp, "世界 Boss：本场战斗贡献已登记过，本次不重复结算。");
        }
        spawn.setRemainingHp(remainingHp);
        spawn.setUpdatedAt(now);
        if (remainingHp == 0) {
            spawn.setStatus("DEFEATED");
            spawn.setDefeatedAt(now);
            spawn.setKillerPlayerId(playerId);
        }
        int updated = spawnMapper.updateById(spawn);
        if (updated != 1) {
            throw new BusinessException("世界 Boss 状态保存失败", "WORLD_BOSS_SAVE_FAILED");
        }
        int contributed = contributionMapper.addContributionDamage(IdWorker.getId(), spawn.getId(), playerId, actualDamage, now);
        if (contributed < 1) {
            throw new BusinessException("世界 Boss 贡献记录保存失败", "WORLD_BOSS_CONTRIBUTION_SAVE_FAILED");
        }
        if (remainingHp == 0) {
            recordBossDefeated(player, template, actualDamage, spawn);
            realtimeEventService.broadcast(RealtimeEventService.WORLD_BOSS_UPDATED, String.valueOf(spawn.getId()), template.getName() + "已被击退");
        } else {
            realtimeEventService.broadcast(RealtimeEventService.WORLD_BOSS_UPDATED, String.valueOf(spawn.getId()), template.getName() + "剩余气血 " + remainingHp);
        }
        realtimeEventService.sendPlayerChanged(playerId);
        return new BattleContributionResult(actualDamage, remainingHp, "");
    }

    @Transactional
    public BattleContributionResult settleBattleOutcome(Long playerId, Long spawnId, String battleRoomId, long damageDealt) {
        WorldBossSpawn spawn = spawnMapper.selectByIdForUpdate(spawnId);
        if (spawn == null) {
            return new BattleContributionResult(0, 0, "世界 Boss：本阶段 Boss 已不存在，未能登记贡献。");
        }
        long remainingHp = safeLong(spawn.getRemainingHp());
        int settled = attackLogMapper.settleBattleAttempt(battleRoomId, remainingHp);
        if (settled != 1) {
            return new BattleContributionResult(0, safeLong(spawn.getRemainingHp()), "世界 Boss：本场战斗贡献已登记过，本次不重复结算。");
        }
        String message = damageDealt > 0
                ? "世界 Boss：本场有效伤害已按每回合实时登记；战报总输出 " + damageDealt + "，Boss 被击退后的输出不计入贡献。"
                : "世界 Boss：本场未造成有效贡献伤害。";
        if (!"ACTIVE".equals(spawn.getStatus()) || remainingHp <= 0) {
            message += " Boss 已被击退，后续伤害不再计入贡献。";
        }
        return new BattleContributionResult(0, remainingHp, message);
    }

    @Transactional
    public WorldBossClaimResponse claim(Long playerId, Long spawnId) {
        playerService.requirePlayer(playerId);
        WorldBossSpawn spawn = requireSpawn(spawnId);
        WorldBossTemplate template = requireTemplate(spawn.getBossCode());
        WorldBossContribution contribution = contributionMapper.selectBySpawnAndPlayerForUpdate(spawnId, playerId);
        if (contribution == null || safeLong(contribution.getDamage()) <= 0) {
            throw new BusinessException("尚未造成贡献伤害，无法领取", "WORLD_BOSS_NO_CONTRIBUTION");
        }
        if (safeInt(contribution.getRewardClaimed()) == 1) {
            throw new BusinessException("世界 Boss 奖励已领取", "WORLD_BOSS_REWARD_CLAIMED");
        }
        RewardTier tier = bestEligibleTier(template, spawn.getMaxHp(), contribution.getDamage())
                .orElseThrow(() -> new BusinessException("贡献伤害未达到奖励档", "WORLD_BOSS_TIER_NOT_ELIGIBLE"));
        int marked = contributionMapper.markRewardClaimed(spawnId, playerId, tier.code(), LocalDateTime.now());
        if (marked != 1) {
            throw new BusinessException("世界 Boss 奖励已领取", "WORLD_BOSS_REWARD_CLAIMED");
        }
        RewardSummary reward = rewardRuleGrantService.grantWorldBossTier(playerId, template, tier.code(), spawnId);
        // 本命法宝胚临时来源：贡献档达「主力」及以上者，每角色首次赠送一枚法宝胚（三期周本上线后由配置切换关闭）。
        boolean embryoGranted = natalArtifactService.tryGrantEmbryoOnWorldBossTier(playerId, tier.code());
        if (embryoGranted) {
            Player claimer = playerMapper.selectById(playerId);
            String nickname = claimer == null ? "一位修士" : claimer.getNickname();
            chatService.broadcastSystem("【本命机缘】" + nickname + " 在围剿 " + template.getName()
                    + " 中立下大功，得一枚本命法宝胚，可凝炼专属本命法宝。");
        }
        realtimeEventService.sendPlayerInventoryChanged(playerId,
                RealtimeEventService.WORLD_BOSS_UPDATED);
        WorldBossCurrentResponse boss = buildCurrent(playerId, requireSpawn(spawnId));
        return new WorldBossClaimResponse(tier.code(), tier.label(), reward, boss);
    }

    private WorldBossSpawn ensureActiveSpawn(LocalDateTime now) {
        spawnMapper.expireOldActive(now);
        WorldBossSpawn active = spawnMapper.selectActiveForUpdate(now);
        if (active != null) {
            return active;
        }
        WorldBossTemplate template = nextRotationTemplate();
        WorldBossSpawn spawn = new WorldBossSpawn();
        spawn.setId(IdWorker.getId());
        spawn.setBossCode(template.getCode());
        spawn.setStatus("ACTIVE");
        spawn.setMaxHp(template.getMaxHp());
        spawn.setRemainingHp(template.getMaxHp());
        spawn.setStartedAt(now);
        spawn.setEndsAt(now.plusHours(Math.max(1, template.getDurationHours())));
        spawn.setCreatedAt(now);
        spawn.setUpdatedAt(now);
        int inserted = spawnMapper.insert(spawn);
        if (inserted != 1) {
            throw new BusinessException("世界 Boss 刷新失败", "WORLD_BOSS_SPAWN_FAILED");
        }
        worldService.recordChronicle(null, "WORLD_BOSS_SPAWN", template.getName() + "现世",
                template.getName() + "撕裂灵潮现身，各地修士可按造成伤害累计贡献奖励。",
                "{\"spawnId\":\"" + spawn.getId() + "\",\"bossCode\":\"" + template.getCode() + "\"}");
        realtimeEventService.broadcast(RealtimeEventService.WORLD_BOSS_UPDATED, String.valueOf(spawn.getId()), template.getName() + "现世");
        chatService.broadcastSystem("【世界 Boss】" + template.getName() + "（" + realmLabel(template.getRealm()) + "）撕裂灵潮现身，持续 " + template.getDurationHours() + " 时辰，各地修士可前往围剿，按贡献获取奖励。");
        return spawn;
    }

    private WorldBossCurrentResponse buildCurrent(Long playerId, WorldBossSpawn spawn) {
        WorldBossTemplate template = requireTemplate(spawn.getBossCode());
        WorldBossContribution contribution = playerId == null
                ? null
                : contributionMapper.selectBySpawnAndPlayer(spawn.getId(), playerId);
        long myDamage = contribution == null ? 0 : safeLong(contribution.getDamage());
        List<RewardTier> tiers = rewardTiers(template);
        WorldBossRewardTierResponse bestEligible = tiers.stream()
                .filter(tier -> tier.eligible(spawn.getMaxHp(), myDamage))
                .max(Comparator.comparingLong(tier -> tier.thresholdDamage(spawn.getMaxHp())))
                .map(tier -> toRewardTierResponse(tier, spawn.getMaxHp(), myDamage))
                .orElse(null);
        return new WorldBossCurrentResponse(
                spawn.getId(),
                spawn.getBossCode(),
                template.getName(),
                template.getRealm(),
                spawn.getStatus(),
                safeLong(spawn.getMaxHp()),
                safeLong(spawn.getRemainingHp()),
                time(spawn.getStartedAt()),
                time(spawn.getEndsAt()),
                time(spawn.getDefeatedAt()),
                0,
                playerId == null ? 0 : todayAttackCount(playerId, LocalDateTime.now()),
                dailyAttackLimit(),
                myDamage,
                contribution == null ? 0 : safeInt(contribution.getAttackCount()),
                contribution == null ? null : time(contribution.getLastAttackAt()),
                0,
                contribution != null && safeInt(contribution.getRewardClaimed()) == 1,
                contribution == null ? "" : nullToBlank(contribution.getClaimedTier()),
                bestEligible,
                tiers.stream().map(tier -> toRewardTierResponse(tier, spawn.getMaxHp(), myDamage)).toList(),
                topContributions(spawn)
        );
    }

    private int todayAttackCount(Long playerId, LocalDateTime now) {
        LocalDateTime from = now.toLocalDate().atStartOfDay();
        LocalDateTime to = from.plusDays(1);
        return attackLogMapper.countPlayerAttacksBetween(playerId, from, to);
    }

    private List<WorldBossContributionResponse> topContributions(WorldBossSpawn spawn) {
        List<WorldBossContribution> rows = contributionMapper.selectTop(spawn.getId(), topLimit()).stream()
                .filter(row -> safeLong(row.getDamage()) > 0)
                .toList();
        Map<Long, String> names = new HashMap<>();
        for (WorldBossContribution row : rows) {
            Player player = playerMapper.selectById(row.getPlayerId());
            names.put(row.getPlayerId(), player == null ? "未知修士" : player.getNickname());
        }
        return rows.stream()
                .map(row -> new WorldBossContributionResponse(
                        row.getPlayerId(),
                        names.getOrDefault(row.getPlayerId(), "未知修士"),
                        safeLong(row.getDamage()),
                        safeInt(row.getAttackCount()),
                        percent(safeLong(row.getDamage()), safeLong(spawn.getMaxHp())),
                        time(row.getLastAttackAt())
                ))
                .toList();
    }

    private WorldBossRewardTierResponse toRewardTierResponse(RewardTier tier, long maxHp, long myDamage) {
        return new WorldBossRewardTierResponse(
                tier.code(),
                tier.label(),
                tier.thresholdDamage(maxHp),
                tier.minPercent(),
                rulePreviewService.rewardPreviewByRuleId(tier.rewardRuleId()),
                tier.eligible(maxHp, myDamage)
        );
    }

    private Optional<RewardTier> bestEligibleTier(WorldBossTemplate template, long maxHp, long damage) {
        return rewardTiers(template).stream()
                .filter(tier -> tier.eligible(maxHp, damage))
                .max(Comparator.comparingLong(tier -> tier.thresholdDamage(maxHp)));
    }

    private List<RewardTier> rewardTiers(WorldBossTemplate template) {
        List<WorldBossRewardTier> rows = rewardTierMapper.selectList(new LambdaQueryWrapper<WorldBossRewardTier>()
                .eq(WorldBossRewardTier::getBossTemplateId, template.getId())
                .eq(WorldBossRewardTier::getEnabled, 1)
                .orderByAsc(WorldBossRewardTier::getPriority)
                .orderByAsc(WorldBossRewardTier::getId));
        if (rows.isEmpty()) {
            throw new BusinessException("世界 Boss 贡献奖励未配置", "WORLD_BOSS_REWARD_INVALID");
        }
        List<RewardTier> tiers = new ArrayList<>();
        for (WorldBossRewardTier row : rows) {
            tiers.add(new RewardTier(
                    row.getTierCode(),
                    row.getLabel(),
                    Math.max(0, row.getMinDamage() == null ? 0 : row.getMinDamage()),
                    row.getMinPercent() == null ? 0 : Math.max(0, row.getMinPercent().doubleValue()),
                    row.getRewardRuleId()
            ));
        }
        return tiers;
    }

    // 轮换刷新：每次新刷出的 Boss 取「上一只之后的下一个启用模板」，循环遍历各境界 Boss。
    private WorldBossTemplate nextRotationTemplate() {
        List<WorldBossTemplate> templates = templateMapper.selectList(new LambdaQueryWrapper<WorldBossTemplate>()
                .eq(WorldBossTemplate::getEnabled, 1)
                .orderByAsc(WorldBossTemplate::getId));
        if (templates.isEmpty()) {
            throw new BusinessException("世界 Boss 模板未配置", "WORLD_BOSS_TEMPLATE_MISSING");
        }
        WorldBossSpawn last = spawnMapper.selectList(new LambdaQueryWrapper<WorldBossSpawn>()
                        .orderByDesc(WorldBossSpawn::getId)
                        .last("LIMIT 1"))
                .stream()
                .findFirst()
                .orElse(null);
        if (last == null) {
            return templates.get(0);
        }
        int index = -1;
        for (int i = 0; i < templates.size(); i++) {
            if (templates.get(i).getCode().equals(last.getBossCode())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return templates.get(0);
        }
        return templates.get((index + 1) % templates.size());
    }

    private WorldBossTemplate requireTemplate(String bossCode) {
        WorldBossTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<WorldBossTemplate>()
                .eq(WorldBossTemplate::getCode, bossCode)
                .last("LIMIT 1"));
        if (template == null) {
            throw new BusinessException("世界 Boss 模板不存在", "WORLD_BOSS_TEMPLATE_MISSING");
        }
        return template;
    }

    private WorldBossSpawn requireSpawn(Long spawnId) {
        WorldBossSpawn spawn = spawnMapper.selectById(spawnId);
        if (spawn == null) {
            throw new BusinessException("世界 Boss 不存在", "WORLD_BOSS_NOT_FOUND");
        }
        return spawn;
    }

    private void recordBossDefeated(Player player, WorldBossTemplate template, long damage, WorldBossSpawn spawn) {
        worldService.recordChronicle(player.getId(), "WORLD_BOSS_DEFEAT", template.getName() + "被击退",
                player.getNickname() + "完成最后一击，造成 " + damage + " 点伤害。贡献奖励仍按各自累计伤害领取。",
                "{\"spawnId\":\"" + spawn.getId() + "\",\"bossCode\":\"" + template.getCode() + "\",\"killerPlayerId\":\"" + player.getId() + "\"}");
    }

    private long safeLong(Long value) {
        return value == null ? 0 : value;
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private String realmLabel(String realm) {
        // 数据驱动：境界名取 realm_template，新境界自动正确显示（父 spec §2.2）。
        return realmService.getRealmName(realm);
    }

    private double percent(long value, long max) {
        if (max <= 0) {
            return 0;
        }
        return Math.round(value * 10000.0 / max) / 100.0;
    }

    private String time(LocalDateTime value) {
        return value == null ? null : value.toString();
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }

    record RewardTier(String code, String label, long minDamage, double minPercent, Long rewardRuleId) {
        long thresholdDamage(long maxHp) {
            long percentDamage = minPercent <= 0 ? 0 : (long) Math.ceil(maxHp * minPercent / 100.0);
            return Math.max(minDamage, percentDamage);
        }

        boolean eligible(long maxHp, long damage) {
            return damage >= thresholdDamage(maxHp);
        }
    }

    public record BattleStartSpec(Long spawnId, String bossCode, Long npcTemplateId, String sourceName) {
    }

    public record BattleContributionResult(long damage, long remainingHp, String message) {
    }
}
