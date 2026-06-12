package com.xiuxian.game.raid.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleUnit;
import com.xiuxian.game.battle.service.CoopBattleResolver;
import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.service.NpcService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.raid.entity.RaidRun;
import com.xiuxian.game.raid.entity.RaidStageTemplate;
import com.xiuxian.game.raid.entity.RaidTeam;
import com.xiuxian.game.raid.entity.RaidTeamMember;
import com.xiuxian.game.raid.entity.RaidTemplate;
import com.xiuxian.game.raid.mapper.RaidRunAttemptMapper;
import com.xiuxian.game.raid.mapper.RaidRunMapper;
import com.xiuxian.game.raid.mapper.RaidStageTemplateMapper;
import com.xiuxian.game.raid.mapper.RaidTeamMapper;
import com.xiuxian.game.raid.mapper.RaidTeamMemberMapper;
import com.xiuxian.game.raid.mapper.RaidTemplateMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 组队周本运行状态机：开本、阶段战斗（复用 {@link CoopBattleResolver} 多单位自动推演 + 职责修正）、
 * 机关层提交、凶性叠加、终 Boss 跨尝试持久化血量、到期结算、固定产出 + roll 点。
 *
 * <p>本期阶段战斗为自动推演（在线真人逐招与约战窗口在后续接入），但已是完整的 3vN 同场共战：
 * 队伍三名成员（不足由傀儡补位）的快照作为我方单位，按职责施加属性修正后对阵阶段 NPC 组。</p>
 *
 * <p>并发：开本/阶段挑战/结算走每队 Redis 锁（{@code raid:lock:{teamId}}，TTL 10s），沿用项目锁模式。</p>
 */
@Service
public class RaidRunService {

    private final RaidTeamService raidTeamService;
    private final RaidTeamMapper teamMapper;
    private final RaidTeamMemberMapper memberMapper;
    private final RaidRunMapper runMapper;
    private final RaidRunAttemptMapper attemptMapper;
    private final RaidStageTemplateMapper stageMapper;
    private final com.xiuxian.game.raid.mapper.RaidTemplateMapper raidTemplateMapper;
    private final RaidLootService raidLootService;
    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final NpcService npcService;
    private final CoopBattleResolver coopBattleResolver;
    private final GameConfigService gameConfigService;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;
    private final ChatService chatService;

    public RaidRunService(
            RaidTeamService raidTeamService,
            RaidTeamMapper teamMapper,
            RaidTeamMemberMapper memberMapper,
            RaidRunMapper runMapper,
            RaidRunAttemptMapper attemptMapper,
            RaidStageTemplateMapper stageMapper,
            com.xiuxian.game.raid.mapper.RaidTemplateMapper raidTemplateMapper,
            RaidLootService raidLootService,
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            NpcService npcService,
            CoopBattleResolver coopBattleResolver,
            GameConfigService gameConfigService,
            ObjectMapper objectMapper,
            StringRedisTemplate redisTemplate,
            ChatService chatService
    ) {
        this.raidTeamService = raidTeamService;
        this.teamMapper = teamMapper;
        this.memberMapper = memberMapper;
        this.runMapper = runMapper;
        this.attemptMapper = attemptMapper;
        this.stageMapper = stageMapper;
        this.raidTemplateMapper = raidTemplateMapper;
        this.raidLootService = raidLootService;
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.npcService = npcService;
        this.coopBattleResolver = coopBattleResolver;
        this.gameConfigService = gameConfigService;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
        this.chatService = chatService;
    }

    // ===== 开本 =====

    @Transactional
    public RaidRun startRaid(Long playerId, String raidCode) {
        RaidTeam team = raidTeamService.requireTeamForLeader(playerId);
        return withLock(team.getId(), () -> {
            String weekKey = RaidWeek.currentWeekKey();
            RaidRun existing = findActiveRun(team.getId(), weekKey);
            if (existing != null) {
                return existing;
            }
            List<RaidTeamMember> members = raidTeamService.members(team.getId());
            if (members.size() < 3) {
                throw new BusinessException("队伍未满 3 人（含傀儡补位）方可开本");
            }
            List<RaidStageTemplate> stages = stages(raidCode);
            if (stages.isEmpty()) {
                throw new BusinessException("周本不存在或未配置阶段");
            }
            int windowHours = Math.max(1, gameConfigService.intValue("raid.window_hours", 72));
            ObjectNode state = objectMapper.createObjectNode();
            ObjectNode stagesNode = state.putObject("stages");
            for (RaidStageTemplate stage : stages) {
                ObjectNode s = stagesNode.putObject(String.valueOf(stage.getStageIndex()));
                s.put("cleared", false);
                s.put("ferocity", 0);
                s.putNull("lastHitPlayerId");
                // 终 Boss 持久化血量：起手为标定满血（下周继承减血在到期结算时写入下周，本期简化为满血）。
                if ("FINAL_BOSS".equals(stage.getStageType())) {
                    s.put("bossHpRemaining", Math.max(1, stage.getBossHp()));
                }
            }
            state.put("perfect", true);

            RaidRun run = new RaidRun();
            run.setId(IdWorker.getId());
            run.setTeamId(team.getId());
            run.setRaidCode(raidCode);
            run.setWeekKey(weekKey);
            run.setStartedAt(LocalDateTime.now());
            run.setExpiresAt(LocalDateTime.now().plusHours(windowHours));
            run.setStageStateJson(state.toString());
            run.setStatus("ACTIVE");
            runMapper.insert(run);
            chatService.broadcastSystem("【组队周本】" + team.getName() + " 开启了「" + raidName(raidCode) + "」，72 时辰内讨平方得圆满。");
            return run;
        });
    }

    // ===== 阶段战斗 =====

    @Transactional
    public StageChallengeResult challengeStage(Long playerId, int stageIndex) {
        RaidTeam team = raidTeamService.requireTeamForMember(playerId);
        return withLock(team.getId(), () -> {
            RaidRun run = requireActiveRun(team.getId());
            expireIfNeeded(run);
            if (!"ACTIVE".equals(run.getStatus())) {
                throw new BusinessException("本周副本已结束");
            }
            RaidStageTemplate stage = requireStage(run.getRaidCode(), stageIndex);
            ObjectNode state = (ObjectNode) readState(run);
            ObjectNode stages = (ObjectNode) state.get("stages");
            ObjectNode stageNode = (ObjectNode) stages.get(String.valueOf(stageIndex));
            if (stageNode == null) {
                throw new BusinessException("阶段不存在");
            }
            if (stageNode.path("cleared").asBoolean(false)) {
                throw new BusinessException("该阶段已通关");
            }
            if ("MECHANISM".equals(stage.getStageType())) {
                throw new BusinessException("机关层需提交指定物品，请用机关提交接口");
            }
            // 前序战斗阶段需先通关（小 Boss 可乱序，但终 Boss 需前 4 阶完成）。
            if ("FINAL_BOSS".equals(stage.getStageType()) && !allPriorCleared(stages, stageIndex)) {
                throw new BusinessException("需先讨平三头小兽王并破解机关，方可挑战终 Boss");
            }
            // 周出战次数校验。
            int weeklyAttempts = Math.max(1, gameConfigService.intValue("raid.member_weekly_attempts", 3));
            int used = weeklyAttemptsUsed(playerId, run.getWeekKey());
            if (used >= weeklyAttempts) {
                throw new BusinessException("本周战斗出战次数已用尽（" + used + "/" + weeklyAttempts + "）");
            }

            List<RaidTeamMember> members = raidTeamService.members(team.getId());
            int ferocity = stageNode.path("ferocity").asInt(0);

            // 构造我方单位（三名成员快照 + 职责属性修正）。
            List<BattleUnit> allies = buildAllyUnits(members);
            Map<String, List<CoopBattleResolver.PlayerSkillContext>> skillsByUnit = new java.util.HashMap<>();
            for (int i = 0; i < allies.size(); i++) {
                BattleUnit u = allies.get(i);
                skillsByUnit.put(u.unitId(), coopBattleResolver.loadEquippedSkills(u.playerId()));
            }

            // 构造敌方单位（阶段 NPC 组，凶性加攻，终 Boss 用持久化血量）。
            List<BattleUnit> enemies = buildEnemyUnits(stage, ferocity, stageNode);

            String roomId = "raid-" + run.getId() + "-" + stageIndex + "-" + System.currentTimeMillis();
            CoopBattleResolver.CoopBattleResult result = coopBattleResolver.resolve(
                    roomId, playerId, "RAID", String.valueOf(run.getId()), raidName(run.getRaidCode()) + "·" + stage.getName(),
                    allies, enemies, skillsByUnit, 30,
                    "组队周本：" + raidName(run.getRaidCode()) + " 阶段「" + stage.getName() + "」开战");

            // 记录出战次数。
            recordAttempt(run.getId(), playerId, run.getWeekKey(), stageIndex, roomId, result.allySideWon() ? "WIN" : "LOSE");

            boolean cleared = result.allySideWon();
            if ("FINAL_BOSS".equals(stage.getStageType())) {
                // 终 Boss：持久化剩余血量。
                int remaining = result.room().enemies().stream()
                        .filter(u -> "ENEMY-0".equals(u.unitId()))
                        .mapToInt(u -> Math.max(0, u.fighter().hp()))
                        .findFirst().orElse(0);
                stageNode.put("bossHpRemaining", cleared ? 0 : remaining);
            }
            if (cleared) {
                stageNode.put("cleared", true);
                stageNode.put("lastHitPlayerId", playerId);
            } else {
                int feroPerFail = Math.max(0, gameConfigService.intValue("raid.ferocity_per_fail_percent", 8));
                int feroCap = Math.max(0, gameConfigService.intValue("raid.ferocity_cap_percent", 40));
                stageNode.put("ferocity", Math.min(feroCap, ferocity + feroPerFail));
                state.put("perfect", false);
            }

            boolean runCleared = false;
            if (cleared && allStagesCleared(run.getRaidCode(), stages)) {
                run.setStatus("CLEARED");
                runCleared = true;
            }
            run.setStageStateJson(state.toString());
            runMapper.updateById(run);

            List<String> rewardMessages = new ArrayList<>();
            if (runCleared) {
                rewardMessages = settleClear(run, team, members);
            }

            return new StageChallengeResult(
                    cleared, runCleared, stageIndex, stage.getName(),
                    result.rounds(),
                    stageNode.path("ferocity").asInt(0),
                    "FINAL_BOSS".equals(stage.getStageType()) ? stageNode.path("bossHpRemaining").asInt(0) : 0,
                    rewardMessages, result.room().battleLog());
        });
    }

    // ===== 机关层 =====

    @Transactional
    public StageChallengeResult contributeMechanism(Long playerId, int stageIndex) {
        RaidTeam team = raidTeamService.requireTeamForMember(playerId);
        return withLock(team.getId(), () -> {
            RaidRun run = requireActiveRun(team.getId());
            expireIfNeeded(run);
            if (!"ACTIVE".equals(run.getStatus())) {
                throw new BusinessException("本周副本已结束");
            }
            RaidStageTemplate stage = requireStage(run.getRaidCode(), stageIndex);
            if (!"MECHANISM".equals(stage.getStageType())) {
                throw new BusinessException("该阶段非机关层");
            }
            ObjectNode state = (ObjectNode) readState(run);
            ObjectNode stages = (ObjectNode) state.get("stages");
            ObjectNode stageNode = (ObjectNode) stages.get(String.valueOf(stageIndex));
            if (stageNode.path("cleared").asBoolean(false)) {
                throw new BusinessException("机关已破解");
            }
            JsonNode mechanism = readJson(stage.getMechanismJson());
            JsonNode items = mechanism == null ? null : mechanism.get("items");
            if (items == null || !items.isArray()) {
                throw new BusinessException("机关配置缺失");
            }
            boolean hasBreak = raidTeamService.members(team.getId()).stream()
                    .anyMatch(m -> "BREAK".equals(m.getRole()));
            int discount = hasBreak ? Math.max(0, gameConfigService.intValue("raid.mechanism_break_discount_percent", 30)) : 0;

            // 校验并扣除（由发起者一次性提交，简化为单人凑齐；可后续改为三人累计）。
            for (JsonNode item : items) {
                String code = item.path("code").asText("");
                int qty = item.path("quantity").asInt(0);
                int need = discount > 0 ? Math.max(1, (int) Math.ceil(qty * (100 - discount) / 100.0)) : qty;
                consumeItem(playerId, code, need);
            }
            stageNode.put("cleared", true);

            boolean runCleared = false;
            List<String> rewardMessages = new ArrayList<>();
            if (allStagesCleared(run.getRaidCode(), stages)) {
                run.setStatus("CLEARED");
                runCleared = true;
            }
            run.setStageStateJson(state.toString());
            runMapper.updateById(run);
            if (runCleared) {
                rewardMessages = settleClear(run, team, raidTeamService.members(team.getId()));
            }
            return new StageChallengeResult(true, runCleared, stageIndex, stage.getName(), 0, 0, 0, rewardMessages, List.of("机关「" + stage.getName() + "」已破解"));
        });
    }

    // ===== 通关结算 =====

    private List<String> settleClear(RaidRun run, RaidTeam team, List<RaidTeamMember> members) {
        List<String> messages = new ArrayList<>();
        int baseMaterial = Math.max(0, gameConfigService.intValue("raid.base_main_material", 6));
        int perfectBonus = Math.max(0, gameConfigService.intValue("raid.perfect_bonus_material", 2));
        boolean perfect = readState(run).path("perfect").asBoolean(false);
        int lendPercent = Math.max(0, gameConfigService.intValue("puppet.lend_reward_percent", 30));

        for (RaidTeamMember m : members) {
            boolean puppet = Integer.valueOf(1).equals(m.getIsPuppet());
            int material = puppet
                    ? Math.max(0, baseMaterial * lendPercent / 100)
                    : baseMaterial + (perfect ? perfectBonus : 0);
            if (material > 0) {
                grantItem(m.getPlayerId(), "NATAL_FORGE_BONE", material);
            }
            // 首通法宝胚：队内尚无法宝者各得 1（真人成员）。简化：真人成员若背包无胚且未认主则发。
            if (!puppet) {
                raidLootService.grantFirstClearEmbryoIfEligible(m.getPlayerId());
            }
        }
        messages.add("通关产出：每人本命主材 ×" + baseMaterial + (perfect ? "（完美通关 +" + perfectBonus + "）" : ""));

        // roll 点稀有掉落。
        raidLootService.createRollsForRun(run, members);
        chatService.broadcastSystem("【组队周本】" + team.getName() + " 讨平了「" + raidName(run.getRaidCode()) + "」"
                + (perfect ? "，全程零失误，完美通关！" : "！") + " 稀有战利品已进入 roll 点。");
        return messages;
    }

    // ===== 到期结算 =====

    private void expireIfNeeded(RaidRun run) {
        if (!"ACTIVE".equals(run.getStatus())) {
            return;
        }
        if (run.getExpiresAt() != null && LocalDateTime.now().isAfter(run.getExpiresAt())) {
            run.setStatus("FAILED");
            int failMaterial = Math.max(0, gameConfigService.intValue("raid.fail_week_material", 2));
            for (RaidTeamMember m : raidTeamService.members(run.getTeamId())) {
                if (!Integer.valueOf(1).equals(m.getIsPuppet()) && failMaterial > 0) {
                    grantItem(m.getPlayerId(), "NATAL_FORGE_BONE", failMaterial);
                }
            }
            runMapper.updateById(run);
        }
    }

    // ===== 单位构造 =====

    private List<BattleUnit> buildAllyUnits(List<RaidTeamMember> members) {
        int mainPct = gameConfigService.intValue("raid.role_main_damage_percent", 20);
        int guardReduction = gameConfigService.intValue("raid.role_guard_reduction_percent", 25);
        List<BattleUnit> allies = new ArrayList<>();
        int slot = 0;
        for (RaidTeamMember m : members) {
            Player p = playerMapper.selectById(m.getPlayerId());
            if (p == null) {
                continue;
            }
            EffectivePlayerStats stats = playerService.effectiveStats(p);
            // 职责属性修正：主攻攻击 +mainPct%；护持自身攻击 -guardReduction%（破势的护盾/机关加成在机关层体现）。
            int attack = stats.attack();
            if ("MAIN".equals(m.getRole())) {
                attack = Math.round(attack * (100 + mainPct) / 100.0f);
            } else if ("GUARD".equals(m.getRole())) {
                attack = Math.round(attack * (100 - guardReduction) / 100.0f);
            }
            boolean puppet = Integer.valueOf(1).equals(m.getIsPuppet());
            String controller = puppet ? BattleUnit.CONTROLLER_PUPPET : BattleUnit.CONTROLLER_PLAYER;
            BattleFighter f = new BattleFighter(
                    "ALLY-" + slot, p.getNickname() + (puppet ? "(傀儡)" : "·" + roleLabel(m.getRole())),
                    "PLAYER", p.getId(), p.getSpiritRoot(), p.getRealm(), p.getRealmLevel(),
                    stats.maxHp(), stats.maxHp(), stats.maxMp(), stats.maxMp(),
                    Math.max(1, attack), stats.defense(), List.of());
            allies.add(BattleUnit.ofPlayer(BattleUnit.SIDE_ALLY, slot, controller, p.getId(), f));
            slot++;
        }
        if (allies.isEmpty()) {
            throw new BusinessException("队伍成员无效");
        }
        return allies;
    }

    private List<BattleUnit> buildEnemyUnits(RaidStageTemplate stage, int ferocity, ObjectNode stageNode) {
        JsonNode group = readJson(stage.getNpcGroupJson());
        List<BattleUnit> enemies = new ArrayList<>();
        if (group == null || !group.isArray() || group.isEmpty()) {
            throw new BusinessException("阶段敌方配置缺失");
        }
        int idx = 0;
        for (JsonNode node : group) {
            long templateId = node.path("templateId").asLong(0);
            int statPercent = node.path("statPercent").asInt(100);
            NpcTemplate npc = npcService.requireTemplate(templateId);
            int hp;
            if (idx == 0 && "FINAL_BOSS".equals(stage.getStageType())) {
                // 终 Boss 主敌：用持久化剩余血量（跨尝试）。
                hp = Math.max(1, stageNode.path("bossHpRemaining").asInt(Math.max(1, stage.getBossHp())));
            } else if (idx == 0 && stage.getBossHp() != null && stage.getBossHp() > 0) {
                hp = stage.getBossHp();
            } else {
                hp = scale(npc.getMaxHp(), statPercent);
            }
            int atk = scale(npc.getAttack(), statPercent);
            atk = Math.round(atk * (100 + Math.max(0, ferocity)) / 100.0f); // 凶性加攻
            int def = scale(npc.getDefense(), statPercent);
            int mp = scale(npc.getMaxMp(), statPercent);
            BattleFighter f = new BattleFighter(
                    "ENEMY-" + idx, stage.getName() + (group.size() > 1 ? "·" + (idx + 1) : ""),
                    "NPC", npc.getId(), "", npc.getRealm(), npc.getRealmLevel(),
                    hp, hp, mp, mp, atk, def, List.of());
            enemies.add(BattleUnit.ofNpc(BattleUnit.SIDE_ENEMY, idx, npc.getId(), f));
            idx++;
        }
        return enemies;
    }

    // ===== 查询 =====

    public RaidRun currentRun(Long playerId) {
        RaidTeam team = raidTeamService.findTeamForPlayer(playerId);
        if (team == null) {
            return null;
        }
        RaidRun run = findActiveRun(team.getId(), RaidWeek.currentWeekKey());
        if (run != null) {
            expireIfNeeded(run);
        }
        return run;
    }

    // ===== 辅助 =====

    private RaidRun findActiveRun(Long teamId, String weekKey) {
        return runMapper.selectOne(new LambdaQueryWrapper<RaidRun>()
                .eq(RaidRun::getTeamId, teamId)
                .eq(RaidRun::getWeekKey, weekKey)
                .last("LIMIT 1"));
    }

    private RaidRun requireActiveRun(Long teamId) {
        RaidRun run = findActiveRun(teamId, RaidWeek.currentWeekKey());
        if (run == null) {
            throw new BusinessException("本周尚未开本");
        }
        return run;
    }

    private List<RaidStageTemplate> stages(String raidCode) {
        return stageMapper.selectList(new LambdaQueryWrapper<RaidStageTemplate>()
                .eq(RaidStageTemplate::getRaidCode, raidCode)
                .eq(RaidStageTemplate::getEnabled, 1)
                .orderByAsc(RaidStageTemplate::getStageIndex));
    }

    private RaidStageTemplate requireStage(String raidCode, int stageIndex) {
        RaidStageTemplate stage = stageMapper.selectOne(new LambdaQueryWrapper<RaidStageTemplate>()
                .eq(RaidStageTemplate::getRaidCode, raidCode)
                .eq(RaidStageTemplate::getStageIndex, stageIndex)
                .last("LIMIT 1"));
        if (stage == null) {
            throw new BusinessException("阶段不存在");
        }
        return stage;
    }

    private boolean allPriorCleared(ObjectNode stages, int stageIndex) {
        for (int i = 1; i < stageIndex; i++) {
            JsonNode s = stages.get(String.valueOf(i));
            if (s == null || !s.path("cleared").asBoolean(false)) {
                return false;
            }
        }
        return true;
    }

    private boolean allStagesCleared(String raidCode, ObjectNode stages) {
        for (RaidStageTemplate stage : stages(raidCode)) {
            JsonNode s = stages.get(String.valueOf(stage.getStageIndex()));
            if (s == null || !s.path("cleared").asBoolean(false)) {
                return false;
            }
        }
        return true;
    }

    private int weeklyAttemptsUsed(Long playerId, String weekKey) {
        return Math.toIntExact(attemptMapper.selectCount(new LambdaQueryWrapper<com.xiuxian.game.raid.entity.RaidRunAttempt>()
                .eq(com.xiuxian.game.raid.entity.RaidRunAttempt::getPlayerId, playerId)
                .eq(com.xiuxian.game.raid.entity.RaidRunAttempt::getWeekKey, weekKey)));
    }

    private void recordAttempt(Long runId, Long playerId, String weekKey, int stageIndex, String roomId, String result) {
        com.xiuxian.game.raid.entity.RaidRunAttempt a = new com.xiuxian.game.raid.entity.RaidRunAttempt();
        a.setId(IdWorker.getId());
        a.setRunId(runId);
        a.setPlayerId(playerId);
        a.setWeekKey(weekKey);
        a.setStageIndex(stageIndex);
        a.setBattleRoomId(roomId);
        a.setResult(result);
        attemptMapper.insert(a);
    }

    private void consumeItem(Long playerId, String code, int quantity) {
        if (quantity <= 0) {
            return;
        }
        ItemTemplate template = itemTemplateByCode(code);
        if (template == null) {
            throw new BusinessException("机关所需物品未开放：" + code);
        }
        com.xiuxian.game.inventory.entity.PlayerItem owned = playerItemMapper.selectOne(
                new LambdaQueryWrapper<com.xiuxian.game.inventory.entity.PlayerItem>()
                        .eq(com.xiuxian.game.inventory.entity.PlayerItem::getPlayerId, playerId)
                        .eq(com.xiuxian.game.inventory.entity.PlayerItem::getItemTemplateId, template.getId())
                        .gt(com.xiuxian.game.inventory.entity.PlayerItem::getQuantity, 0)
                        .last("LIMIT 1"));
        if (owned == null || owned.getQuantity() == null || owned.getQuantity() < quantity) {
            throw new BusinessException("机关材料不足：" + template.getName() + " 需 " + quantity);
        }
        if (playerItemMapper.decrementQuantity(owned.getId(), playerId, quantity) != 1) {
            throw new BusinessException("机关材料扣除失败");
        }
    }

    private void grantItem(Long playerId, String code, int quantity) {
        if (quantity <= 0) {
            return;
        }
        ItemTemplate template = itemTemplateByCode(code);
        if (template == null) {
            return;
        }
        playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), quantity, "BOUND");
    }

    private ItemTemplate itemTemplateByCode(String code) {
        return itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .last("LIMIT 1"));
    }

    private JsonNode readState(RaidRun run) {
        JsonNode node = readJson(run.getStageStateJson());
        if (node == null || !node.isObject()) {
            throw new BusinessException("副本状态损坏");
        }
        return node;
    }

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    private int scale(int base, int percent) {
        return Math.max(1, Math.round(base * Math.max(1, percent) / 100.0f));
    }

    private String roleLabel(String role) {
        return switch (role == null ? "" : role) {
            case "MAIN" -> "主攻";
            case "BREAK" -> "破势";
            case "GUARD" -> "护持";
            default -> "成员";
        };
    }

    private String raidName(String raidCode) {
        RaidTemplate t = raidTemplate(raidCode);
        return t == null ? raidCode : t.getName();
    }

    private RaidTemplate raidTemplate(String raidCode) {
        RaidTemplate found = raidTemplateMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RaidTemplate>()
                .eq(RaidTemplate::getCode, raidCode)
                .last("LIMIT 1"));
        if (found == null) {
            throw new BusinessException("周本不存在：" + raidCode);
        }
        return found;
    }

    private <T> T withLock(Long teamId, java.util.function.Supplier<T> action) {
        String key = "raid:lock:" + teamId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(10));
        if (!Boolean.TRUE.equals(locked)) {
            throw new BusinessException("队伍操作进行中，请稍候再试");
        }
        try {
            return action.get();
        } finally {
            redisTemplate.delete(key);
        }
    }

    /** 阶段挑战结果。 */
    public record StageChallengeResult(
            boolean stageCleared,
            boolean runCleared,
            int stageIndex,
            String stageName,
            int rounds,
            int ferocity,
            int bossHpRemaining,
            List<String> rewardMessages,
            List<String> battleLog
    ) {
    }
}
