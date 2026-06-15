package com.xiuxian.game.battle.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.battle.dto.HuntResultResponse;
import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleUnit;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.material.service.AuxiliaryMaterialRewardService;
import com.xiuxian.game.material.service.MaterialCapResult;
import com.xiuxian.game.material.service.MaterialCapService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.service.NpcService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerSkill;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillEffect;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillEffectMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 结伴狩猎：一期多单位引擎的验证场景。
 *
 * <p>队长 + 可选 1 名离线好友傀儡快照（我方 1~2 单位）对阵节点野怪 ×队伍人数（敌方多单位），
 * 由 {@link MultiUnitBattleEngine} 自动推演整场（各单位自动选招，与离线应战 AI 同口径）。
 * 胜利后按人均 {@code hunt.reward_multiplier_percent} 发放灵石/修为，并尝试发放灵纹辅料（计入周上限）；
 * 被借离线玩家获 {@code puppet.lend_reward_percent} 比例的灵石分成。每人每日 {@code hunt.daily_limit} 次。</p>
 *
 * <p>本期为自动推演版（不引入 WS 逐回合手动出招，离线/傀儡天然自动）；约战窗口与真人逐招在后续版本接入。</p>
 */
@Service
public class HuntService {

    private static final int MAX_ROUNDS = 30;
    private static final String AUXILIARY_REWARD_SOURCE_TYPE = "HUNT";
    private static final String AUXILIARY_REWARD_REASON = "Hunt auxiliary";

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerSkillMapper playerSkillMapper;
    private final SkillMapper skillMapper;
    private final SkillEffectMapper skillEffectMapper;
    private final NpcService npcService;
    private final GameConfigService gameConfigService;
    private final MaterialCapService materialCapService;
    private final AuxiliaryMaterialRewardService auxiliaryMaterialRewardService;
    private final StringRedisTemplate redisTemplate;
    private final com.xiuxian.game.pet.service.PetService petService;
    private final com.xiuxian.game.realm.service.RealmService realmService;

    public HuntService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerSkillMapper playerSkillMapper,
            SkillMapper skillMapper,
            SkillEffectMapper skillEffectMapper,
            NpcService npcService,
            GameConfigService gameConfigService,
            MaterialCapService materialCapService,
            AuxiliaryMaterialRewardService auxiliaryMaterialRewardService,
            StringRedisTemplate redisTemplate,
            com.xiuxian.game.pet.service.PetService petService,
            com.xiuxian.game.realm.service.RealmService realmService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerSkillMapper = playerSkillMapper;
        this.skillMapper = skillMapper;
        this.skillEffectMapper = skillEffectMapper;
        this.npcService = npcService;
        this.gameConfigService = gameConfigService;
        this.materialCapService = materialCapService;
        this.auxiliaryMaterialRewardService = auxiliaryMaterialRewardService;
        this.redisTemplate = redisTemplate;
        this.petService = petService;
        this.realmService = realmService;
    }

    /**
     * 发起一场结伴狩猎并自动推演到结束。
     *
     * @param playerId        队长
     * @param npcTemplateId   目标野怪模板
     * @param borrowedPlayerId 借用的离线好友（可空；不可借自己、不可借在线玩家）
     */
    @Transactional
    public HuntResultResponse hunt(Long playerId, Long npcTemplateId, Long borrowedPlayerId) {
        Player leader = playerService.requirePlayer(playerId);
        if (npcTemplateId == null) {
            throw new BusinessException("缺少狩猎目标");
        }
        int dailyLimit = Math.max(1, gameConfigService.intValue("hunt.daily_limit", 3));
        int used = huntUsedToday(playerId);
        if (used >= dailyLimit) {
            throw new BusinessException("今日结伴狩猎次数已用尽（" + used + "/" + dailyLimit + "）");
        }

        NpcTemplate npc = npcService.requireTemplate(npcTemplateId);
        int enemyStatPercent = Math.max(1, gameConfigService.intValue("hunt.enemy_stat_percent", 110));
        int maxAlly = Math.max(1, gameConfigService.intValue("battle.room.max_ally_units", 3));
        int aoePercent = Math.max(0, gameConfigService.intValue("battle.aoe_damage_percent", 60));

        // ===== 组建我方单位 =====
        List<BattleUnit> allies = new ArrayList<>();
        Map<String, List<PlayerSkillContext>> skillsByUnit = new HashMap<>();
        EffectivePlayerStats leaderStats = playerService.effectiveStats(leader);
        BattleFighter leaderFighter = new BattleFighter(
                "ALLY-0", leader.getNickname(), "PLAYER", leader.getId(),
                leader.getSpiritRoot(), leader.getRealm(), leader.getRealmLevel(),
                leaderStats.maxHp(), leaderStats.maxHp(), leaderStats.maxMp(), leaderStats.maxMp(),
                leaderStats.attack(), leaderStats.defense(), List.of());
        allies.add(BattleUnit.ofPlayer(BattleUnit.SIDE_ALLY, 0, BattleUnit.CONTROLLER_PLAYER, leader.getId(), leaderFighter));
        skillsByUnit.put("ALLY-0", loadEquippedSkills(leader.getId()));

        Player borrowed = null;
        if (borrowedPlayerId != null && maxAlly >= 2) {
            borrowed = resolveBorrowable(playerId, borrowedPlayerId);
            EffectivePlayerStats bStats = playerService.effectiveStats(borrowed);
            BattleFighter pFighter = new BattleFighter(
                    "ALLY-1", borrowed.getNickname() + "(傀儡)", "PLAYER", borrowed.getId(),
                    borrowed.getSpiritRoot(), borrowed.getRealm(), borrowed.getRealmLevel(),
                    bStats.maxHp(), bStats.maxHp(), bStats.maxMp(), bStats.maxMp(),
                    bStats.attack(), bStats.defense(), List.of());
            allies.add(BattleUnit.ofPlayer(BattleUnit.SIDE_ALLY, 1, BattleUnit.CONTROLLER_PUPPET, borrowed.getId(), pFighter));
            skillsByUnit.put("ALLY-1", loadEquippedSkills(borrowed.getId()));
        }

        // ===== 出战灵宠补位（占下一个空闲我方槽，傀儡 AI 驱动；满编则不入场） =====
        com.xiuxian.game.pet.entity.PlayerPet activePet = petService.activePet(playerId);
        if (activePet != null && allies.size() < maxAlly) {
            com.xiuxian.game.pet.service.PetService.PetCombatSnapshot snap = petService.combatSnapshot(leader, activePet);
            if (snap != null) {
                int slot = allies.size();
                String unitId = BattleUnit.SIDE_ALLY + "-" + slot;
                BattleFighter petFighter = new BattleFighter(
                        unitId, snap.name() + "(灵宠)", "PET", activePet.getId(),
                        snap.element(), leader.getRealm(), leader.getRealmLevel(),
                        snap.hp(), snap.hp(), snap.mp(), snap.mp(), snap.attack(), snap.defense(), List.of());
                allies.add(BattleUnit.ofPlayer(BattleUnit.SIDE_ALLY, slot, BattleUnit.CONTROLLER_PUPPET, leader.getId(), petFighter));
                skillsByUnit.put(unitId, loadSkillsByCode(snap.skillCodes()));
            }
        }

        // ===== 组建敌方单位：野怪 ×队伍人数，属性 ×enemyStatPercent =====
        int partySize = allies.size();
        List<BattleUnit> enemies = new ArrayList<>();
        for (int i = 0; i < partySize; i++) {
            int hp = scale(npc.getMaxHp(), enemyStatPercent);
            int mp = scale(npc.getMaxMp(), enemyStatPercent);
            int atk = scale(npc.getAttack(), enemyStatPercent);
            int def = scale(npc.getDefense(), enemyStatPercent);
            BattleFighter eFighter = new BattleFighter(
                    "ENEMY-" + i, npc.getName() + (partySize > 1 ? "·" + (i + 1) : ""), "NPC", npc.getId(),
                    "", npc.getRealm(), npc.getRealmLevel(), hp, hp, mp, mp, atk, def, List.of());
            enemies.add(BattleUnit.ofNpc(BattleUnit.SIDE_ENEMY, i, npc.getId(), eFighter));
        }

        List<BattleUnit> units = new ArrayList<>();
        units.addAll(allies);
        units.addAll(enemies);

        BattleRoom room = BattleRoom.singleUnit(
                "hunt-" + playerId + "-" + npcTemplateId, 0, playerId, npc.getId(), null, false, false,
                null, "", null, "", "HUNT", String.valueOf(npcTemplateId), "结伴狩猎·" + npc.getName(),
                "ACTIVE", 1, java.time.Instant.now().plusSeconds(30),
                leaderFighter, enemies.get(0).fighter(), List.of(), Map.of(), Map.of(),
                null, null, null,
                List.of("结伴狩猎开始：" + leader.getNickname() + " 等 " + partySize + " 人围猎 " + npc.getName() + " ×" + partySize)
        ).withUnits(units);

        // ===== 自动推演 =====
        BattleEngine.LevelSuppression suppression = levelSuppression();
        int round = 0;
        while ("ACTIVE".equals(room.status()) && round < MAX_ROUNDS) {
            Map<String, MultiUnitBattleEngine.UnitAction> actions = new HashMap<>();
            for (BattleUnit unit : room.units()) {
                if (!unit.alive()) {
                    continue;
                }
                MultiUnitBattleEngine.UnitAction action = chooseAction(room, unit, skillsByUnit);
                if (action != null) {
                    actions.put(unit.unitId(), action);
                }
            }
            room = MultiUnitBattleEngine.resolveRound(room, actions, 30, aoePercent, suppression, List.of());
            round++;
        }

        // 回合上限后：若未决出胜负，按剩余总 HP 判胜
        boolean victory;
        if (room.winnerId() != null) {
            victory = room.winnerId().equals(playerId);
        } else {
            long allyHp = room.allies().stream().filter(BattleUnit::alive).mapToLong(u -> u.fighter().hp()).sum();
            long enemyHp = room.enemies().stream().filter(BattleUnit::alive).mapToLong(u -> u.fighter().hp()).sum();
            victory = allyHp > enemyHp;
        }

        // ===== 结算奖励 =====
        List<String> rewardMessages = new ArrayList<>();
        long exp = 0;
        long spiritStone = 0;
        long lendShare = 0;
        if (victory) {
            int rewardPercent = Math.max(1, gameConfigService.intValue("hunt.reward_multiplier_percent", 120));
            int lendPercent = Math.max(0, gameConfigService.intValue("puppet.lend_reward_percent", 30));
            long baseExp = Math.max(1, (long) npc.getRealmLevel() * 30L + realmBaseExp(npc.getRealm()));
            long baseStone = Math.max(1, (long) npc.getRealmLevel() * 24L + realmBaseStone(npc.getRealm()));
            exp = baseExp * rewardPercent / 100L;
            spiritStone = baseStone * rewardPercent / 100L;
            if (playerMapper.addRewardStats(playerId, exp, spiritStone) != 1) {
                throw new BusinessException("狩猎奖励发放失败");
            }
            rewardMessages.add("获得修为 " + exp + "、灵石 " + spiritStone);

            // 灵纹辅料（计入周上限）
            MaterialCapResult aux = materialCapService.tryGrantAuxiliary(playerId, 1);
            rewardMessages.addAll(aux.messages());
            RewardSummary auxiliaryReward = grantAuxiliaryReward(playerId, npcTemplateId, aux);
            rewardMessages.addAll(auxiliaryReward.messages());

            // 被借离线玩家分成
            if (borrowed != null && lendPercent > 0) {
                lendShare = spiritStone * lendPercent / 100L;
                if (lendShare > 0) {
                    playerMapper.addRewardStats(borrowed.getId(), 0L, lendShare);
                    rewardMessages.add(borrowed.getNickname() + " 作为援助获得灵石分成 " + lendShare);
                }
            }
        }

        incrementHuntUsed(playerId);
        int usedAfter = used + 1;

        return new HuntResultResponse(
                victory,
                room.roundNumber(),
                partySize,
                npc.getName(),
                exp,
                spiritStone,
                lendShare,
                borrowed == null ? null : borrowed.getNickname(),
                usedAfter,
                gameConfigService.intValue("hunt.daily_limit", 3),
                rewardMessages,
                room.battleLog());
    }

    private RewardSummary grantAuxiliaryReward(Long playerId, Long npcTemplateId, MaterialCapResult cap) {
        if (cap == null || cap.grantedCount() <= 0) {
            return new RewardSummary(0L, 0L, List.of(), List.of());
        }
        return auxiliaryMaterialRewardService.grantAuxiliaryMaterials(
                playerId,
                AUXILIARY_REWARD_SOURCE_TYPE,
                cap.weekKey() + ":" + npcTemplateId,
                AUXILIARY_REWARD_REASON,
                cap.grantedCount());
    }

    // ===== 行动选择（自动 AI，与离线应战同策略：选可用的最高伤害技；护持单位优先治疗血量最低队友） =====

    private MultiUnitBattleEngine.UnitAction chooseAction(
            BattleRoom room, BattleUnit unit, Map<String, List<PlayerSkillContext>> skillsByUnit) {
        BattleFighter fighter = unit.fighter();
        if (BattleUnit.CONTROLLER_NPC.equals(unit.controller())) {
            return new MultiUnitBattleEngine.UnitAction(
                    unit.unitId(), basicStrike(), 1, List.of(), "SINGLE_ENEMY", "BALANCED", null);
        }
        List<PlayerSkillContext> skills = skillsByUnit.getOrDefault(unit.unitId(), List.of());
        if (skills.isEmpty()) {
            return new MultiUnitBattleEngine.UnitAction(
                    unit.unitId(), basicStrike(), 1, List.of(), "SINGLE_ENEMY", "BALANCED", null);
        }
        // 护持：若有治疗技且队友血量 <40%，优先治疗血量最低的队友。
        PlayerSkillContext heal = skills.stream()
                .filter(c -> "SINGLE_ALLY".equals(normalizeScope(c.skill().getTargetScope())))
                .filter(c -> "SUPPORT".equals(c.skill().getType()) || (c.skill().getDamage() != null && c.skill().getDamage() < 0))
                .filter(c -> fighter.mp() >= Math.max(0, mpCost(c.skill())))
                .findFirst().orElse(null);
        if (heal != null) {
            BattleUnit wounded = room.allies().stream()
                    .filter(BattleUnit::alive)
                    .min(Comparator.comparingDouble(u -> (double) u.fighter().hp() / Math.max(1, u.fighter().maxHp())))
                    .orElse(unit);
            double woundedRatio = (double) wounded.fighter().hp() / Math.max(1, wounded.fighter().maxHp());
            if (woundedRatio < 0.4) {
                return new MultiUnitBattleEngine.UnitAction(
                        unit.unitId(), heal.skill(), heal.level(), heal.effects(), "SINGLE_ALLY", "BALANCED", wounded.unitId());
            }
        }
        // 否则选可用的最高伤害敌方技。
        PlayerSkillContext attack = skills.stream()
                .filter(c -> !"SINGLE_ALLY".equals(normalizeScope(c.skill().getTargetScope())))
                .filter(c -> !"SELF".equals(normalizeScope(c.skill().getTargetScope())))
                .filter(c -> fighter.mp() >= Math.max(0, mpCost(c.skill())))
                .max(Comparator.comparingInt(c -> c.skill().getDamage() == null ? 0 : c.skill().getDamage()))
                .orElse(null);
        if (attack == null) {
            // MP 不足时普攻
            return new MultiUnitBattleEngine.UnitAction(
                    unit.unitId(), basicStrike(), 1, List.of(), "SINGLE_ENEMY", "BALANCED", null);
        }
        BattleUnit target = room.enemies().stream()
                .filter(BattleUnit::alive)
                .min(Comparator.comparingInt(u -> u.fighter().hp()))
                .orElse(null);
        return new MultiUnitBattleEngine.UnitAction(
                unit.unitId(), attack.skill(), attack.level(), attack.effects(),
                normalizeScope(attack.skill().getTargetScope()), "BALANCED", target == null ? null : target.unitId());
    }

    private Skill basicStrike() {
        Skill skill = new Skill();
        skill.setId(-1L);
        skill.setCode("BASIC_STRIKE");
        skill.setName("普通攻击");
        skill.setType("ATTACK");
        skill.setElement("BEAST");
        skill.setDamage(0);
        skill.setMpCost(0);
        skill.setCooldown(0);
        skill.setTargetScope("SINGLE_ENEMY");
        return skill;
    }

    // ===== 技能加载 =====

    private List<PlayerSkillContext> loadEquippedSkills(Long playerId) {
        List<PlayerSkill> equipped = playerSkillMapper.selectList(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId)
                .eq(PlayerSkill::getEquipped, 1));
        if (equipped.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = equipped.stream().map(PlayerSkill::getSkillId).collect(Collectors.toSet());
        Map<Long, Skill> byId = skillMapper.selectBatchIds(ids).stream()
                .filter(s -> !"PASSIVE".equals(s.getType()))
                .collect(Collectors.toMap(Skill::getId, s -> s));
        List<PlayerSkillContext> contexts = new ArrayList<>();
        for (PlayerSkill ps : equipped) {
            Skill skill = byId.get(ps.getSkillId());
            if (skill != null) {
                contexts.add(new PlayerSkillContext(skill, Math.max(1, ps.getLevel()), skillEffects(skill)));
            }
        }
        return contexts;
    }

    private List<SkillEffect> skillEffects(Skill skill) {
        if (skill == null || skill.getId() == null) {
            return List.of();
        }
        return skillEffectMapper.selectList(new LambdaQueryWrapper<SkillEffect>()
                .eq(SkillEffect::getSkillId, skill.getId()));
    }

    /** 按技能 code 列表加载技能上下文（灵宠技能池用）。 */
    private List<PlayerSkillContext> loadSkillsByCode(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        List<Skill> skills = skillMapper.selectList(new LambdaQueryWrapper<Skill>()
                .in(Skill::getCode, codes)
                .eq(Skill::getEnabled, 1));
        List<PlayerSkillContext> contexts = new ArrayList<>();
        for (Skill skill : skills) {
            if (!"PASSIVE".equals(skill.getType())) {
                contexts.add(new PlayerSkillContext(skill, 1, skillEffects(skill)));
            }
        }
        return contexts;
    }

    // ===== 借用与次数 =====

    private Player resolveBorrowable(Long playerId, Long borrowedPlayerId) {
        if (borrowedPlayerId.equals(playerId)) {
            throw new BusinessException("不能借用自己作为援助");
        }
        Player borrowed = playerMapper.selectById(borrowedPlayerId);
        if (borrowed == null || (borrowed.getDeleted() != null && borrowed.getDeleted() != 0)) {
            throw new BusinessException("援助对象不存在");
        }
        return borrowed;
    }

    private int huntUsedToday(Long playerId) {
        String v = redisTemplate.opsForValue().get(huntCountKey(playerId));
        try {
            return v == null ? 0 : Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void incrementHuntUsed(Long playerId) {
        String key = huntCountKey(playerId);
        Long next = redisTemplate.opsForValue().increment(key);
        if (next != null && next == 1L) {
            // 首次设置当日过期（到当天结束）。
            long secondsToEndOfDay = Duration.between(LocalTime.now(), LocalTime.MAX).getSeconds() + 1;
            redisTemplate.expire(key, Duration.ofSeconds(Math.max(60, secondsToEndOfDay)));
        }
    }

    private String huntCountKey(Long playerId) {
        return "hunt:daily:" + LocalDate.now() + ":" + playerId;
    }

    // ===== 数值辅助 =====

    private int scale(int base, int percent) {
        return Math.max(1, Math.round(base * Math.max(1, percent) / 100.0f));
    }

    private int mpCost(Skill skill) {
        return skill.getMpCost() == null ? 0 : skill.getMpCost();
    }

    private String normalizeScope(String scope) {
        return scope == null || scope.isBlank() ? "SINGLE_ENEMY" : scope.trim().toUpperCase();
    }

    private long realmBaseExp(String realm) {
        return switch (realm == null ? "" : realm) {
            case "FOUNDATION" -> 120;
            case "GOLDEN_CORE" -> 300;
            case "NASCHANT_SOUL" -> 600;
            default -> 60;
        };
    }

    private long realmBaseStone(String realm) {
        return switch (realm == null ? "" : realm) {
            case "FOUNDATION" -> 90;
            case "GOLDEN_CORE" -> 220;
            case "NASCHANT_SOUL" -> 450;
            default -> 45;
        };
    }

    private BattleEngine.LevelSuppression levelSuppression() {
        int perLevel = gameConfigService.intValue("battle.level_suppression.per_level_percent", 6);
        int max = gameConfigService.intValue("battle.level_suppression.max_percent", 85);
        return new BattleEngine.LevelSuppression(perLevel, max, realmService.axis());
    }

    /** 与 BattleService.PlayerSkillContext 同形的本地技能上下文。 */
    record PlayerSkillContext(Skill skill, int level, List<SkillEffect> effects) {
    }
}
