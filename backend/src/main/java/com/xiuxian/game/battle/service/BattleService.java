package com.xiuxian.game.battle.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.dto.BattleActionRequest;
import com.xiuxian.game.battle.event.SecretRealmBattleFinishedEvent;
import com.xiuxian.game.battle.event.TowerBattleFinishedEvent;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.battle.dto.BattleHistoryResponse;
import com.xiuxian.game.battle.dto.BattlePrepareResponse;
import com.xiuxian.game.battle.dto.PlayerChallengeResponse;
import com.xiuxian.game.battle.dto.StartNpcBattleRequest;
import com.xiuxian.game.battle.dto.TrainingSimulationResponse;
import com.xiuxian.game.chat.service.ChatPresenceService;
import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleFollowUpAction;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.battle.mapper.BattleRoomStateMapper;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleRoomState;
import com.xiuxian.game.battle.model.BattleStats;
import com.xiuxian.game.battle.model.BattleSummary;
import com.xiuxian.game.battle.model.BattleSupply;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcSkillMapper;
import com.xiuxian.game.npc.service.NpcDecisionService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.npc.service.NpcService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerSkill;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillEffect;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillEffectMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sky.service.SkyPhenomenonService;
import com.xiuxian.game.tower.service.TowerEncounterService;
import com.xiuxian.game.world.service.WorldMapService;
import com.xiuxian.game.world.service.WorldService;
import com.xiuxian.game.worldboss.service.WorldBossService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class BattleService {

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerEquipmentMapper playerEquipmentMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerSkillMapper playerSkillMapper;
    private final SkillMapper skillMapper;
    private final SkillEffectMapper skillEffectMapper;
    private final NpcSkillMapper npcSkillMapper;
    private final NpcService npcService;
    private final NpcDecisionService npcDecisionService;
    private final BattleRecordMapper battleRecordMapper;
    private final BattleRoomStateMapper battleRoomStateMapper;
    private final BattleRewardResolver battleRewardResolver;
    private final GoalService goalService;
    private final RankingService rankingService;
    private final WorldService worldService;
    private final WorldMapService worldMapService;
    private final WorldBossService worldBossService;
    private final ChatPresenceService chatPresenceService;
    private final RealtimeEventService realtimeEventService;
    private final SkyPhenomenonService skyPhenomenonService;
    private final TowerEncounterService towerEncounterService;
    private final ApplicationEventPublisher eventPublisher;
    private final StringRedisTemplate redisTemplate;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;
    private final GameConfigService gameConfigService;
    private final com.xiuxian.game.realm.service.RealmService realmService;
    private final long roundSeconds;
    private final long roomTtlMinutes;
    private final DefaultRedisScript<Long> saveRoomIfVersionScript;

    public BattleService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerEquipmentMapper playerEquipmentMapper,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerSkillMapper playerSkillMapper,
            SkillMapper skillMapper,
            SkillEffectMapper skillEffectMapper,
            NpcService npcService,
            NpcDecisionService npcDecisionService,
            NpcSkillMapper npcSkillMapper,
            BattleRecordMapper battleRecordMapper,
            BattleRoomStateMapper battleRoomStateMapper,
            BattleRewardResolver battleRewardResolver,
            GoalService goalService,
            RankingService rankingService,
            WorldService worldService,
            WorldMapService worldMapService,
            WorldBossService worldBossService,
            ChatPresenceService chatPresenceService,
            RealtimeEventService realtimeEventService,
            SkyPhenomenonService skyPhenomenonService,
            TowerEncounterService towerEncounterService,
            ApplicationEventPublisher eventPublisher,
            StringRedisTemplate redisTemplate,
            SimpMessagingTemplate messagingTemplate,
            ObjectMapper objectMapper,
            GameConfigService gameConfigService,
            com.xiuxian.game.realm.service.RealmService realmService,
            @Value("${game.battle.round-seconds}") long roundSeconds,
            @Value("${game.battle.room-ttl-minutes}") long roomTtlMinutes
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerEquipmentMapper = playerEquipmentMapper;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerSkillMapper = playerSkillMapper;
        this.skillMapper = skillMapper;
        this.skillEffectMapper = skillEffectMapper;
        this.npcService = npcService;
        this.npcDecisionService = npcDecisionService;
        this.npcSkillMapper = npcSkillMapper;
        this.battleRecordMapper = battleRecordMapper;
        this.battleRoomStateMapper = battleRoomStateMapper;
        this.battleRewardResolver = battleRewardResolver;
        this.goalService = goalService;
        this.rankingService = rankingService;
        this.worldService = worldService;
        this.worldMapService = worldMapService;
        this.worldBossService = worldBossService;
        this.chatPresenceService = chatPresenceService;
        this.realtimeEventService = realtimeEventService;
        this.skyPhenomenonService = skyPhenomenonService;
        this.towerEncounterService = towerEncounterService;
        this.eventPublisher = eventPublisher;
        this.redisTemplate = redisTemplate;
        this.messagingTemplate = messagingTemplate;
        this.objectMapper = objectMapper;
        this.gameConfigService = gameConfigService;
        this.realmService = realmService;
        this.roundSeconds = roundSeconds;
        this.roomTtlMinutes = roomTtlMinutes;
        this.saveRoomIfVersionScript = new DefaultRedisScript<>("""
                local raw = redis.call('GET', KEYS[1])
                if not raw then
                    return 0
                end
                local version = cjson.decode(raw)['version'] or 0
                if tostring(version) ~= ARGV[1] then
                    return 0
                end
                redis.call('SET', KEYS[1], ARGV[2], 'EX', ARGV[3])
                return 1
                """, Long.class);
    }

    private int maxBattleSupplies() {
        return gameConfigService.requiredPositiveInt("battle.max_supplies");
    }

    private String retreatTalismanCode() {
        return gameConfigService.requiredValue("battle.retreat_talisman_code");
    }

    private int winRateSafeThreshold() {
        return gameConfigService.requiredPositiveInt("battle.winrate.safe_threshold");
    }

    private int winRateEvenThreshold() {
        return gameConfigService.requiredPositiveInt("battle.winrate.even_threshold");
    }

    private int winRateDangerThreshold() {
        return gameConfigService.requiredPositiveInt("battle.winrate.danger_threshold");
    }

    @Transactional
    public BattleRoom startNpcBattle(Long playerId, StartNpcBattleRequest request) {
        return startNpcBattleInternal(playerId, request, null);
    }

    @Transactional
    public BattleRoom startWorldBossBattle(Long playerId, StartNpcBattleRequest request, WorldBossService.BattleStartSpec spec) {
        if (!"WORLD_BOSS".equals(normalizeSourceType(request.sourceType())) || !String.valueOf(spec.spawnId()).equals(request.sourceId())) {
            throw new BusinessException("世界 Boss 战斗来源不匹配", "WORLD_BOSS_BATTLE_SOURCE_INVALID");
        }
        return startNpcBattleInternal(playerId, request, room -> worldBossService.recordBattleAttempt(playerId, spec, room.roomId()));
    }

    /** 用已按威胁度缩放好的 NpcTemplate 直接开战（秘境守关战等场景）。 */
    @Transactional
    public BattleRoom startNpcBattle(Long playerId, NpcTemplate sourceNpc, String sourceType, String sourceId, String sourceName) {
        StartNpcBattleRequest request = new StartNpcBattleRequest(sourceNpc.getId(), sourceType, sourceId, sourceName, null);
        return startNpcBattleInternal(playerId, request, sourceNpc, null);
    }

    private BattleRoom startNpcBattleInternal(Long playerId, StartNpcBattleRequest request, java.util.function.Consumer<BattleRoom> beforeCreate) {
        return startNpcBattleInternal(playerId, request, null, beforeCreate);
    }

    private BattleRoom startNpcBattleInternal(Long playerId, StartNpcBattleRequest request, NpcTemplate sourceNpc, java.util.function.Consumer<BattleRoom> beforeCreate) {
        Player player = playerService.requirePlayer(playerId);
        NpcTemplate npc = sourceNpc == null ? npcService.requireTemplate(requireNpcTemplateId(request.npcTemplateId())) : sourceNpc;
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        String sourceType = normalizeSourceType(request.sourceType());
        String sourceName = normalizeSourceName(request.sourceName(), npc);
        // 心魔塔为满状态推演：用满血满灵开战，且结算不回写真实气血/灵力（见 applyFinishedTowerBattleEffects）。
        boolean fullStateSnapshot = "TOWER".equals(sourceType);
        int snapshotHp = fullStateSnapshot ? stats.maxHp() : stats.hp();
        int snapshotMp = fullStateSnapshot ? stats.maxMp() : stats.mp();
        String roomId = UUID.randomUUID().toString();
        reserveActiveBattleSlot(playerId, roomId);
        try {
            List<BattleSupply> supplies = reserveBattleSupplies(playerId, request.supplyCodes());
            BattleRoom room = BattleRoom.singleUnit(
                    roomId,
                    0,
                    playerId,
                    npc.getId(),
                    null,
                    false,
                    false,
                    null,
                    "",
                    null,
                    "",
                    sourceType,
                    request.sourceId(),
                    sourceName,
                    "ACTIVE",
                    1,
                    Instant.now().plusSeconds(roundSeconds),
                    new BattleFighter(
                            "player:" + player.getId(),
                            player.getNickname(),
                            "PLAYER",
                            player.getId(),
                            player.getSpiritRoot(),
                            player.getRealm(),
                            player.getRealmLevel(),
                            snapshotHp,
                            stats.maxHp(),
                            snapshotMp,
                            stats.maxMp(),
                            stats.attack(),
                            stats.defense(),
                            List.of()
                    ),
                    new BattleFighter(
                            "npc:" + npc.getId(),
                            npc.getName(),
                            "NPC",
                            npc.getId(),
                            "",
                            npc.getRealm(),
                            npc.getRealmLevel(),
                            npc.getMaxHp(),
                            npc.getMaxHp(),
                            npc.getMaxMp(),
                            npc.getMaxMp(),
                            npc.getAttack(),
                            npc.getDefense(),
                            List.of()
                    ),
                    supplies,
                    Map.of(),
                    Map.of(),
                    null,
                    null,
                    null,
                    List.of("战斗开始：" + sourceName + "：" + player.getNickname() + " 遭遇 " + npc.getName())
            );
            if (beforeCreate != null) {
                beforeCreate.accept(room);
            }
            createRoom(room);
            if (!supplies.isEmpty()) {
                realtimeEventService.sendPlayerInventoryChanged(playerId);
            }
            publish(room);
            return room;
        } catch (RuntimeException exception) {
            redisTemplate.delete(activeBattleKey(playerId));
            throw exception;
        }
    }

    public BattlePrepareResponse prepareSourceBattle(Long playerId, String sourceType, String sourceId, String sourceName) {
        String normalizedSourceType = normalizeSourceType(sourceType);
        NpcTemplate npc = resolveSourceNpcTemplate(playerId, normalizedSourceType, sourceId);
        String resolvedSourceName = resolveSourceName(normalizedSourceType, sourceId, sourceName);
        return prepareNpcBattle(playerId, npc, normalizedSourceType, resolvedSourceName);
    }

    @Transactional
    public BattleRoom startSourceBattle(Long playerId, StartNpcBattleRequest request) {
        String normalizedSourceType = normalizeSourceType(request.sourceType());
        NpcTemplate npc = resolveSourceNpcTemplate(playerId, normalizedSourceType, request.sourceId());
        String resolvedSourceName = resolveSourceName(normalizedSourceType, request.sourceId(), request.sourceName());
        StartNpcBattleRequest resolvedRequest = new StartNpcBattleRequest(npc.getId(), normalizedSourceType, request.sourceId(), resolvedSourceName, request.supplyCodes());
        return startNpcBattleInternal(playerId, resolvedRequest, npc, null);
    }

    @Transactional
    public PlayerChallengeResponse challengePlayer(Long challengerId, Long defenderId) {
        Player challenger = playerService.requirePlayer(challengerId);
        Player defender = requireBattlePlayer(defenderId, "挑战对象不存在");
        if (challengerId.equals(defenderId)) {
            throw new BusinessException("不能挑战自己");
        }
        if (playerService.isInCultivation(challenger)) {
            throw new BusinessException("闭关中不能发起切磋");
        }
        boolean defenderOnline = chatPresenceService.isOnline(defenderId);
        if (!defenderOnline) {
            BattleRoom room = createPlayerBattleRoom(challenger, defender, true, "离线自动应战");
            return new PlayerChallengeResponse("AUTO_STARTED", "", String.valueOf(challengerId), challenger.getNickname(), String.valueOf(defenderId), defender.getNickname(), room, defender.getNickname() + "当前不在线，已由系统自动应战。");
        }
        String challengeId = UUID.randomUUID().toString();
        PlayerChallengeInvite invite = new PlayerChallengeInvite(challengeId, challengerId, challenger.getNickname(), defenderId, defender.getNickname(), LocalDateTime.now().plusSeconds(60));
        try {
            redisTemplate.opsForValue().set(challengeKey(challengeId), objectMapper.writeValueAsString(invite), Duration.ofSeconds(60));
        } catch (JsonProcessingException exception) {
            throw new BusinessException("挑战邀请生成失败");
        }
        realtimeEventService.sendToPlayer(defenderId, RealtimeEventService.BATTLE_CHALLENGE_INVITE, challengeId, toJson(invite));
        return new PlayerChallengeResponse("PENDING", challengeId, String.valueOf(challengerId), challenger.getNickname(), String.valueOf(defenderId), defender.getNickname(), null, "已向" + defender.getNickname() + "发出切磋邀请。");
    }

    @Transactional
    public PlayerChallengeResponse respondPlayerChallenge(Long defenderId, String challengeId, boolean accepted) {
        PlayerChallengeInvite invite = readInvite(challengeId);
        if (!defenderId.equals(invite.defenderId())) {
            throw new BusinessException("无权处理该挑战");
        }
        redisTemplate.delete(challengeKey(challengeId));
        Player challenger = requireBattlePlayer(invite.challengerId(), "挑战发起人不存在");
        Player defender = playerService.requirePlayer(defenderId);
        if (!accepted) {
            realtimeEventService.sendToPlayer(invite.challengerId(), RealtimeEventService.BATTLE_CHALLENGE_UPDATED, challengeId, invite.defenderName() + "拒绝了切磋邀请。");
            return new PlayerChallengeResponse("DECLINED", challengeId, String.valueOf(invite.challengerId()), invite.challengerName(), String.valueOf(defenderId), invite.defenderName(), null, "已拒绝切磋邀请。");
        }
        BattleRoom room = createPlayerBattleRoom(challenger, defender, false, "在线切磋");
        realtimeEventService.sendToPlayer(invite.challengerId(), RealtimeEventService.BATTLE_CHALLENGE_UPDATED, room.roomId(), "切磋已开始");
        return new PlayerChallengeResponse("STARTED", challengeId, String.valueOf(invite.challengerId()), invite.challengerName(), String.valueOf(defenderId), invite.defenderName(), room, "已接受切磋，斗法开始。");
    }

    public BattlePrepareResponse prepareNpcBattle(Long playerId, Long npcTemplateId, String sourceType, String sourceName) {
        Player player = playerService.requirePlayer(playerId);
        NpcTemplate npc = npcService.requireTemplate(npcTemplateId);
        return prepareNpcBattle(player, npc, sourceType, sourceName);
    }

    private BattlePrepareResponse prepareNpcBattle(Long playerId, NpcTemplate npc, String sourceType, String sourceName) {
        Player player = playerService.requirePlayer(playerId);
        return prepareNpcBattle(player, npc, sourceType, sourceName);
    }

    private BattlePrepareResponse prepareNpcBattle(Player player, NpcTemplate npc, String sourceType, String sourceName) {
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        int playerPower = stats.powerScore();
        int npcPower = playerService.combatPower(npc.getMaxHp(), npc.getMaxMp(), npc.getAttack(), npc.getDefense(), npc.getRealm(), npc.getRealmLevel());
        int winRate = estimateWinRate(playerPower, npcPower);
        String level;
        String recommendation;
        if (winRate >= winRateSafeThreshold()) {
            level = "SAFE";
            recommendation = "适合直接挑战";
        } else if (winRate >= winRateEvenThreshold()) {
            level = "EVEN";
            recommendation = "可以一战，建议保留灵力";
        } else if (winRate >= winRateDangerThreshold()) {
            level = "DANGER";
            recommendation = "建议先准备丹药或调整功法";
        } else {
            level = "AVOID";
            recommendation = "暂不建议挑战，可先提升战力";
        }
        List<String> hints = new ArrayList<>();
        hints.add("装配至少 1 门主动功法，确保灵力足够施展。");
        if (npc.getAttack() > stats.defense()) {
            hints.add("对方攻势高于你的防御，建议携带恢复丹药或使用守势。");
        }
        if (npc.getDefense() >= stats.attack()) {
            hints.add("对方防御较高，建议使用高伤害或破防功法。");
        }
        if (npc.getMaxMp() > stats.maxMp()) {
            hints.add("对方灵力更充足，避免拖入持久战。");
        }
        String normalizedSourceType = normalizeSourceType(sourceType);
        return new BattlePrepareResponse(
                npc.getId(),
                npc.getName(),
                realmText(npc.getRealm(), npc.getRealmLevel()),
                playerPower,
                npcPower,
                winRate,
                level,
                recommendation,
                normalizedSourceType,
                normalizeSourceName(sourceName, npc),
                hints,
                failureBranches(normalizedSourceType),
                retreatCosts(normalizedSourceType),
                linkedSystems(normalizedSourceType)
        );
    }

    private BattleRoom createPlayerBattleRoom(Player challenger, Player defender, boolean defenderAuto, String sourceName) {
        String roomId = UUID.randomUUID().toString();
        reserveActiveBattleSlot(challenger.getId(), roomId);
        boolean defenderReserved = false;
        try {
            if (!defenderAuto) {
                reserveActiveBattleSlot(defender.getId(), roomId);
                defenderReserved = true;
            }
            BattleRoom room = BattleRoom.singleUnit(
                    roomId,
                    0,
                    challenger.getId(),
                    null,
                    defender.getId(),
                    true,
                    defenderAuto,
                    null,
                    "",
                    null,
                    "",
                    "PVP",
                    String.valueOf(defender.getId()),
                    sourceName,
                    "ACTIVE",
                    1,
                    Instant.now().plusSeconds(roundSeconds),
                    fighterFromPlayer(challenger),
                    fighterFromPlayer(defender),
                    List.of(),
                    Map.of(),
                    Map.of(),
                    null,
                    null,
                    null,
                    List.of("战斗开始：" + challenger.getNickname() + " 向 " + defender.getNickname() + " 发起切磋" + (defenderAuto ? "，对方离线自动应战" : "，双方在线应战"))
            );
            createRoom(room);
            publish(room);
            return room;
        } catch (RuntimeException exception) {
            redisTemplate.delete(activeBattleKey(challenger.getId()));
            if (defenderReserved) {
                redisTemplate.delete(activeBattleKey(defender.getId()));
            }
            throw exception;
        }
    }

    private BattleFighter fighterFromPlayer(Player player) {
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        return new BattleFighter(
                "player:" + player.getId(),
                player.getNickname(),
                "PLAYER",
                player.getId(),
                player.getSpiritRoot(),
                player.getRealm(),
                player.getRealmLevel(),
                stats.maxHp(),
                stats.maxHp(),
                stats.maxMp(),
                stats.maxMp(),
                stats.attack(),
                stats.defense(),
                List.of()
        );
    }

    public BattleRoom getRoom(String roomId) {
        return readRoom(roomId);
    }

    public List<BattleHistoryResponse> history(Long playerId) {
        playerService.requirePlayer(playerId);
        return battleRecordMapper.selectPage(Page.of(1, 50), new LambdaQueryWrapper<BattleRecord>()
                        .eq(BattleRecord::getAttackerId, playerId)
                        .or()
                        .eq(BattleRecord::getDefenderId, playerId)
                        .orderByDesc(BattleRecord::getCreatedAt))
                .getRecords()
                .stream()
                .map(record -> new BattleHistoryResponse(
                        record.getId(),
                        record.getBattleType(),
                        record.getDefenderNpcTemplateId(),
                        record.getWinnerId(),
                        record.getWinnerId() != null && record.getWinnerId().equals(playerId) ? "WIN" : "LOSE",
                        record.getBattleLogJson(),
                        record.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public BattleRoom getRoom(Long playerId, String roomId) {
        BattleRoom room = readRoom(roomId);
        if (!canAccessRoom(playerId, room)) {
            throw new BusinessException("无权查看该战斗");
        }
        if (!"ACTIVE".equals(room.status()) || !isTurnExpired(room)) {
            return room;
        }
        return resolveExpiredTurn(room);
    }

    private BattleRoom readRoom(String roomId) {
        Object raw = redisTemplate.opsForValue().get(roomKey(roomId));
        if (raw == null) {
            BattleRoomState state = battleRoomStateMapper.selectById(roomId);
            if (state == null || state.getRoomJson() == null || state.getRoomJson().isBlank()) {
                throw new BusinessException("战斗房间不存在或已过期");
            }
            raw = state.getRoomJson();
            redisTemplate.opsForValue().set(roomKey(roomId), String.valueOf(raw), Duration.ofMinutes(roomTtlMinutes));
        }
        try {
            BattleRoom room = objectMapper.readValue(String.valueOf(raw), BattleRoom.class);
            // schemaVersion 守卫：发版前已强制结清全部 v1 房；若仍读到 v1（units 缺失或 schemaVersion≠2），
            // 直接判为过期，避免多单位逻辑下游 NPE。不做双格式解析（设计约定）。
            if (room.schemaVersion() == null || room.schemaVersion() != BattleRoom.SCHEMA_VERSION
                    || room.units() == null || room.units().isEmpty()) {
                throw new BusinessException("战斗已过期，请重新发起");
            }
            return room;
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战斗状态损坏");
        }
    }

    public TrainingSimulationResponse simulateTraining(Long playerId, StartNpcBattleRequest request) {
        Player player = playerService.requirePlayer(playerId);        NpcTemplate npc = npcService.requireTemplate(request.npcTemplateId());
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        int playerPower = stats.powerScore();
        int npcPower = playerService.combatPower(npc.getMaxHp(), npc.getMaxMp(), npc.getAttack(), npc.getDefense(), npc.getRealm(), npc.getRealmLevel());
        int winRate = estimateWinRate(playerPower, npcPower);
        int playerDamage = Math.max(1, stats.attack() + gameConfigService.intValue("battle.training.player_damage_base", 32) - npc.getDefense());
        int npcDamage = Math.max(1, npc.getAttack() + gameConfigService.intValue("battle.training.npc_damage_base", 24) - stats.defense());
        int playerRoundsToWin = (int) Math.ceil(npc.getMaxHp() / (double) playerDamage);
        int npcRoundsToWin = (int) Math.ceil(stats.maxHp() / (double) npcDamage);
        int estimatedRounds = Math.max(1, Math.min(playerRoundsToWin, npcRoundsToWin));
        String level;
        String recommendation;
        if (winRate >= winRateSafeThreshold()) {
            level = "SAFE";
            recommendation = "适合练手";
        } else if (winRate >= winRateEvenThreshold()) {
            level = "EVEN";
            recommendation = "可以一战";
        } else if (winRate >= winRateDangerThreshold()) {
            level = "DANGER";
            recommendation = "建议备丹";
        } else {
            level = "AVOID";
            recommendation = "暂不建议";
        }
        List<String> narrative = List.of(
                "木人阁按你当前气血、灵力、攻防推演对阵 " + npc.getName() + "。",
                "预计胜率约 " + winRate + "%，关键差距来自战力 " + playerPower + " 对 " + npcPower + "。",
                "若只使用基础剑气推演，预计 " + estimatedRounds + " 回合内分出胜负。",
                recommendation
        );
        return new TrainingSimulationResponse(npc.getId(), npc.getName(), playerPower, npcPower, winRate, estimatedRounds, level, recommendation, narrative);
    }

    @Transactional
    public BattleRoom useSkill(Long playerId, String roomId, BattleActionRequest request) {
        String lockKey = battleLockKey(roomId);
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(5));
        if (!Boolean.TRUE.equals(locked)) {
            throw new BusinessException("战斗处理中，请稍后");
        }
        try {
            BattleRoom room = readRoom(roomId);
            if (!canAccessRoom(playerId, room)) {
                throw new BusinessException("无权操作该战斗");
            }
            if (!"ACTIVE".equals(room.status())) {
                return room;
            }
            if (Boolean.TRUE.equals(room.pvp())) {
                BattleRoom responseRoom = usePlayerChallengeSkill(playerId, room, request);
                publish(responseRoom);
                return responseRoom;
            }
            NpcTemplate npcTemplate = npcService.requireTemplate(room.npcTemplateId());
            if (isTurnExpired(room)) {
                BattleRoom responseRoom = resolveExpiredTurnLocked(room, npcTemplate);
                publish(responseRoom);
                return responseRoom;
            }
            PlayerSkillContext playerSkill = requireOwnedSkill(playerId, request.skillId());
            validatePlayerSkill(room, playerSkill.skill());
            String stance = BattleEngine.normalizeStance(request.stance());
            BattleRoom nextRoom = resolveRound(playerId, room, npcTemplate, playerSkill, stance, false);
            BattleRoom contributionRoom = applyWorldBossRoundDamage(room, nextRoom);
            BattleRoom responseRoom = applyFinishedBattleEffects(playerId, contributionRoom, npcTemplate);
            saveResolvedRoom(room, responseRoom);
            if ("FINISHED".equals(responseRoom.status())) {
                deleteActiveBattleAfterCommit(playerId);
            }
            publish(responseRoom);
            return responseRoom;
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    private BattleRoom resolveExpiredTurn(BattleRoom currentRoom) {
        String lockKey = battleLockKey(currentRoom.roomId());
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(5));
        if (!Boolean.TRUE.equals(locked)) {
            return readRoom(currentRoom.roomId());
        }
        try {
            BattleRoom room = readRoom(currentRoom.roomId());
            if (!"ACTIVE".equals(room.status()) || !isTurnExpired(room)) {
                return room;
            }
            if (Boolean.TRUE.equals(room.pvp())) {
                BattleRoom responseRoom = resolveExpiredPlayerChallenge(room);
                publish(responseRoom);
                return responseRoom;
            }
            NpcTemplate npcTemplate = npcService.requireTemplate(room.npcTemplateId());
            BattleRoom responseRoom = resolveExpiredTurnLocked(room, npcTemplate);
            publish(responseRoom);
            return responseRoom;
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    private BattleRoom resolveExpiredTurnLocked(BattleRoom room, NpcTemplate npcTemplate) {
        BattleRoom nextRoom = resolveRound(room.playerId(), room, npcTemplate, null, "BALANCED", true);
        BattleRoom contributionRoom = applyWorldBossRoundDamage(room, nextRoom);
        BattleRoom responseRoom = applyFinishedBattleEffects(room.playerId(), contributionRoom, npcTemplate);
        saveResolvedRoom(room, responseRoom);
        if ("FINISHED".equals(responseRoom.status())) {
            deleteActiveBattleAfterCommit(room.playerId());
        }
        return responseRoom;
    }

    @Scheduled(fixedDelayString = "${game.battle.timeout-sweep-ms:5000}", initialDelayString = "${game.battle.timeout-sweep-ms:5000}")
    @Transactional
    public void settleExpiredActiveRooms() {
        List<BattleRoomState> states = battleRoomStateMapper.selectExpiredActive(LocalDateTime.now(), 100);
        for (BattleRoomState state : states) {
            try {
                BattleRoom room = readRoom(state.getRoomId());
                if ("ACTIVE".equals(room.status()) && isTurnExpired(room)) {
                    resolveExpiredTurn(room);
                }
            } catch (BusinessException ignored) {
                // Concurrent settlement or corrupt persisted room; player-facing reads still report the concrete error.
            }
        }
    }

    private BattleRoom usePlayerChallengeSkill(Long playerId, BattleRoom room, BattleActionRequest request) {
        if (isTurnExpired(room)) {
            return resolveExpiredPlayerChallenge(room);
        }
        boolean attacker = room.playerId().equals(playerId);
        if (!attacker && !playerId.equals(room.defenderPlayerId())) {
            throw new BusinessException("无权操作该战斗");
        }
        if (Boolean.TRUE.equals(room.defenderAuto()) && !attacker) {
            throw new BusinessException("防守方已由系统自动应战");
        }
        PlayerSkillContext skill = requireOwnedSkill(playerId, request.skillId());
        validateFighterSkill(attacker ? room.player() : room.npc(), attacker ? room.playerCooldowns() : room.npcCooldowns(), skill.skill());
        String stance = BattleEngine.normalizeStance(request.stance());
        BattleRoom pending = BattleRoom.singleUnit(
                room.roomId(),
                roomVersion(room) + 1,
                room.playerId(),
                room.npcTemplateId(),
                room.defenderPlayerId(),
                room.pvp(),
                room.defenderAuto(),
                attacker ? request.skillId() : room.pendingPlayerSkillId(),
                attacker ? stance : room.pendingPlayerStance(),
                attacker ? room.pendingDefenderSkillId() : request.skillId(),
                attacker ? room.pendingDefenderStance() : stance,
                room.sourceType(),
                room.sourceId(),
                room.sourceName(),
                room.status(),
                room.roundNumber(),
                room.turnDeadline(),
                room.player(),
                room.npc(),
                room.supplies(),
                room.playerCooldowns(),
                room.npcCooldowns(),
                room.winnerId(),
                room.stats(),
                room.summary(),
                appendWaitingLog(room, attacker)
        );
        if (Boolean.TRUE.equals(pending.defenderAuto()) || (pending.pendingPlayerSkillId() != null && pending.pendingDefenderSkillId() != null)) {
            return resolvePlayerChallengeRound(room, pending);
        }
        createRoom(pending);
        return pending;
    }

    private List<String> appendWaitingLog(BattleRoom room, boolean attacker) {
        List<String> logs = new ArrayList<>(room.battleLog());
        String marker = "第 " + room.roundNumber() + " 回合：" + (attacker ? room.player().name() : room.npc().name()) + " 已定招，等待对手回应";
        if (!logs.contains(marker)) {
            logs.add(marker);
        }
        return logs;
    }

    private BattleRoom resolveExpiredPlayerChallenge(BattleRoom room) {
        BattleRoom nextRoom = resolvePlayerChallengeRound(room, room);
        return nextRoom;
    }

    private BattleRoom resolvePlayerChallengeRound(BattleRoom previousRoom, BattleRoom room) {
        PlayerSkillContext attackerSkill = room.pendingPlayerSkillId() == null ? null : requireOwnedSkill(room.playerId(), room.pendingPlayerSkillId());
        PlayerSkillContext defenderSkill = room.pendingDefenderSkillId() == null ? autoPlayerSkill(room.defenderPlayerId(), room.npc()) : requireOwnedSkill(room.defenderPlayerId(), room.pendingDefenderSkillId());
        BattleRoom nextRoom = BattleEngine.resolveRound(
                room,
                attackerSkill == null ? null : new BattleEngine.PlayerSkillAction(attackerSkill.skill(), attackerSkill.level(), attackerSkill.effects()),
                defenderSkill == null ? null : defenderSkill.skill(),
                defenderSkill == null ? List.of() : defenderSkill.effects(),
                defenderSkill == null ? 1 : defenderSkill.level(),
                room.pendingPlayerStance() == null || room.pendingPlayerStance().isBlank() ? "BALANCED" : room.pendingPlayerStance(),
                room.pendingDefenderStance() == null || room.pendingDefenderStance().isBlank() ? "BALANCED" : room.pendingDefenderStance(),
                attackerSkill == null,
                roundSeconds,
                levelSuppression(),
                elementDamageModifiers()
        );
        saveResolvedRoom(previousRoom, nextRoom);
        return applyFinishedPlayerBattleEffects(nextRoom);
    }

    private BattleRoom applyFinishedPlayerBattleEffects(BattleRoom room) {
        if (!"FINISHED".equals(room.status())) {
            createRoom(room);
            return room;
        }
        BattleSummary summary = buildPlayerBattleSummary(room);
        BattleRoom enrichedRoom = BattleRoom.singleUnit(
                room.roomId(),
                roomVersion(room),
                room.playerId(),
                room.npcTemplateId(),
                room.defenderPlayerId(),
                room.pvp(),
                room.defenderAuto(),
                null,
                "",
                null,
                "",
                room.sourceType(),
                room.sourceId(),
                room.sourceName(),
                room.status(),
                room.roundNumber(),
                room.turnDeadline(),
                room.player(),
                room.npc(),
                room.supplies(),
                room.playerCooldowns(),
                room.npcCooldowns(),
                room.winnerId(),
                room.stats(),
                summary,
                appendPlayerBattleSummaryLog(room.battleLog(), summary)
        );
        persistRecord(enrichedRoom);
        redisTemplate.delete(activeBattleKey(room.playerId()));
        redisTemplate.delete(activeBattleKey(room.defenderPlayerId()));
        createRoom(enrichedRoom);
        return enrichedRoom;
    }

    private BattleSummary buildPlayerBattleSummary(BattleRoom room) {
        BattleStats stats = BattleStats.from(room.stats());
        String winnerName = room.winnerId() == null ? "无人" : room.winnerId().equals(room.playerId()) ? room.player().name() : room.npc().name();
        List<String> narrative = new ArrayList<>();
        narrative.add(room.player().name() + "与" + room.npc().name() + "切磋 " + room.roundNumber() + " 回合后，" + winnerName + "占得上风");
        narrative.add("累计造成伤害 " + stats.damageDealt() + "，承受伤害 " + stats.damageTaken() + "，恢复 " + stats.healing());
        narrative.add(Boolean.TRUE.equals(room.defenderAuto()) ? "防守方离线，本场由系统按已装配功法自动出招" : "双方在线确认切磋，出招记录已归档");
        List<BattleFollowUpAction> followUps = List.of(
                new BattleFollowUpAction("RECORDS", "查看切磋记录", "复盘双方出招和消耗。", "/records", "PVP"),
                new BattleFollowUpAction("WORLD", "回世界处理敌踪", "回世界地标选择下一处敌踪或核心守关。", "/world?intent=ENCOUNTER", "PVP"),
                new BattleFollowUpAction("CHARACTER", "调整构筑", "根据切磋表现调整功法和装备。", "/character", "PVP")
        );
        return new BattleSummary(stats.damageDealt(), stats.damageTaken(), stats.healing(), stats.mpCost(), stats.keyRound(), narrative, followUps);
    }

    private List<String> appendPlayerBattleSummaryLog(List<String> battleLog, BattleSummary summary) {
        List<String> logs = new ArrayList<>(battleLog);
        logs.add("切磋复盘：" + String.join("；", summary.narrative()));
        return logs;
    }

    private void validateFighterSkill(BattleFighter fighter, Map<String, Integer> cooldowns, Skill skill) {
        if (fighter.mp() < Math.max(0, skill.getMpCost())) {
            throw new BusinessException("灵力不足，无法施展该技能");
        }
        int cooldown = cooldowns == null ? 0 : cooldowns.getOrDefault(String.valueOf(skill.getId()), 0);
        if (cooldown > 0) {
            throw new BusinessException("技能冷却中，剩余 " + cooldown + " 回合");
        }
    }

    private PlayerSkillContext autoPlayerSkill(Long playerId, BattleFighter fighter) {
        Player player = playerId == null ? null : playerMapper.selectById(playerId);
        return playerSkillContexts(playerId).stream()
                .filter(context -> player == null || playerService.canUseSkillInAutoBattle(player, context.skill()))
                .filter(context -> fighter.mp() >= Math.max(0, context.skill().getMpCost()))
                .findFirst()
                .orElse(null);
    }

    private List<PlayerSkillContext> playerSkillContexts(Long playerId) {
        List<PlayerSkill> playerSkills = playerSkillMapper.selectList(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId)
                .eq(PlayerSkill::getEquipped, 1));

        if (playerSkills.isEmpty()) {
            return List.of();
        }

        // 批量加载技能，避免 N+1 查询
        Set<Long> skillIds = playerSkills.stream()
                .map(PlayerSkill::getSkillId)
                .collect(Collectors.toSet());

        Map<Long, Skill> skillMap = skillMapper.selectBatchIds(skillIds).stream()
                .filter(skill -> !"PASSIVE".equals(skill.getType()))
                .collect(Collectors.toMap(Skill::getId, s -> s));

        List<PlayerSkillContext> contexts = new ArrayList<>();
        for (PlayerSkill playerSkill : playerSkills) {
            Skill skill = skillMap.get(playerSkill.getSkillId());
            if (skill != null) {
                contexts.add(new PlayerSkillContext(skill, Math.max(1, playerSkill.getLevel()), skillEffects(skill)));
            }
        }
        return contexts;
    }

    private BattleRoom resolveRound(Long playerId, BattleRoom room, NpcTemplate npcTemplate, PlayerSkillContext playerSkill, String stance, boolean playerTimeout) {
        List<Skill> npcSkillList = npcSkills(npcTemplate);
        Skill npcSkill = chooseAffordableNpcSkill(room, npcSkillList);
        BattleEngine.PlayerSkillAction action = playerSkill == null ? null : new BattleEngine.PlayerSkillAction(playerSkill.skill(), playerSkill.level(), playerSkill.effects());
        return BattleEngine.resolveRound(room, action, npcSkill, skillEffects(npcSkill), 1, stance, "BALANCED", playerTimeout, roundSeconds, levelSuppression(), elementDamageModifiers());
    }

    /** 胜率预估：clamp(base + round((玩家战力-敌战力)*coeff/max(1,敌战力)), min, max)。参数走 game_config。 */
    private int estimateWinRate(int playerPower, int npcPower) {
        int base = gameConfigService.intValue("battle.winrate.base_percent", 50);
        double coeff = gameConfigService.doubleValue("battle.winrate.power_coeff", 45.0);
        int min = gameConfigService.intValue("battle.winrate.min_percent", 5);
        int max = gameConfigService.intValue("battle.winrate.max_percent", 95);
        int raw = base + Math.round((float) ((playerPower - npcPower) * coeff / Math.max(1, npcPower)));
        return Math.max(min, Math.min(max, raw));
    }

    private BattleEngine.LevelSuppression levelSuppression() {
        return new BattleEngine.LevelSuppression(
                gameConfigService.intValue("battle.level_suppression.per_level_percent", 6),
                gameConfigService.intValue("battle.level_suppression.max_percent", 85),
                realmService.axis());
    }

    private List<BattleEngine.ElementDamageModifier> elementDamageModifiers() {
        if (skyPhenomenonService == null) {
            return List.of();
        }
        return skyPhenomenonService.activeEffects("BATTLE_ELEMENT_DAMAGE").stream()
                .filter(effect -> effect.percent() != null)
                .filter(effect -> effect.element() != null && !effect.element().isBlank())
                .map(effect -> new BattleEngine.ElementDamageModifier(effect.element(), effect.percent()))
                .toList();
    }

    private BattleRoom applyFinishedBattleEffects(Long playerId, BattleRoom room, NpcTemplate npcTemplate) {
        if (!"FINISHED".equals(room.status())) {
            return room;
        }
        if ("TOWER".equals(normalizeSourceType(room.sourceType()))) {
            return applyFinishedTowerBattleEffects(playerId, room);
        }
        persistPlayerBattleState(playerId, room.player());
        List<String> logs = new ArrayList<>(room.battleLog());
        int damagedEquipment = playerEquipmentMapper.damageEquippedDurability(playerId, 1);
        if (damagedEquipment > 0) {
            logs.add("装备耐久：已穿戴装备耐久 -1");
            rankingService.evict("power");
        }
        RewardSummary reward = null;
        boolean worldBossBattle = "WORLD_BOSS".equals(normalizeSourceType(room.sourceType()));
        if (room.winnerId() != null && !worldBossBattle) {
            reward = battleRewardResolver.grantWinner(playerId, npcTemplate);
            goalService.recordAction(playerId, "BATTLE", 1, JsonText.of("npc", npcTemplate.getCode()));
            logs.add("战利品：" + String.join("，", reward.messages()));
        } else if (worldBossBattle) {
            goalService.recordAction(playerId, "BATTLE", 1,
                    JsonText.of("npc", npcTemplate.getCode(), "result", room.winnerId() != null ? "VICTORY" : "DEFEAT", "sourceType", room.sourceType()));
        } else {
            goalService.recordAction(playerId, "BATTLE", 1,
                    JsonText.of("npc", npcTemplate.getCode(), "result", "LOSE", "sourceType", room.sourceType()));
        }
        BattleRoom outcomeRoom = consumeRetreatTalismanIfDefeated(room);
        if (outcomeRoom != room && hasConsumedRetreatTalisman(outcomeRoom)) {
            logs.add("补给：遁影符燃尽，护住退路并降低本次撤退损失。");
        }
        BattleSourceOutcome sourceOutcome = handleBattleSourceOutcome(playerId, outcomeRoom, npcTemplate, reward);
        logs.addAll(sourceOutcome.messages());
        BattleSummary summary = buildBattleSummary(outcomeRoom, npcTemplate, reward, sourceOutcome);
        logs.add("战斗复盘：" + String.join("；", summary.narrative()));
        recordBattleChronicle(playerId, outcomeRoom, npcTemplate, summary, reward);
        BattleRoom enrichedRoom = BattleRoom.singleUnit(
                outcomeRoom.roomId(),
                roomVersion(outcomeRoom),
                outcomeRoom.playerId(),
                outcomeRoom.npcTemplateId(),
                outcomeRoom.defenderPlayerId(),
                outcomeRoom.pvp(),
                outcomeRoom.defenderAuto(),
                outcomeRoom.pendingPlayerSkillId(),
                outcomeRoom.pendingPlayerStance(),
                outcomeRoom.pendingDefenderSkillId(),
                outcomeRoom.pendingDefenderStance(),
                outcomeRoom.sourceType(),
                outcomeRoom.sourceId(),
                outcomeRoom.sourceName(),
                outcomeRoom.status(),
                outcomeRoom.roundNumber(),
                outcomeRoom.turnDeadline(),
                outcomeRoom.player(),
                outcomeRoom.npc(),
                outcomeRoom.supplies(),
                outcomeRoom.playerCooldowns(),
                outcomeRoom.npcCooldowns(),
                outcomeRoom.winnerId(),
                outcomeRoom.stats(),
                summary,
                logs
        );
        persistRecord(enrichedRoom);
        realtimeEventService.sendPlayerChanged(playerId, RealtimeEventService.RANKING_UPDATED);
        return enrichedRoom;
    }

    /**
     * 心魔塔结算：满状态推演，不回写真实气血/灵力、不掉装备耐久、不发常规战利品（首通灵石由
     * TowerService 在监听胜利事件时发放）。胜利时发 {@link TowerBattleFinishedEvent} 推进层数。
     */
    private BattleRoom applyFinishedTowerBattleEffects(Long playerId, BattleRoom room) {
        boolean victory = room.winnerId() != null;
        eventPublisher.publishEvent(new TowerBattleFinishedEvent(playerId, room.sourceId(), room.roomId(), victory));
        goalService.recordAction(playerId, "BATTLE", 1,
                JsonText.of("result", victory ? "VICTORY" : "DEFEAT", "sourceType", "TOWER"));
        BattleSummary summary = buildTowerBattleSummary(room);
        List<String> logs = new ArrayList<>(room.battleLog());
        logs.add("心魔塔复盘：" + String.join("；", summary.narrative()));
        BattleRoom enrichedRoom = BattleRoom.singleUnit(
                room.roomId(),
                roomVersion(room),
                room.playerId(),
                room.npcTemplateId(),
                room.defenderPlayerId(),
                room.pvp(),
                room.defenderAuto(),
                null,
                "",
                null,
                "",
                room.sourceType(),
                room.sourceId(),
                room.sourceName(),
                room.status(),
                room.roundNumber(),
                room.turnDeadline(),
                room.player(),
                room.npc(),
                room.supplies(),
                room.playerCooldowns(),
                room.npcCooldowns(),
                room.winnerId(),
                room.stats(),
                summary,
                logs
        );
        persistRecord(enrichedRoom);
        return enrichedRoom;
    }

    private BattleSummary buildTowerBattleSummary(BattleRoom room) {
        BattleStats stats = BattleStats.from(room.stats());
        boolean victory = room.winnerId() != null;
        List<String> narrative = new ArrayList<>();
        if (victory) {
            narrative.add("你在第 " + room.roundNumber() + " 回合击破 " + room.npc().name() + "，心魔塔再进一层");
        } else {
            narrative.add("你在第 " + room.roundNumber() + " 回合不敌 " + room.npc().name() + "，本层未能通过");
        }
        narrative.add("累计造成伤害 " + stats.damageDealt() + "，承受伤害 " + stats.damageTaken() + "，恢复 " + stats.healing());
        narrative.add("心魔塔为满状态推演，不消耗真实气血与灵力，可立即重试");
        List<BattleFollowUpAction> followUps = List.of(
                new BattleFollowUpAction("TOWER", "返回试炼塔", "回到试炼塔继续挑战下一层或查看登塔榜。", "/tower", "TOWER"),
                new BattleFollowUpAction("CHARACTER", "调整构筑", "打不动时回角色页调整功法和装备再来。", "/character", "TOWER")
        );
        return new BattleSummary(stats.damageDealt(), stats.damageTaken(), stats.healing(), stats.mpCost(), stats.keyRound(), narrative, followUps);
    }

    /**
     * 一键速结：用真实战斗引擎自动推演整场心魔塔战斗（玩家由 {@link #autoPlayerSkill} 自动选招），
     * 直接跑到 FINISHED 并返回结算后的房间。满状态快照 + 不消耗资源同交互式路径一致。
     */
    @Transactional
    public BattleRoom autoResolveTowerBattle(Long playerId, NpcTemplate scaledNpc, String sourceId, String sourceName) {
        BattleRoom room = startNpcBattle(playerId, scaledNpc, "TOWER", sourceId, sourceName);
        int guard = 0;
        int maxRounds = gameConfigService.intValue("tower.auto_resolve_max_rounds", 200);
        while ("ACTIVE".equals(room.status()) && guard++ < maxRounds) {
            PlayerSkillContext playerSkill = autoPlayerSkill(playerId, room.player());
            boolean playerTimeout = playerSkill == null;
            room = resolveRound(playerId, room, scaledNpc, playerSkill, "BALANCED", playerTimeout);
        }
        if (!"FINISHED".equals(room.status())) {
            // 平局兜底：达到回合上限仍未分出胜负，按未通过处理（不推进层数），并标记结束。
            room = forceFinishAsDefeat(room);
        }
        BattleRoom responseRoom = applyFinishedTowerBattleEffects(playerId, room);
        // 一键速结全程为单线程同步推演，房间在本方法内独占，无并发写入；
        // 直接覆盖写回（createRoom）即可，不能用带乐观版本校验的 saveResolvedRoom——
        // 中途 resolveRound 仅在内存累加 version 而未回写 Redis，会导致版本校验必然失败。
        createRoom(responseRoom);
        deleteActiveBattleAfterCommit(playerId);
        publish(responseRoom);
        return responseRoom;
    }

    private BattleRoom forceFinishAsDefeat(BattleRoom room) {
        List<String> logs = new ArrayList<>(room.battleLog());
        logs.add("战斗结束：回合数达到上限，判定本层未通过");
        return BattleRoom.singleUnit(
                room.roomId(),
                roomVersion(room) + 1,
                room.playerId(),
                room.npcTemplateId(),
                room.defenderPlayerId(),
                room.pvp(),
                room.defenderAuto(),
                null,
                "",
                null,
                "",
                room.sourceType(),
                room.sourceId(),
                room.sourceName(),
                "FINISHED",
                room.roundNumber(),
                room.turnDeadline(),
                room.player(),
                room.npc(),
                room.supplies(),
                room.playerCooldowns(),
                room.npcCooldowns(),
                null,
                room.stats(),
                null,
                logs
        );
    }

    private BattleSummary buildBattleSummary(BattleRoom room, NpcTemplate npcTemplate, RewardSummary reward, BattleSourceOutcome sourceOutcome) {
        BattleStats stats = BattleStats.from(room.stats());
        int damageDealt = stats.damageDealt();
        int damageTaken = stats.damageTaken();
        int healing = stats.healing();
        int mpCost = stats.mpCost();
        int keyRound = stats.keyRound();

        List<String> narrative = new ArrayList<>();
        if (room.winnerId() != null) {
            narrative.add("你击败了" + npcTemplate.getName() + "，斗法在第 " + room.roundNumber() + " 回合结束");
        } else {
            narrative.add("你败给了" + npcTemplate.getName() + "，第 " + room.roundNumber() + " 回合后被迫退走");
        }
        narrative.add("累计造成伤害 " + damageDealt + "，承受伤害 " + damageTaken + "，恢复 " + healing);
        narrative.add("本战消耗灵力 " + mpCost + "，关键回合为第 " + keyRound + " 回合");
        if (reward != null && !reward.messages().isEmpty()) {
            narrative.add("战利品：" + String.join("，", reward.messages()));
        }
        narrative.addAll(sourceOutcome.messages());
        return new BattleSummary(damageDealt, damageTaken, healing, mpCost, keyRound, narrative, followUpActions(room, npcTemplate, reward, sourceOutcome.actions()));
    }

    private BattleRoom consumeRetreatTalismanIfDefeated(BattleRoom room) {
        if (room.winnerId() != null || room.supplies() == null || room.supplies().isEmpty()) {
            return room;
        }
        List<BattleSupply> nextSupplies = new ArrayList<>();
        boolean consumed = false;
        for (BattleSupply supply : room.supplies()) {
            if (!consumed
                    && Boolean.FALSE.equals(supply.consumed())
                    && retreatTalismanCode().equals(supply.code())) {
                nextSupplies.add(supply.consumedCopy());
                consumed = true;
            } else {
                nextSupplies.add(supply);
            }
        }
        if (!consumed) {
            return room;
        }
        return BattleRoom.singleUnit(
                room.roomId(),
                roomVersion(room),
                room.playerId(),
                room.npcTemplateId(),
                room.defenderPlayerId(),
                room.pvp(),
                room.defenderAuto(),
                room.pendingPlayerSkillId(),
                room.pendingPlayerStance(),
                room.pendingDefenderSkillId(),
                room.pendingDefenderStance(),
                room.sourceType(),
                room.sourceId(),
                room.sourceName(),
                room.status(),
                room.roundNumber(),
                room.turnDeadline(),
                room.player(),
                room.npc(),
                nextSupplies,
                room.playerCooldowns(),
                room.npcCooldowns(),
                room.winnerId(),
                room.stats(),
                room.summary(),
                room.battleLog()
        );
    }

    private boolean hasConsumedRetreatTalisman(BattleRoom room) {
        return room.supplies() != null && room.supplies().stream()
                .anyMatch(supply -> retreatTalismanCode().equals(supply.code()) && Boolean.TRUE.equals(supply.consumed()));
    }

    private List<BattleFollowUpAction> followUpActions(BattleRoom room, NpcTemplate npcTemplate, RewardSummary reward, List<BattleFollowUpAction> sourceActions) {
        List<BattleFollowUpAction> actions = new ArrayList<>();
        if (room.winnerId() != null) {
            actions.add(new BattleFollowUpAction("WORLD", "返回世界地图", "回到当前地块继续行动或整理发现。", "/world", room.sourceType()));
            actions.add(new BattleFollowUpAction("RECORDS", "查看战斗记录", "回到记录页复盘本场斗法。", "/records", room.sourceType()));
            actions.addAll(sourceActions);
            return actions;
        }
        boolean protectedRetreat = hasConsumedRetreatTalisman(room);
        actions.add(new BattleFollowUpAction("HEAL", protectedRetreat ? "符护调息" : "回洞府调息", protectedRetreat ? "遁影符已护住退路，回洞府整理状态即可。" : "先恢复伤势和灵力，再决定下一步。", "/facilities", room.sourceType()));
        actions.add(new BattleFollowUpAction("SECT_HELP", "进入宗门求援", "向宗门成员发送求援信号。", "/sect", room.sourceType()));
        actions.add(new BattleFollowUpAction("PREPARE", "回世界备战", "回到世界地标重新选择敌踪、补给和功法。", "/world?intent=ENCOUNTER", room.sourceType()));
        if (reward != null && !reward.messages().isEmpty()) {
            actions.add(new BattleFollowUpAction("REVIEW", "查看掉落", "复盘本场掉落和材料用途。", "/records", room.sourceType()));
        }
        actions.addAll(sourceActions);
        return actions;
    }

    private BattleSourceOutcome handleBattleSourceOutcome(Long playerId, BattleRoom room, NpcTemplate npcTemplate, RewardSummary reward) {
        boolean victory = room.winnerId() != null;
        String sourceType = normalizeSourceType(room.sourceType());
        String detail = battleOutcomeDetail(room, npcTemplate, victory, reward);
        return switch (sourceType) {
            case "EVENT_CHAIN" -> {
                goalService.recordAction(playerId, "EXPLORE", 1, detail);
                yield new BattleSourceOutcome(
                        List.of(victory ? "事件链：战斗胜利已标记为后续推进条件。" : hasConsumedRetreatTalisman(room) ? "事件链：遁影符护住退路，战败转入保守撤退分支。" : "事件链：战败已转入受伤、撤退或求援分支。"),
                        List.of(new BattleFollowUpAction("EXPLORE", victory ? "继续线索" : "回到线索分支", "回到世界地标处理这条线索的后续选择。", "/world?intent=CLUE", sourceType))
                );
            }
            case "SECRET_REALM" -> {
                goalService.recordAction(playerId, "EXPLORE", 1, detail);
                eventPublisher.publishEvent(new SecretRealmBattleFinishedEvent(playerId, room.sourceId(), room.roomId(), victory));
                yield new BattleSourceOutcome(
                        List.of(victory ? "秘境：守关战胜利已写入本次秘境推进。" : hasConsumedRetreatTalisman(room) ? "秘境：遁影符抵消部分撤退压力，已获普通奖励更稳定。" : "秘境：战败会提高撤退和伤势压力。"),
                        List.of(new BattleFollowUpAction("SECRET_REALM", victory ? "回世界入核心" : "回世界撤退", "回到世界地标决定继续深入核心或整理撤退收益。", "/world?intent=SECRET_REALM", sourceType))
                );
            }
            case "SECT_EVENT", "SECT_GOAL" -> {
                // 注：宗门战斗暂不记录 SECT_CONTRIBUTION action，因为：
                // 1. 当前无基于此的成就/日常目标
                // 2. 战斗传计数(1-2)，但 SECT_CONTRIBUTION 的其他来源（宗门任务）传贡献点数(50-70)，单位不一致
                // 3. 战斗不实际发放贡献资源（不调 addContribution），记录进度会造成成就进度与真实贡献脱节
                // 若未来需要"完成 N 次宗门战斗"目标，应引入单独的 action type（如 SECT_BATTLE_DUTY）
                yield new BattleSourceOutcome(
                        List.of(victory ? "宗门：战果已登记为清剿或护送进度。" : "宗门：失利已登记为求援和敌情强度。"),
                        List.of(new BattleFollowUpAction("SECT", victory ? "回报宗门" : "宗门求援", "回到宗门页查看公共目标、贡献和求援。", "/sect", sourceType))
                );
            }
            case "REALM_TRIAL" -> {
                goalService.recordAction(playerId, "BATTLE", 1, detail);
                yield new BattleSourceOutcome(
                        List.of(victory ? "境界试炼：战斗条件已达成，等待试炼系统消费。" : "境界试炼：失败已记录，可调整功法和补给后重试。"),
                        List.of(new BattleFollowUpAction("CHARACTER", "查看角色", "回到角色页查看境界和试炼准备。", "/character", sourceType))
                );
            }
            case "WORLD_TILE", "WORLD_NODE", "WORLD_NODE_CORE" -> {
                Long nodeId = parseNodeId(room.sourceId());
                boolean coreBattle = "WORLD_NODE_CORE".equals(sourceType);
                List<String> messages = new ArrayList<>(worldMapService.applyNodeBattleOutcome(playerId, nodeId, victory, coreBattle));
                if (messages.isEmpty()) {
                    messages.add(victory ? "世界：当前地块敌踪已清理，可继续探索或登记结果。" : "世界：敌踪仍会保留，建议先调息或请求援助。");
                }
                yield new BattleSourceOutcome(
                        messages,
                        List.of(new BattleFollowUpAction("WORLD", "返回地块", "回到世界地图处理敌踪、资源点或后续登记。", "/world", sourceType))
                );
            }
            case "WORLD_BOSS" -> {
                Long spawnId = parseLong(room.sourceId());
                BattleStats stats = BattleStats.from(room.stats());
                WorldBossService.BattleContributionResult result = worldBossService.settleBattleOutcome(playerId, spawnId, room.roomId(), stats.damageDealt());
                yield new BattleSourceOutcome(
                        List.of(result.message()),
                        List.of(new BattleFollowUpAction("WORLD_BOSS", "查看贡献", "回到世界 Boss 查看累计伤害、贡献档和奖励领取。", "/world-boss", sourceType))
                );
            }
            default -> BattleSourceOutcome.empty();
        };
    }

    private String battleOutcomeDetail(BattleRoom room, NpcTemplate npcTemplate, boolean victory, RewardSummary reward) {
        try {
            Map<String, Object> detail = new HashMap<>();
            detail.put("sourceType", room.sourceType());
            detail.put("sourceId", room.sourceId());
            detail.put("sourceName", room.sourceName());
            detail.put("npcCode", npcTemplate.getCode());
            detail.put("npcName", npcTemplate.getName());
            detail.put("battleRoomId", room.roomId());
            detail.put("outcome", victory ? "VICTORY" : "DEFEAT");
            detail.put("rounds", room.roundNumber());
            detail.put("rewardMessages", reward == null ? List.of() : reward.messages());
            return objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战斗后果记录生成失败");
        }
    }

    private void recordBattleChronicle(Long playerId, BattleRoom room, NpcTemplate npcTemplate, BattleSummary summary, RewardSummary reward) {
        Player player = playerService.requirePlayer(playerId);
        String eventType = room.winnerId() != null ? "BATTLE_WIN" : "BATTLE_LOSE";
        String title = room.winnerId() != null
                ? player.getNickname() + "击败" + npcTemplate.getName()
                : player.getNickname() + "败退于" + npcTemplate.getName();
        String content = room.winnerId() != null
                ? player.getNickname() + "与" + npcTemplate.getName() + "斗法 " + room.roundNumber() + " 回合后取胜，关键回合为第 " + summary.keyRound() + " 回合。"
                : player.getNickname() + "挑战" + npcTemplate.getName() + "失利，承受伤害 " + summary.totalDamageTaken() + " 后退回洞府调息。";
        try {
            Map<String, Object> detail = new HashMap<>();
            detail.put("npcCode", npcTemplate.getCode());
            detail.put("npcName", npcTemplate.getName());
            detail.put("sourceType", room.sourceType());
            detail.put("sourceId", room.sourceId());
            detail.put("sourceName", room.sourceName());
            detail.put("rounds", room.roundNumber());
            detail.put("winner", room.winnerId() != null);
            detail.put("damageDealt", summary.totalDamageDealt());
            detail.put("damageTaken", summary.totalDamageTaken());
            detail.put("rewardMessages", reward == null ? List.of() : reward.messages());
            worldService.recordChronicle(
                    playerId,
                    eventType,
                    title,
                    content,
                    objectMapper.writeValueAsString(detail)
            );
        } catch (JsonProcessingException exception) {
            throw new BusinessException("世界纪事保存失败");
        }
    }

    private String normalizeSourceType(String sourceType) {
        return sourceType == null || sourceType.isBlank() ? "DIRECT" : sourceType;
    }

    private Long requireNpcTemplateId(Long npcTemplateId) {
        if (npcTemplateId == null || npcTemplateId <= 0) {
            throw new BusinessException("斗法目标缺失，请从世界地图选择敌踪或核心守关", "BATTLE_TARGET_REQUIRED");
        }
        return npcTemplateId;
    }

    private NpcTemplate resolveSourceNpcTemplate(Long playerId, String sourceType, String sourceId) {
        if ("WORLD_NODE".equals(sourceType) || "WORLD_NODE_CORE".equals(sourceType)) {
            return worldMapService.battleNpcTemplateForSource(playerId, sourceType, sourceId);
        }
        if ("TOWER".equals(sourceType)) {
            return towerEncounterService.encounterFor(parseTowerFloor(sourceId));
        }
        throw new BusinessException("斗法目标缺失，请从世界地图选择敌踪或核心守关", "BATTLE_SOURCE_REQUIRED");
    }

    private String resolveSourceName(String sourceType, String sourceId, String sourceName) {
        if (sourceName != null && !sourceName.isBlank()) {
            return sourceName;
        }
        if ("WORLD_NODE".equals(sourceType) || "WORLD_NODE_CORE".equals(sourceType)) {
            return worldMapService.battleSourceName(sourceType, sourceId);
        }
        if ("TOWER".equals(sourceType)) {
            return towerEncounterService.encounterName(parseTowerFloor(sourceId));
        }
        return sourceName;
    }

    /** 心魔塔 sourceId 形如 "2026-W24:3"，层数取最后一段；解析失败按第 1 层。 */
    private int parseTowerFloor(String sourceId) {
        if (sourceId == null || sourceId.isBlank()) {
            return 1;
        }
        String tail = sourceId.contains(":") ? sourceId.substring(sourceId.lastIndexOf(':') + 1) : sourceId;
        try {
            return Math.max(1, Integer.parseInt(tail.trim()));
        } catch (NumberFormatException exception) {
            return 1;
        }
    }

    private Long parseNodeId(String sourceId) {
        return parseLong(sourceId);
    }

    private Long parseLong(String sourceId) {
        if (sourceId == null || sourceId.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(sourceId.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private String normalizeSourceName(String sourceName, NpcTemplate npc) {
        return sourceName == null || sourceName.isBlank() ? "主动挑战" : sourceName;
    }

    private List<BattleSupply> reserveBattleSupplies(Long playerId, List<String> supplyCodes) {
        if (supplyCodes == null || supplyCodes.isEmpty()) {
            return List.of();
        }
        List<String> normalizedCodes = supplyCodes.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.trim().toUpperCase())
                .distinct()
                .limit(maxBattleSupplies())
                .toList();
        List<BattleSupply> supplies = new ArrayList<>();
        for (String code : normalizedCodes) {
            if (!retreatTalismanCode().equals(code)) {
                throw new BusinessException("当前补给暂不支持携带：" + code);
            }
            ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                    .eq(ItemTemplate::getCode, code)
                    .eq(ItemTemplate::getEnabled, 1)
                    .last("LIMIT 1"));
            if (template == null || !"TALISMAN".equals(template.getItemType())) {
                throw new BusinessException("战斗补给不存在或不可携带");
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
            supplies.add(new BattleSupply(template.getId(), template.getCode(), template.getName(), "RETREAT_GUARD", 1, false));
        }
        return supplies;
    }

    private String realmText(String realm, Integer realmLevel) {
        String name = realmService.getRealmName(realm);
        if (name == null || name.isBlank() || name.equals(realm)) {
            name = "未知境界";
        }
        return name + " " + Math.max(1, realmLevel == null ? 1 : realmLevel) + " 层";
    }

    private List<String> failureBranches(String sourceType) {
        return switch (sourceType) {
            case "EVENT_CHAIN" -> List.of("事件链进入受伤或撤退分支", "可能丢失部分已收集线索");
            case "SECRET_REALM" -> List.of("秘境 run 增加伤势", "可撤退保留部分奖励");
            case "SECT_EVENT" -> List.of("宗门目标进度不增加", "可向宗门成员求援");
            case "WORLD_TILE", "WORLD_NODE" -> List.of("返回当前地块调息", "敌踪仍会保留一段时间");
            case "WORLD_NODE_CORE" -> List.of("核心守关未破，地标暂不能征服", "可调息后再次挑战核心");
            case "TOWER" -> List.of("本层未通过，不推进层数", "满状态推演，不消耗真实气血与灵力，可立即重试");
            default -> List.of("战斗失败会保留战报", "气血最低保留 1 点并退回调息");
        };
    }

    private List<String> retreatCosts(String sourceType) {
        return switch (sourceType) {
            case "SECRET_REALM" -> List.of("撤退会结束当前秘境层推进", "已获普通奖励保留");
            case "SECT_EVENT" -> List.of("撤退不推进宗门贡献", "护送类任务可能损失物资");
            case "EVENT_CHAIN" -> List.of("撤退会进入事件链保守分支");
            case "TOWER" -> List.of("本战不发放战利品（首通灵石按胜利结算）", "不消耗真实气血、灵力，也不损耗装备耐久");
            default -> List.of("本战不发放战利品", "装备耐久仍可能损耗");
        };
    }

    private List<String> linkedSystems(String sourceType) {
        return switch (sourceType) {
            case "EVENT_CHAIN" -> List.of("事件链", "记录", "纪事");
            case "SECRET_REALM" -> List.of("秘境", "记录", "纪事");
            case "SECT_EVENT" -> List.of("宗门", "通知", "纪事");
            case "WORLD_TILE", "WORLD_NODE", "WORLD_NODE_CORE" -> List.of("世界地图", "记录", "纪事");
            case "TOWER" -> List.of("试炼塔", "登塔榜", "纪事");
            default -> List.of("战斗记录", "纪事");
        };
    }

    private int roomVersion(BattleRoom room) {
        return room.version() == null ? 0 : room.version();
    }

    private boolean isTurnExpired(BattleRoom room) {
        return room.turnDeadline() != null && Instant.now().isAfter(room.turnDeadline());
    }

    private void validatePlayerSkill(BattleRoom room, Skill playerSkill) {
        if (room.player().mp() < Math.max(0, playerSkill.getMpCost())) {
            throw new BusinessException("灵力不足，无法施展该技能");
        }
        int cooldown = room.playerCooldowns() == null ? 0 : room.playerCooldowns().getOrDefault(String.valueOf(playerSkill.getId()), 0);
        if (cooldown > 0) {
            throw new BusinessException("技能冷却中，剩余 " + cooldown + " 回合");
        }
    }

    private boolean canAccessRoom(Long playerId, BattleRoom room) {
        return room.playerId().equals(playerId) || (Boolean.TRUE.equals(room.pvp()) && playerId.equals(room.defenderPlayerId()));
    }

    private Player requireBattlePlayer(Long playerId, String message) {
        if (playerId == null) {
            throw new BusinessException(message);
        }
        Player player = playerMapper.selectById(playerId);
        if (player == null || (player.getDeleted() != null && player.getDeleted() != 0)) {
            throw new BusinessException(message);
        }
        return player;
    }

    private PlayerChallengeInvite readInvite(String challengeId) {
        if (challengeId == null || challengeId.isBlank()) {
            throw new BusinessException("挑战邀请不存在或已过期");
        }
        Object raw = redisTemplate.opsForValue().get(challengeKey(challengeId));
        if (raw == null) {
            throw new BusinessException("挑战邀请不存在或已过期");
        }
        try {
            return objectMapper.readValue(String.valueOf(raw), PlayerChallengeInvite.class);
        } catch (JsonProcessingException exception) {
            throw new BusinessException("挑战邀请状态损坏");
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BusinessException("消息序列化失败");
        }
    }

    private Skill chooseAffordableNpcSkill(BattleRoom room, List<Skill> skills) {
        Skill chosen = npcDecisionService.chooseSkill(room.npc(), room.player(), skills);
        if (chosen != null && room.npc().mp() >= Math.max(0, chosen.getMpCost())) {
            return chosen;
        }
        return skills.stream()
                .filter(skill -> room.npc().mp() >= Math.max(0, skill.getMpCost()))
                .findFirst()
                .orElse(null);
    }

    private void persistPlayerBattleState(Long playerId, BattleFighter fighter) {
        int updated = playerMapper.updateBattleVitals(playerId, Math.max(1, fighter.hp()), Math.max(0, fighter.mp()));
        if (updated != 1) {
            throw new BusinessException("战斗状态保存失败");
        }
    }

    private PlayerSkillContext requireOwnedSkill(Long playerId, Long skillId) {
        PlayerSkill playerSkill = playerSkillMapper.selectOne(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId)
                .eq(PlayerSkill::getSkillId, skillId)
                .last("LIMIT 1"));
        if (playerSkill == null) {
            throw new BusinessException("未掌握该技能");
        }
        if (!Integer.valueOf(1).equals(playerSkill.getEquipped())) {
            throw new BusinessException("该功法未装配");
        }
        Skill skill = skillMapper.selectById(skillId);
        if (skill == null) {
            throw new BusinessException("技能不存在");
        }
        if ("PASSIVE".equals(skill.getType())) {
            throw new BusinessException("被动功法不能主动施展");
        }
        playerService.validatePlayerCanUseBattleSkill(requireBattlePlayer(playerId, "角色不存在"), skill);
        return new PlayerSkillContext(skill, Math.max(1, playerSkill.getLevel()), skillEffects(skill));
    }

    private List<SkillEffect> skillEffects(Skill skill) {
        if (skill == null || skill.getId() == null) {
            return List.of();
        }
        return skillEffectMapper.selectList(new LambdaQueryWrapper<SkillEffect>()
                .eq(SkillEffect::getSkillId, skill.getId())
                .eq(SkillEffect::getEnabled, 1)
                .orderByAsc(SkillEffect::getPriority)
                .orderByAsc(SkillEffect::getId));
    }

    private List<Skill> npcSkills(NpcTemplate npcTemplate) {
        List<Skill> skills = npcSkillMapper.selectSkillsByNpc(npcTemplate.getId());
        if (skills.isEmpty()) {
            Skill fallback = skillMapper.selectOne(new LambdaQueryWrapper<Skill>()
                    .eq(Skill::getCode, "BASIC_STRIKE")
                    .eq(Skill::getEnabled, 1)
                    .last("LIMIT 1"));
            if (fallback == null) {
                fallback = skillMapper.selectById(1007L);
            }
            if (fallback == null) {
                fallback = skillMapper.selectById(1001L);
            }
            if (fallback != null) {
                skills.add(fallback);
            }
        }
        return skills;
    }

    private void createRoom(BattleRoom room) {
        try {
            String raw = objectMapper.writeValueAsString(room);
            redisTemplate.opsForValue().set(roomKey(room.roomId()), raw, Duration.ofMinutes(roomTtlMinutes));
            persistRoomState(room, raw);
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战斗状态保存失败");
        }
    }

    private BattleRoom applyWorldBossRoundDamage(BattleRoom previousRoom, BattleRoom nextRoom) {
        if (!"WORLD_BOSS".equals(normalizeSourceType(nextRoom.sourceType()))) {
            return nextRoom;
        }
        int previousDamage = BattleStats.from(previousRoom.stats()).damageDealt();
        int nextDamage = BattleStats.from(nextRoom.stats()).damageDealt();
        int damageDelta = Math.max(0, nextDamage - previousDamage);
        WorldBossService.BattleContributionResult result = worldBossService.recordBattleDamage(
                nextRoom.playerId(),
                parseLong(nextRoom.sourceId()),
                nextRoom.roomId(),
                damageDelta
        );
        if (result.message() == null || result.message().isBlank()) {
            return nextRoom;
        }
        return appendBattleLog(nextRoom, result.message());
    }

    private BattleRoom appendBattleLog(BattleRoom room, String message) {
        List<String> logs = new ArrayList<>(room.battleLog());
        logs.add(message);
        return BattleRoom.singleUnit(
                room.roomId(),
                roomVersion(room),
                room.playerId(),
                room.npcTemplateId(),
                room.defenderPlayerId(),
                room.pvp(),
                room.defenderAuto(),
                room.pendingPlayerSkillId(),
                room.pendingPlayerStance(),
                room.pendingDefenderSkillId(),
                room.pendingDefenderStance(),
                room.sourceType(),
                room.sourceId(),
                room.sourceName(),
                room.status(),
                room.roundNumber(),
                room.turnDeadline(),
                room.player(),
                room.npc(),
                room.supplies(),
                room.playerCooldowns(),
                room.npcCooldowns(),
                room.winnerId(),
                room.stats(),
                room.summary(),
                logs
        );
    }

    private void saveResolvedRoom(BattleRoom previousRoom, BattleRoom nextRoom) {
        String previousRaw;
        boolean savedRedis = false;
        try {
            previousRaw = objectMapper.writeValueAsString(previousRoom);
            String nextRaw = objectMapper.writeValueAsString(nextRoom);
            Long saved = saveRoomIfVersion(previousRoom, nextRaw);
            if (!Long.valueOf(1L).equals(saved) && redisTemplate.opsForValue().get(roomKey(previousRoom.roomId())) == null) {
                redisTemplate.opsForValue().set(roomKey(previousRoom.roomId()), previousRaw, Duration.ofMinutes(roomTtlMinutes));
                saved = saveRoomIfVersion(previousRoom, nextRaw);
            }
            if (!Long.valueOf(1L).equals(saved)) {
                throw new BusinessException("战斗状态已变化，请刷新");
            }
            savedRedis = true;
            persistRoomState(nextRoom, nextRaw);
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战斗状态保存失败");
        } catch (RuntimeException exception) {
            if (savedRedis) {
                restoreRoomCache(previousRoom);
            }
            throw exception;
        }
    }

    private void restoreRoomCache(BattleRoom room) {
        try {
            redisTemplate.opsForValue().set(roomKey(room.roomId()), objectMapper.writeValueAsString(room), Duration.ofMinutes(roomTtlMinutes));
        } catch (JsonProcessingException ignored) {
            redisTemplate.delete(roomKey(room.roomId()));
        }
    }

    private Long saveRoomIfVersion(BattleRoom previousRoom, String nextRoomJson) {
        return redisTemplate.execute(
                saveRoomIfVersionScript,
                List.of(roomKey(previousRoom.roomId())),
                String.valueOf(roomVersion(previousRoom)),
                nextRoomJson,
                String.valueOf(Duration.ofMinutes(roomTtlMinutes).getSeconds())
        );
    }

    private void reserveActiveBattleSlot(Long playerId, String roomId) {
        clearInactiveActiveBattle(playerId);
        Boolean claimed = redisTemplate.opsForValue().setIfAbsent(activeBattleKey(playerId), roomId, Duration.ofMinutes(roomTtlMinutes));
        if (!Boolean.TRUE.equals(claimed)) {
            throw new BusinessException("已有进行中的战斗");
        }
    }

    private void clearInactiveActiveBattle(Long playerId) {
        Object activeRoomId = redisTemplate.opsForValue().get(activeBattleKey(playerId));
        if (activeRoomId == null) {
            BattleRoomState activeState = battleRoomStateMapper.selectActiveByPlayer(playerId);
            if (activeState == null) {
                return;
            }
            activeRoomId = activeState.getRoomId();
        }
        BattleRoom room;
        try {
            room = readRoom(String.valueOf(activeRoomId));
        } catch (BusinessException exception) {
            BattleRoomState state = battleRoomStateMapper.selectById(String.valueOf(activeRoomId));
            if (state == null || !"ACTIVE".equals(state.getStatus())) {
                redisTemplate.delete(activeBattleKey(playerId));
                return;
            }
            throw new BusinessException("已有进行中的战斗");
        }
        if ("ACTIVE".equals(room.status()) && isTurnExpired(room)) {
            room = resolveExpiredTurn(room);
        }
        if ("ACTIVE".equals(room.status())) {
            redisTemplate.opsForValue().set(activeBattleKey(playerId), room.roomId(), Duration.ofMinutes(roomTtlMinutes));
            return;
        }
        redisTemplate.delete(activeBattleKey(playerId));
    }

    private void persistRoomState(BattleRoom room, String roomJson) {
        battleRoomStateMapper.upsert(
                room.roomId(),
                room.playerId(),
                room.defenderPlayerId(),
                normalizeSourceType(room.sourceType()),
                room.sourceId(),
                room.status(),
                room.turnDeadline() == null ? null : LocalDateTime.ofInstant(room.turnDeadline(), ZoneId.systemDefault()),
                roomJson
        );
    }

    private void publish(BattleRoom room) {
        runAfterCommitOrNow(() -> {
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(room.playerId()),
                    "/queue/battle/" + room.roomId(),
                    room
            );
            if (Boolean.TRUE.equals(room.pvp()) && room.defenderPlayerId() != null) {
                messagingTemplate.convertAndSendToUser(
                        String.valueOf(room.defenderPlayerId()),
                        "/queue/battle/" + room.roomId(),
                        room
                );
            }
        });
    }

    public void discardStartedBattle(Long playerId, String roomId) {
        if (playerId == null || roomId == null || roomId.isBlank()) {
            return;
        }
        redisTemplate.delete(roomKey(roomId));
        Object activeRoomId = redisTemplate.opsForValue().get(activeBattleKey(playerId));
        if (roomId.equals(activeRoomId)) {
            redisTemplate.delete(activeBattleKey(playerId));
        }
    }

    private void deleteActiveBattleAfterCommit(Long playerId) {
        runAfterCommitOrNow(() -> redisTemplate.delete(activeBattleKey(playerId)));
    }

    private void runAfterCommitOrNow(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
            return;
        }
        action.run();
    }

    private void persistRecord(BattleRoom room) {
        try {
            BattleRecord record = new BattleRecord();
            record.setId(IdWorker.getId());
            record.setAttackerId(room.playerId());
            if (Boolean.TRUE.equals(room.pvp())) {
                record.setDefenderId(room.defenderPlayerId());
                record.setBattleType("PVP");
            } else {
                record.setDefenderNpcTemplateId(room.npcTemplateId());
                record.setBattleType("NPC");
            }
            record.setWinnerId(room.winnerId());
            record.setBattleLogJson(objectMapper.writeValueAsString(room.battleLog()));
            record.setCreatedAt(LocalDateTime.now());
            battleRecordMapper.insert(record);
            rankingService.evict("battle");
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战报保存失败");
        }
    }

    private String roomKey(String roomId) {
        return "battle:" + roomId;
    }

    private String activeBattleKey(Long playerId) {
        return "battle:active:" + playerId;
    }

    private String challengeKey(String challengeId) {
        return "battle:challenge:" + challengeId;
    }

    private String battleLockKey(String roomId) {
        return "battle:lock:" + roomId;
    }

    private record PlayerChallengeInvite(
            String challengeId,
            Long challengerId,
            String challengerName,
            Long defenderId,
            String defenderName,
            LocalDateTime expiresAt
    ) {
    }

    private record PlayerSkillContext(Skill skill, int level, List<SkillEffect> effects) {
    }

    private record BattleSourceOutcome(List<String> messages, List<BattleFollowUpAction> actions) {
        private static BattleSourceOutcome empty() {
            return new BattleSourceOutcome(List.of(), List.of());
        }
    }
}
