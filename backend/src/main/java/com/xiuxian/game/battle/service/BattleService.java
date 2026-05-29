package com.xiuxian.game.battle.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.dto.BattleActionRequest;
import com.xiuxian.game.battle.dto.BattleHistoryResponse;
import com.xiuxian.game.battle.dto.StartNpcBattleRequest;
import com.xiuxian.game.battle.dto.TrainingSimulationResponse;
import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleSummary;
import com.xiuxian.game.common.web.BusinessException;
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

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerEquipmentMapper playerEquipmentMapper;
    private final PlayerSkillMapper playerSkillMapper;
    private final SkillMapper skillMapper;
    private final NpcService npcService;
    private final NpcDecisionService npcDecisionService;
    private final BattleRecordMapper battleRecordMapper;
    private final BattleRewardResolver battleRewardResolver;
    private final GoalService goalService;
    private final RankingService rankingService;
    private final WorldService worldService;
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
            PlayerSkillMapper playerSkillMapper,
            SkillMapper skillMapper,
            NpcService npcService,
            NpcDecisionService npcDecisionService,
            BattleRecordMapper battleRecordMapper,
            BattleRewardResolver battleRewardResolver,
            GoalService goalService,
            RankingService rankingService,
            WorldService worldService,
            StringRedisTemplate redisTemplate,
            SimpMessagingTemplate messagingTemplate,
            ObjectMapper objectMapper,
            @Value("${game.battle.round-seconds}") long roundSeconds,
            @Value("${game.battle.room-ttl-minutes}") long roomTtlMinutes
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerEquipmentMapper = playerEquipmentMapper;
        this.playerSkillMapper = playerSkillMapper;
        this.skillMapper = skillMapper;
        this.npcService = npcService;
        this.npcDecisionService = npcDecisionService;
        this.battleRecordMapper = battleRecordMapper;
        this.battleRewardResolver = battleRewardResolver;
        this.goalService = goalService;
        this.rankingService = rankingService;
        this.worldService = worldService;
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
        String roomId = UUID.randomUUID().toString();
        BattleRoom room = new BattleRoom(
                roomId,
                0,
                playerId,
                npc.getId(),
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
                Map.of(),
                Map.of(),
                null,
                null,
                List.of("战斗开始：" + player.getNickname() + " 遭遇 " + npc.getName())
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
            String stance = normalizeStance(request.stance());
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

        List<String> logs = new ArrayList<>(room.battleLog());
        BattleFighter player = room.player();
        BattleFighter npc = room.npc();
        if (playerTimeout) {
            logs.add("第 " + room.roundNumber() + " 回合：" + player.name() + " 犹豫过久，错失出手机会");
        } else {
            RoundResult playerResult = applySkill(player, npc, playerSkill.skill(), stance, playerSkill.level());
            player = playerResult.attacker();
            npc = playerResult.defender();
            player = applyStanceAfterAction(player, stance);
            logs.add("第 " + room.roundNumber() + " 回合：" + player.name() + " 使用 " + playerSkill.skill().getName() + "，" + stanceLabel(stance) + "，" + playerResult.message());
        }

        if (npc.hp() > 0 && npcSkill != null) {
            RoundResult npcResult = applySkill(npc, player, npcSkill, "BALANCED", 1);
            npc = npcResult.attacker();
            player = npcResult.defender();
            logs.add("第 " + room.roundNumber() + " 回合：" + npc.name() + " 使用 " + npcSkill.getName() + "，" + npcResult.message());
        } else if (npc.hp() > 0) {
            logs.add("第 " + room.roundNumber() + " 回合：" + npc.name() + " 灵力不足，未能出手");
        }

        Map<String, Integer> playerCooldowns = tickCooldowns(room.playerCooldowns());
        if (!playerTimeout) {
            int playerCooldown = cooldownRemainingAfterUse(playerSkill.skill());
            if (playerCooldown > 0) {
                playerCooldowns.put(String.valueOf(playerSkill.skill().getId()), playerCooldown);
            }
        }
        Map<String, Integer> npcCooldowns = tickCooldowns(room.npcCooldowns());
        if (npcSkill != null) {
            int npcCooldown = cooldownRemainingAfterUse(npcSkill);
            if (npcCooldown > 0) {
                npcCooldowns.put(String.valueOf(npcSkill.getId()), npcCooldown);
            }
        }

        BattleRoom nextRoom;
        if (player.hp() <= 0 || npc.hp() <= 0) {
            Long winnerId = player.hp() > 0 ? playerId : null;
            String status = "FINISHED";
            if (winnerId != null) {
                logs.add("战斗结束：" + player.name() + " 获胜");
            } else {
                logs.add("战斗结束：" + player.name() + " 战败");
            }
            nextRoom = new BattleRoom(room.roomId(), roomVersion(room) + 1, room.playerId(), room.npcTemplateId(), status, room.roundNumber(), Instant.now(), player, npc, playerCooldowns, npcCooldowns, winnerId, null, logs);
        } else {
            nextRoom = new BattleRoom(
                    room.roomId(),
                    roomVersion(room) + 1,
                    room.playerId(),
                    room.npcTemplateId(),
                    "ACTIVE",
                    room.roundNumber() + 1,
                    Instant.now().plusSeconds(roundSeconds),
                    player.tickBuffs(),
                    npc.tickBuffs(),
                    playerCooldowns,
                    npcCooldowns,
                    null,
                    null,
                    logs
            );
        }
        return nextRoom;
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
        }
        BattleSummary summary = buildBattleSummary(room, npcTemplate, reward);
        logs.add("战斗复盘：" + String.join("；", summary.narrative()));
        recordBattleChronicle(playerId, room, npcTemplate, summary, reward);
        BattleRoom enrichedRoom = new BattleRoom(
                room.roomId(),
                roomVersion(room),
                room.playerId(),
                room.npcTemplateId(),
                room.status(),
                room.roundNumber(),
                room.turnDeadline(),
                room.player(),
                room.npc(),
                room.playerCooldowns(),
                room.npcCooldowns(),
                room.winnerId(),
                summary,
                logs
        );
        persistRecord(enrichedRoom);
        redisTemplate.delete(activeBattleKey(playerId));
        createRoom(enrichedRoom);
        return enrichedRoom;
    }

    private BattleSummary buildBattleSummary(BattleRoom room, NpcTemplate npcTemplate, RewardSummary reward) {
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
        return new BattleSummary(damageDealt, damageTaken, healing, mpCost, keyRound, narrative);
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

    private RoundResult applySkill(BattleFighter attacker, BattleFighter defender, Skill skill, String stance, int level) {
        int nextMp = Math.max(0, attacker.mp() - Math.max(0, skill.getMpCost()));
        int levelBonus = Math.max(0, level - 1);
        if ("SUPPORT".equals(skill.getType()) || skill.getDamage() < 0) {
            int heal = Math.round(Math.abs(skill.getDamage()) * (1.0f + levelBonus * 0.12f));
            BattleFighter nextAttacker = attacker.withHpMp(Math.min(attacker.maxHp(), attacker.hp() + heal), nextMp);
            return new RoundResult(nextAttacker, defender, "恢复 " + heal + " 点体力");
        }
        if ("DEFENSE".equals(skill.getType())) {
            BattleFighter nextAttacker = attacker.withHpMp(attacker.hp(), nextMp).withBuff("SHIELD");
            return new RoundResult(nextAttacker, defender, "进入护身状态");
        }
        int shieldReduction = defender.hasBuff("SHIELD") ? 12 : 0;
        int skillDamage = Math.round(Math.max(0, skill.getDamage()) * (1.0f + levelBonus * 0.12f));
        int damage = Math.max(1, attacker.attack() + skillDamage - defender.defense() - shieldReduction);
        StringBuilder prefix = new StringBuilder();
        BattleFighter nextAttacker = attacker.withHpMp(attacker.hp(), nextMp);
        if ("PLAYER".equals(attacker.type())) {
            if (attacker.hasBuff("CHARGED")) {
                damage = Math.max(1, Math.round(damage * 1.5f));
                nextAttacker = nextAttacker.withoutBuff("CHARGED");
                prefix.append("蓄势强化，");
            }
            damage = switch (stance) {
                case "ATTACK" -> Math.max(1, Math.round(damage * 1.2f));
                case "DEFENSE" -> Math.max(1, Math.round(damage * 0.85f));
                default -> damage;
            };
        }
        damage = applyIncomingStanceModifier(defender, damage);
        ElementalAffinity.Result elemental = ElementalAffinity.adjust(skill.getElement(), defender.realm(), defender.type(), damage);
        damage = elemental.damage();
        prefix.append(elemental.prefix());
        BattleFighter nextDefender = defender.withHpMp(Math.max(0, defender.hp() - damage), defender.mp());
        return new RoundResult(nextAttacker, nextDefender, prefix + "造成 " + damage + " 点影响");
    }

    private BattleFighter applyStanceAfterAction(BattleFighter player, String stance) {
        return switch (stance) {
            case "ATTACK" -> player.withBuff("STANCE_ATTACK");
            case "DEFENSE" -> player.withBuff("STANCE_DEFENSE");
            case "CHARGE" -> player.withBuff("STANCE_CHARGE").withBuff("CHARGED", 2);
            default -> player;
        };
    }

    private int applyIncomingStanceModifier(BattleFighter defender, int damage) {
        if (defender.hasBuff("STANCE_ATTACK")) {
            return Math.max(1, Math.round(damage * 1.15f));
        }
        if (defender.hasBuff("STANCE_DEFENSE")) {
            return Math.max(1, Math.round(damage * 0.75f));
        }
        if (defender.hasBuff("STANCE_CHARGE")) {
            return Math.max(1, Math.round(damage * 1.25f));
        }
        return damage;
    }

    private String normalizeStance(String stance) {
        if (stance == null || stance.isBlank()) {
            return "BALANCED";
        }
        return switch (stance) {
            case "ATTACK", "DEFENSE", "CHARGE" -> stance;
            default -> "BALANCED";
        };
    }

    private String stanceLabel(String stance) {
        return switch (stance) {
            case "ATTACK" -> "攻势";
            case "DEFENSE" -> "守势";
            case "CHARGE" -> "蓄势";
            default -> "平衡";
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

    private int cooldownRemainingAfterUse(Skill skill) {
        return Math.max(0, (skill.getCooldown() == null ? 0 : skill.getCooldown()) - 1);
    }

    private Map<String, Integer> tickCooldowns(Map<String, Integer> current) {
        Map<String, Integer> next = new HashMap<>();
        if (current == null) {
            return next;
        }
        current.forEach((skillId, cooldown) -> {
            int remain = cooldown == null ? 0 : cooldown - 1;
            if (remain > 0) {
                next.put(skillId, remain);
            }
        });
        return next;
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

    private record RoundResult(BattleFighter attacker, BattleFighter defender, String message) {
    }

    private record PlayerSkillContext(Skill skill, int level) {
    }
}
