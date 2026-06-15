package com.xiuxian.game.battle.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleUnit;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.PlayerSkill;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillEffect;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillEffectMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 同场共战房的自动推演器：给定我方/敌方单位与各玩家单位的可用技能，按 {@link MultiUnitBattleEngine}
 * 逐回合自动选招推演到结束。结伴狩猎（{@link HuntService}）与组队周本（raid）共用，避免重复实现
 * 行动选择 AI 与结算循环。
 *
 * <p>行动 AI（与离线应战同口径）：护持单位在队友血量 &lt;40% 时优先治疗血量最低者；否则选可用最高伤害
 * 敌方技，MP 不足则普攻。NPC 单位走纯攻防差普攻。</p>
 */
@Service
public class CoopBattleResolver {

    public static final int DEFAULT_MAX_ROUNDS = 30;

    private final PlayerSkillMapper playerSkillMapper;
    private final SkillMapper skillMapper;
    private final SkillEffectMapper skillEffectMapper;
    private final GameConfigService gameConfigService;
    private final com.xiuxian.game.realm.service.RealmService realmService;

    public CoopBattleResolver(
            PlayerSkillMapper playerSkillMapper,
            SkillMapper skillMapper,
            SkillEffectMapper skillEffectMapper,
            GameConfigService gameConfigService,
            com.xiuxian.game.realm.service.RealmService realmService
    ) {
        this.playerSkillMapper = playerSkillMapper;
        this.skillMapper = skillMapper;
        this.skillEffectMapper = skillEffectMapper;
        this.gameConfigService = gameConfigService;
        this.realmService = realmService;
    }

    /** 自动推演结果。 */
    public record CoopBattleResult(BattleRoom room, boolean allySideWon, int rounds) {
    }

    /**
     * 构造多单位房并自动推演到结束。
     *
     * @param roomId        房间 ID
     * @param leaderPlayerId 我方阵营归属玩家（winnerId 与之比对判定胜负）
     * @param sourceType    来源类型（HUNT / RAID）
     * @param sourceId      来源 ID
     * @param sourceName    展示名
     * @param allies        我方单位（fighter 已含职责/属性修正）
     * @param enemies       敌方单位
     * @param skillsByUnit  各玩家单位 unitId → 可用技能（NPC 单位无需提供）
     * @param maxRounds     回合上限
     * @param openingLog    开场日志
     */
    public CoopBattleResult resolve(
            String roomId,
            Long leaderPlayerId,
            String sourceType,
            String sourceId,
            String sourceName,
            List<BattleUnit> allies,
            List<BattleUnit> enemies,
            Map<String, List<PlayerSkillContext>> skillsByUnit,
            int maxRounds,
            String openingLog
    ) {
        List<BattleUnit> units = new ArrayList<>();
        units.addAll(allies);
        units.addAll(enemies);

        int aoePercent = Math.max(0, gameConfigService.intValue("battle.aoe_damage_percent", 60));
        BattleEngine.LevelSuppression suppression = levelSuppression();

        BattleRoom room = BattleRoom.singleUnit(
                roomId, 0, leaderPlayerId,
                enemies.isEmpty() ? null : enemies.get(0).npcTemplateId(),
                null, false, false, null, "", null, "",
                sourceType, sourceId, sourceName,
                "ACTIVE", 1, Instant.now().plusSeconds(30),
                allies.get(0).fighter(),
                enemies.isEmpty() ? allies.get(0).fighter() : enemies.get(0).fighter(),
                List.of(), Map.of(), Map.of(), null, null, null,
                List.of(openingLog)
        ).withUnits(units);

        int round = 0;
        int cap = maxRounds <= 0 ? DEFAULT_MAX_ROUNDS : maxRounds;
        while ("ACTIVE".equals(room.status()) && round < cap) {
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
        // 回合上限后：若未决出胜负，按剩余总 HP 判胜（HP 高的一方胜）
        boolean allyWon;
        if (room.winnerId() != null) {
            allyWon = room.winnerId().equals(leaderPlayerId);
        } else {
            long allyHp = room.allies().stream().filter(BattleUnit::alive).mapToLong(u -> u.fighter().hp()).sum();
            long enemyHp = room.enemies().stream().filter(BattleUnit::alive).mapToLong(u -> u.fighter().hp()).sum();
            allyWon = allyHp > enemyHp;
        }
        return new CoopBattleResult(room, allyWon, room.roundNumber() == null ? round : room.roundNumber());
    }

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
        PlayerSkillContext heal = skills.stream()
                .filter(c -> "SINGLE_ALLY".equals(scope(c.skill())))
                .filter(c -> "SUPPORT".equals(c.skill().getType())
                        || (c.skill().getDamage() != null && c.skill().getDamage() < 0))
                .filter(c -> fighter.mp() >= mpCost(c.skill()))
                .findFirst().orElse(null);
        if (heal != null) {
            BattleUnit wounded = room.allies().stream()
                    .filter(BattleUnit::alive)
                    .min(Comparator.comparingDouble(u -> ratio(u.fighter())))
                    .orElse(unit);
            if (ratio(wounded.fighter()) < 0.4) {
                return new MultiUnitBattleEngine.UnitAction(
                        unit.unitId(), heal.skill(), heal.level(), heal.effects(), "SINGLE_ALLY", "BALANCED", wounded.unitId());
            }
        }
        PlayerSkillContext attack = skills.stream()
                .filter(c -> !"SINGLE_ALLY".equals(scope(c.skill())) && !"SELF".equals(scope(c.skill())))
                .filter(c -> fighter.mp() >= mpCost(c.skill()))
                .max(Comparator.comparingInt(c -> c.skill().getDamage() == null ? 0 : c.skill().getDamage()))
                .orElse(null);
        if (attack == null) {
            return new MultiUnitBattleEngine.UnitAction(
                    unit.unitId(), basicStrike(), 1, List.of(), "SINGLE_ENEMY", "BALANCED", null);
        }
        BattleUnit target = room.enemies().stream()
                .filter(BattleUnit::alive)
                .min(Comparator.comparingInt(u -> u.fighter().hp()))
                .orElse(null);
        return new MultiUnitBattleEngine.UnitAction(
                unit.unitId(), attack.skill(), attack.level(), attack.effects(),
                scope(attack.skill()), "BALANCED", target == null ? null : target.unitId());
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

    /** 加载玩家已装配的非被动技能（含本命技能，equipped=1）。 */
    public List<PlayerSkillContext> loadEquippedSkills(Long playerId) {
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

    private double ratio(BattleFighter f) {
        return (double) f.hp() / Math.max(1, f.maxHp());
    }

    private int mpCost(Skill skill) {
        return Math.max(0, skill.getMpCost() == null ? 0 : skill.getMpCost());
    }

    private String scope(Skill skill) {
        String s = skill.getTargetScope();
        return s == null || s.isBlank() ? "SINGLE_ENEMY" : s.trim().toUpperCase();
    }

    private BattleEngine.LevelSuppression levelSuppression() {
        return new BattleEngine.LevelSuppression(
                gameConfigService.intValue("battle.level_suppression.per_level_percent", 6),
                gameConfigService.intValue("battle.level_suppression.max_percent", 85),
                realmService.axis());
    }

    /** 玩家单位的可用技能上下文。 */
    public record PlayerSkillContext(Skill skill, int level, List<SkillEffect> effects) {
    }
}
