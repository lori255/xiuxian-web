package com.xiuxian.game.battle.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.dto.BattleActionRequest;
import com.xiuxian.game.battle.dto.BattleHistoryResponse;
import com.xiuxian.game.battle.dto.BattlePrepareResponse;
import com.xiuxian.game.battle.dto.StartNpcBattleRequest;
import com.xiuxian.game.battle.dto.TrainingSimulationResponse;
import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleFollowUpAction;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleSummary;
import com.xiuxian.game.battle.model.BattleSupply;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.service.NpcDecisionService;
import com.xiuxian.game.npc.service.NpcService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerSkill;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.CultivationPathService;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.world.service.WorldService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BattleService {

    private static final int MAX_BATTLE_SUPPLIES = 3;
    private static final String RETREAT_TALISMAN_CODE = "SHADOW_RETREAT_TALISMAN";

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerEquipmentMapper playerEquipmentMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerSkillMapper playerSkillMapper;
    private final SkillMapper skillMapper;
    private final NpcService npcService;
    private final NpcDecisionService npcDecisionService;
    private final BattleRecordMapper battleRecordMapper;
    private final BattleRewardResolver battleRewardResolver;
    private final GoalService goalService;
    private final RankingService rankingService;
    private final WorldService worldService;
    private final CultivationPathService cultivationPathService;
    private final StringRedisTemplate redisTemplate;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;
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
            NpcService npcService,
            NpcDecisionService npcDecisionService,
            BattleRecordMapper battleRecordMapper,
            BattleRewardResolver battleRewardResolver,
            GoalService goalService,
            RankingService rankingService,
            WorldService worldService,
            CultivationPathService cultivationPathService,
            StringRedisTemplate redisTemplate,
            SimpMessagingTemplate messagingTemplate,
            ObjectMapper objectMapper,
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
        this.npcService = npcService;
        this.npcDecisionService = npcDecisionService;
        this.battleRecordMapper = battleRecordMapper;
        this.battleRewardResolver = battleRewardResolver;
        this.goalService = goalService;
        this.rankingService = rankingService;
        this.worldService = worldService;
        this.cultivationPathService = cultivationPathService;
        this.redisTemplate = redisTemplate;
        this.messagingTemplate = messagingTemplate;
        this.objectMapper = objectMapper;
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

    public BattleRoom startNpcBattle(Long playerId, StartNpcBattleRequest request) {
        Player player = playerService.requirePlayer(playerId);
        playerService.requireNotInCultivation(playerId);
        NpcTemplate npc = npcService.requireTemplate(request.npcTemplateId());
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        String sourceType = normalizeSourceType(request.sourceType());
        String sourceName = normalizeSourceName(request.sourceName(), npc);
        List<BattleSupply> supplies = reserveBattleSupplies(playerId, request.supplyCodes());
        String roomId = UUID.randomUUID().toString();
        BattleRoom room = new BattleRoom(
                roomId,
                0,
                playerId,
                npc.getId(),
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
                        player.getRealm(),
                        player.getRealmLevel(),
                        stats.hp(),
                        stats.maxHp(),
                        stats.mp(),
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
                List.of("战斗开始：" + sourceName + "：" + player.getNickname() + " 遭遇 " + npc.getName())
        );
        createRoom(room);
        try {
            reserveActiveBattleSlot(playerId, roomId);
        } catch (RuntimeException exception) {
            redisTemplate.delete(roomKey(roomId));
            throw exception;
        }
        publish(room);
        return room;
    }

    public BattlePrepareResponse prepareNpcBattle(Long playerId, Long npcTemplateId, String sourceType, String sourceName) {
        Player player = playerService.requirePlayer(playerId);
        NpcTemplate npc = npcService.requireTemplate(npcTemplateId);
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        int playerPower = stats.powerScore();
        int npcPower = playerService.combatPower(npc.getMaxHp(), npc.getMaxMp(), npc.getAttack(), npc.getDefense(), npc.getRealm(), npc.getRealmLevel());
        int winRate = Math.max(5, Math.min(95, 50 + Math.round((playerPower - npcPower) * 45.0f / Math.max(1, npcPower))));
        String level;
        String recommendation;
        if (winRate >= 75) {
            level = "SAFE";
            recommendation = "适合直接挑战";
        } else if (winRate >= 50) {
            level = "EVEN";
            recommendation = "可以一战，建议保留灵力";
        } else if (winRate >= 30) {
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
        hints.addAll(cultivationPathService.battlePreparationHints(playerId));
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

    public BattleRoom getRoom(String roomId) {
        return readRoom(roomId);
    }

    public List<BattleHistoryResponse> history(Long playerId) {
        playerService.requirePlayer(playerId);
        return battleRecordMapper.selectPage(Page.of(1, 50), new LambdaQueryWrapper<BattleRecord>()
                        .eq(BattleRecord::getAttackerId, playerId)
                        .orderByDesc(BattleRecord::getCreatedAt))
                .getRecords()
                .stream()
                .map(record -> new BattleHistoryResponse(
                        record.getId(),
                        record.getBattleType(),
                        record.getDefenderNpcTemplateId(),
                        record.getWinnerId(),
                        record.getWinnerId() == null ? "LOSE" : "WIN",
                        record.getBattleLogJson(),
                        record.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public BattleRoom getRoom(Long playerId, String roomId) {
        BattleRoom room = readRoom(roomId);
        if (!room.playerId().equals(playerId)) {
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
            throw new BusinessException("战斗房间不存在或已过期");
        }
        try {
            return objectMapper.readValue(String.valueOf(raw), BattleRoom.class);
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战斗状态损坏");
        }
    }

    public TrainingSimulationResponse simulateTraining(Long playerId, StartNpcBattleRequest request) {
        Player player = playerService.requirePlayer(playerId);
        playerService.requireNotInCultivation(playerId);
        NpcTemplate npc = npcService.requireTemplate(request.npcTemplateId());
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        int playerPower = stats.powerScore();
        int npcPower = playerService.combatPower(npc.getMaxHp(), npc.getMaxMp(), npc.getAttack(), npc.getDefense(), npc.getRealm(), npc.getRealmLevel());
        int winRate = Math.max(5, Math.min(95, 50 + Math.round((playerPower - npcPower) * 45.0f / Math.max(1, npcPower))));
        int playerDamage = Math.max(1, stats.attack() + 32 - npc.getDefense());
        int npcDamage = Math.max(1, npc.getAttack() + 24 - stats.defense());
        int playerRoundsToWin = (int) Math.ceil(npc.getMaxHp() / (double) playerDamage);
        int npcRoundsToWin = (int) Math.ceil(stats.maxHp() / (double) npcDamage);
        int estimatedRounds = Math.max(1, Math.min(playerRoundsToWin, npcRoundsToWin));
        String level;
        String recommendation;
        if (winRate >= 75) {
            level = "SAFE";
            recommendation = "适合练手";
        } else if (winRate >= 50) {
            level = "EVEN";
            recommendation = "可以一战";
        } else if (winRate >= 30) {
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
        playerService.requireNotInCultivation(playerId);
        String lockKey = battleLockKey(roomId);
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(5));
        if (!Boolean.TRUE.equals(locked)) {
            throw new BusinessException("战斗处理中，请稍后");
        }
        try {
            BattleRoom room = readRoom(roomId);
            if (!room.playerId().equals(playerId)) {
                throw new BusinessException("无权操作该战斗");
            }
            if (!"ACTIVE".equals(room.status())) {
                return room;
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
            saveResolvedRoom(room, nextRoom);
            BattleRoom responseRoom = applyFinishedBattleEffects(playerId, nextRoom, npcTemplate);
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
        saveResolvedRoom(room, nextRoom);
        return applyFinishedBattleEffects(room.playerId(), nextRoom, npcTemplate);
    }

    private BattleRoom resolveRound(Long playerId, BattleRoom room, NpcTemplate npcTemplate, PlayerSkillContext playerSkill, String stance, boolean playerTimeout) {
        List<Skill> npcSkillList = npcSkills(npcTemplate);
        Skill npcSkill = chooseAffordableNpcSkill(room, npcSkillList);
        BattleEngine.PlayerSkillAction action = playerSkill == null ? null : new BattleEngine.PlayerSkillAction(playerSkill.skill(), playerSkill.level());
        return BattleEngine.resolveRound(room, action, npcSkill, stance, playerTimeout, roundSeconds);
    }

    private BattleRoom applyFinishedBattleEffects(Long playerId, BattleRoom room, NpcTemplate npcTemplate) {
        if (!"FINISHED".equals(room.status())) {
            return room;
        }
        persistPlayerBattleState(playerId, room.player());
        List<String> logs = new ArrayList<>(room.battleLog());
        int damagedEquipment = playerEquipmentMapper.damageEquippedDurability(playerId, 1);
        if (damagedEquipment > 0) {
            logs.add("装备耐久：已穿戴装备耐久 -1");
            rankingService.evict("power");
        }
        RewardSummary reward = null;
        if (room.winnerId() != null) {
            reward = battleRewardResolver.grantWinner(playerId, npcTemplate);
            goalService.recordAction(playerId, "BATTLE", 1, "{\"npc\":\"" + npcTemplate.getCode() + "\"}");
            logs.add("战利品：" + String.join("，", reward.messages()));
        } else {
            goalService.recordAction(playerId, "BATTLE", 1, "{\"npc\":\"" + npcTemplate.getCode() + "\",\"result\":\"LOSE\",\"sourceType\":\"" + escapeJson(room.sourceType()) + "\"}");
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
        BattleRoom enrichedRoom = new BattleRoom(
                outcomeRoom.roomId(),
                roomVersion(outcomeRoom),
                outcomeRoom.playerId(),
                outcomeRoom.npcTemplateId(),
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
                summary,
                logs
        );
        persistRecord(enrichedRoom);
        redisTemplate.delete(activeBattleKey(playerId));
        createRoom(enrichedRoom);
        return enrichedRoom;
    }

    private BattleSummary buildBattleSummary(BattleRoom room, NpcTemplate npcTemplate, RewardSummary reward, BattleSourceOutcome sourceOutcome) {
        int damageDealt = 0;
        int damageTaken = 0;
        int healing = 0;
        int mpCost = 0;
        int keyRound = room.roundNumber();
        int maxRoundDamage = 0;
        Map<String, Integer> playerSkillCosts = playerSkillCostByName(room.playerId());

        Pattern roundPattern = Pattern.compile("第 (\\d+) 回合：");
        Pattern damagePattern = Pattern.compile("造成 (\\d+) 点影响");
        Pattern healPattern = Pattern.compile("恢复 (\\d+) 点体力");

        for (String log : room.battleLog()) {
            boolean playerLine = log.contains("：" + room.player().name() + " 使用 ");
            boolean npcLine = log.contains("：" + room.npc().name() + " 使用 ");
            int round = extractNumber(roundPattern, log, room.roundNumber());
            int damage = extractNumber(damagePattern, log, 0);
            int heal = extractNumber(healPattern, log, 0);
            if (playerLine) {
                damageDealt += damage;
                healing += heal;
                mpCost += playerSkillCosts.getOrDefault(extractSkillName(log), 0);
                if (damage > maxRoundDamage) {
                    maxRoundDamage = damage;
                    keyRound = round;
                }
            } else if (npcLine) {
                damageTaken += damage;
            }
        }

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
                    && RETREAT_TALISMAN_CODE.equals(supply.code())) {
                nextSupplies.add(supply.consumedCopy());
                consumed = true;
            } else {
                nextSupplies.add(supply);
            }
        }
        if (!consumed) {
            return room;
        }
        return new BattleRoom(
                room.roomId(),
                roomVersion(room),
                room.playerId(),
                room.npcTemplateId(),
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
                room.summary(),
                room.battleLog()
        );
    }

    private boolean hasConsumedRetreatTalisman(BattleRoom room) {
        return room.supplies() != null && room.supplies().stream()
                .anyMatch(supply -> RETREAT_TALISMAN_CODE.equals(supply.code()) && Boolean.TRUE.equals(supply.consumed()));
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
        actions.add(new BattleFollowUpAction("PREPARE", "重新备战", "回到斗法页调整补给和功法。", "/battle", room.sourceType()));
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
                        List.of(new BattleFollowUpAction("EXPLORE", victory ? "继续事件链" : "回到线索分支", "回到探索页处理这条事件链的后续选择。", "/explore", sourceType))
                );
            }
            case "SECRET_REALM" -> {
                goalService.recordAction(playerId, "EXPLORE", 1, detail);
                yield new BattleSourceOutcome(
                        List.of(victory ? "秘境：守关战胜利已写入本次秘境推进。" : hasConsumedRetreatTalisman(room) ? "秘境：遁影符抵消部分撤退压力，已获普通奖励更稳定。" : "秘境：战败会提高撤退和伤势压力。"),
                        List.of(new BattleFollowUpAction("SECRET_REALM", victory ? "继续秘境" : "撤退结算", "回到秘境页继续推进或结算已获奖励。", "/secret-realm", sourceType))
                );
            }
            case "SECT_EVENT", "SECT_GOAL" -> {
                goalService.recordAction(playerId, "SECT_CONTRIBUTION", victory ? 2 : 1, detail);
                yield new BattleSourceOutcome(
                        List.of(victory ? "宗门：战果已登记为清剿或护送进度。" : "宗门：失利已登记为求援和敌情强度。"),
                        List.of(new BattleFollowUpAction("SECT", victory ? "回报宗门" : "宗门求援", "回到宗门页查看公共目标、贡献和求援。", "/sect", sourceType))
                );
            }
            case "CULTIVATION_PATH", "REALM_TRIAL" -> {
                goalService.recordAction(playerId, "BATTLE", 1, detail);
                yield new BattleSourceOutcome(
                        List.of(victory ? "路线试炼：战斗条件已达成，等待试炼系统消费。" : "路线试炼：失败已记录，可调整功法和补给后重试。"),
                        List.of(new BattleFollowUpAction("CHARACTER", "查看路线", "回到角色页查看路线和试炼准备。", "/character", sourceType))
                );
            }
            case "WORLD_TILE" -> new BattleSourceOutcome(
                    List.of(victory ? "世界：当前地块敌踪已清理，可继续探索或登记结果。" : "世界：敌踪仍会保留，建议先调息或请求援助。"),
                    List.of(new BattleFollowUpAction("WORLD", "返回地块", "回到世界地图处理敌踪、资源点或后续登记。", "/world", sourceType))
            );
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
            worldService.recordChronicle(
                    playerId,
                    eventType,
                    title,
                    content,
                    objectMapper.writeValueAsString(Map.of(
                            "npcCode", npcTemplate.getCode(),
                            "npcName", npcTemplate.getName(),
                            "sourceType", room.sourceType(),
                            "sourceId", room.sourceId(),
                            "sourceName", room.sourceName(),
                            "rounds", room.roundNumber(),
                            "winner", room.winnerId() != null,
                            "damageDealt", summary.totalDamageDealt(),
                            "damageTaken", summary.totalDamageTaken(),
                            "rewardMessages", reward == null ? List.of() : reward.messages()
                    ))
            );
        } catch (JsonProcessingException exception) {
            throw new BusinessException("世界纪事保存失败");
        }
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String normalizeSourceType(String sourceType) {
        return sourceType == null || sourceType.isBlank() ? "DIRECT" : sourceType;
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
                .limit(MAX_BATTLE_SUPPLIES)
                .toList();
        List<BattleSupply> supplies = new ArrayList<>();
        for (String code : normalizedCodes) {
            if (!RETREAT_TALISMAN_CODE.equals(code)) {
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
        String name = switch (realm == null ? "" : realm) {
            case "QI_REFINING" -> "练气";
            case "FOUNDATION" -> "筑基";
            case "GOLDEN_CORE" -> "金丹";
            case "NASCHANT_SOUL" -> "元婴";
            default -> "未知境界";
        };
        return name + " " + Math.max(1, realmLevel == null ? 1 : realmLevel) + " 层";
    }

    private List<String> failureBranches(String sourceType) {
        return switch (sourceType) {
            case "EVENT_CHAIN" -> List.of("事件链进入受伤或撤退分支", "可能丢失部分已收集线索");
            case "SECRET_REALM" -> List.of("秘境 run 增加伤势", "可撤退保留部分奖励");
            case "SECT_EVENT" -> List.of("宗门目标进度不增加", "可向宗门成员求援");
            case "WORLD_TILE" -> List.of("返回当前地块调息", "敌踪仍会保留一段时间");
            default -> List.of("战斗失败会保留战报", "气血最低保留 1 点并退回调息");
        };
    }

    private List<String> retreatCosts(String sourceType) {
        return switch (sourceType) {
            case "SECRET_REALM" -> List.of("撤退会结束当前秘境层推进", "已获普通奖励保留");
            case "SECT_EVENT" -> List.of("撤退不推进宗门贡献", "护送类任务可能损失物资");
            case "EVENT_CHAIN" -> List.of("撤退会进入事件链保守分支");
            default -> List.of("本战不发放战利品", "装备耐久仍可能损耗");
        };
    }

    private List<String> linkedSystems(String sourceType) {
        return switch (sourceType) {
            case "EVENT_CHAIN" -> List.of("事件链", "记录", "纪事");
            case "SECRET_REALM" -> List.of("秘境", "记录", "纪事");
            case "SECT_EVENT" -> List.of("宗门", "通知", "纪事");
            case "WORLD_TILE" -> List.of("世界地图", "记录", "纪事");
            default -> List.of("战斗记录", "纪事");
        };
    }

    private Map<String, Integer> playerSkillCostByName(Long playerId) {
        Map<String, Integer> costs = new HashMap<>();
        List<PlayerSkill> playerSkills = playerSkillMapper.selectList(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId));
        for (PlayerSkill playerSkill : playerSkills) {
            Skill skill = skillMapper.selectById(playerSkill.getSkillId());
            if (skill != null) {
                costs.put(skill.getName(), Math.max(0, skill.getMpCost()));
            }
        }
        return costs;
    }

    private String extractSkillName(String log) {
        int start = log.indexOf(" 使用 ");
        int end = log.indexOf("，", start);
        if (start < 0 || end <= start) {
            return "";
        }
        return log.substring(start + " 使用 ".length(), end);
    }

    private int extractNumber(Pattern pattern, String text, int fallback) {
        Matcher matcher = pattern.matcher(text);
        if (!matcher.find()) {
            return fallback;
        }
        return Integer.parseInt(matcher.group(1));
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
        return new PlayerSkillContext(skill, Math.max(1, playerSkill.getLevel()));
    }

    private List<Skill> npcSkills(NpcTemplate npcTemplate) {
        List<String> codes = parseCodes(npcTemplate.getSkillsJson());
        List<Skill> skills = new ArrayList<>();
        for (String code : codes) {
            Skill skill = skillMapper.selectOne(new LambdaQueryWrapper<Skill>().eq(Skill::getCode, code));
            if (skill != null) {
                skills.add(skill);
            }
        }
        if (skills.isEmpty()) {
            Skill fallback = skillMapper.selectById(1007L);
            if (fallback == null) {
                fallback = skillMapper.selectById(1001L);
            }
            if (fallback != null) {
                skills.add(fallback);
            }
        }
        return skills;
    }

    private List<String> parseCodes(String json) {
        try {
            return objectMapper.readerForListOf(String.class).readValue(json);
        } catch (Exception exception) {
            return List.of("BASIC_CLAW");
        }
    }

    private void createRoom(BattleRoom room) {
        try {
            redisTemplate.opsForValue().set(roomKey(room.roomId()), objectMapper.writeValueAsString(room), Duration.ofMinutes(roomTtlMinutes));
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战斗状态保存失败");
        }
    }

    private void saveResolvedRoom(BattleRoom previousRoom, BattleRoom nextRoom) {
        try {
            Long saved = redisTemplate.execute(
                    saveRoomIfVersionScript,
                    List.of(roomKey(previousRoom.roomId())),
                    String.valueOf(roomVersion(previousRoom)),
                    objectMapper.writeValueAsString(nextRoom),
                    String.valueOf(Duration.ofMinutes(roomTtlMinutes).getSeconds())
            );
            if (!Long.valueOf(1L).equals(saved)) {
                throw new BusinessException("战斗状态已变化，请刷新");
            }
        } catch (JsonProcessingException exception) {
            throw new BusinessException("战斗状态保存失败");
        }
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
            return;
        }
        BattleRoom room;
        try {
            room = readRoom(String.valueOf(activeRoomId));
        } catch (BusinessException exception) {
            redisTemplate.delete(activeBattleKey(playerId));
            return;
        }
        if ("ACTIVE".equals(room.status())) {
            throw new BusinessException("已有进行中的战斗");
        }
        redisTemplate.delete(activeBattleKey(playerId));
    }

    private void publish(BattleRoom room) {
        messagingTemplate.convertAndSendToUser(
                String.valueOf(room.playerId()),
                "/queue/battle/" + room.roomId(),
                room
        );
    }

    private void persistRecord(BattleRoom room) {
        try {
            BattleRecord record = new BattleRecord();
            record.setId(IdWorker.getId());
            record.setAttackerId(room.playerId());
            record.setDefenderNpcTemplateId(room.npcTemplateId());
            record.setWinnerId(room.winnerId());
            record.setBattleType("NPC");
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

    private String battleLockKey(String roomId) {
        return "battle:lock:" + roomId;
    }

    private record PlayerSkillContext(Skill skill, int level) {
    }

    private record BattleSourceOutcome(List<String> messages, List<BattleFollowUpAction> actions) {
        private static BattleSourceOutcome empty() {
            return new BattleSourceOutcome(List.of(), List.of());
        }
    }
}
