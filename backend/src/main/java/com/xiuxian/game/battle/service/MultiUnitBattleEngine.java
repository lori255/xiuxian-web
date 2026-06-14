package com.xiuxian.game.battle.service;

import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleUnit;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillEffect;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 多单位同场战斗引擎。把 1~3 vs 1~3 的一回合按固定交错序结算：
 * ALLY[0]→ENEMY[0]→ALLY[1]→ENEMY[1]→ALLY[2]→ENEMY[2]，死亡单位跳过；
 * 单体技目标已死时自动重定向到对面首个存活单位；回合末统一 tickBuffs + 持续效果结算；
 * 整侧全灭则结束。
 *
 * <p>复用 {@link BattleEngine} 的单位对单位原语（{@code applySkill}/{@code tickStatuses}/
 * {@code applyStanceAfterAction}），不重写伤害公式，保证与 1v1 数值一致。1v1 路径仍走
 * {@link BattleEngine#resolveRound}（Strategy A），本引擎只服务多单位房（结伴狩猎/周本/论剑）。</p>
 */
final class MultiUnitBattleEngine {

    private MultiUnitBattleEngine() {
    }

    /** 一个单位本回合提交/代打的动作。targetUnitId 为空表示按作用域取默认目标。 */
    record UnitAction(
            String unitId,
            Skill skill,
            int level,
            List<SkillEffect> effects,
            String targetScope,
            String stance,
            String targetUnitId
    ) {
    }

    /**
     * 结算一整回合。
     *
     * @param room          当前多单位房（status=ACTIVE）
     * @param actionsByUnit 每个存活单位的动作（unitId → UnitAction）；缺省的单位本回合不出手
     * @param roundSeconds  下一回合截止时长
     * @param aoePercent    群体技数值百分比（battle.aoe_damage_percent）
     * @param suppression   等级压制配置
     * @param elementMods   天象元素增伤
     */
    static BattleRoom resolveRound(
            BattleRoom room,
            Map<String, UnitAction> actionsByUnit,
            long roundSeconds,
            int aoePercent,
            BattleEngine.LevelSuppression suppression,
            List<BattleEngine.ElementDamageModifier> elementMods
    ) {
        List<String> logs = new ArrayList<>(room.battleLog());
        int round = room.roundNumber() == null ? 1 : room.roundNumber();

        // 工作副本：unitId → 当前 fighter；保留单位元信息用于重建。
        Map<String, BattleUnit> unitMeta = new LinkedHashMap<>();
        Map<String, BattleFighter> fighters = new LinkedHashMap<>();
        for (BattleUnit unit : room.units()) {
            unitMeta.put(unit.unitId(), unit);
            fighters.put(unit.unitId(), unit.fighter());
        }

        // 固定交错行动序：ALLY[i] 与 ENEMY[i] 交替，i=0..max。
        for (String actorId : interleaveOrder(room)) {
            BattleFighter actor = fighters.get(actorId);
            if (actor == null || actor.hp() <= 0) {
                continue; // 死亡/不存在跳过
            }
            UnitAction action = actionsByUnit.get(actorId);
            if (action == null || action.skill() == null) {
                continue; // 本回合未出手
            }
            if (actor.hasBuff("STUN")) {
                logs.add("第 " + round + " 回合：" + actor.name() + " 被眩晕压制，未能出手");
                continue;
            }
            if (actor.hasBuff("SILENCE")) {
                logs.add("第 " + round + " 回合：" + actor.name() + " 被封禁压制，未能施展技能");
                continue;
            }
            BattleUnit actorUnit = unitMeta.get(actorId);
            String stance = BattleEngine.normalizeStance(action.stance());
            String scope = normalizeScope(action.targetScope());
            boolean allyScope = "SELF".equals(scope) || "SINGLE_ALLY".equals(scope) || "ALL_ALLY".equals(scope);
            List<String> targetIds = resolveTargets(room, fighters, actorUnit, action);
            if (targetIds.isEmpty()) {
                continue;
            }
            boolean aoe = targetIds.size() > 1;
            int mpChargedThisAction = 0;
            for (int t = 0; t < targetIds.size(); t++) {
                String targetId = targetIds.get(t);
                BattleFighter target = fighters.get(targetId);
                if (target == null || target.hp() <= 0) {
                    continue;
                }
                int level = action.level();
                if (allyScope && !targetId.equals(actorId)) {
                    // 护持类（治疗/护盾/HOT）施于队友：构造「施法者战斗身份 + 目标当前血量/灵力/buff」的代理单位，
                    // 在其自身上结算护持增益（数值按施法者属性正确缩放），再把结果折回目标本体身份。
                    BattleFighter proxy = new BattleFighter(
                            target.id(), target.name(), target.type(), target.refId(),
                            actor.spiritRoot(), actor.realm(), actor.realmLevel(),
                            target.hp(), target.maxHp(), target.mp(), target.maxMp(),
                            actor.attack(), actor.defense(), target.buffs());
                    BattleEngine.RoundResult cast = BattleEngine.applySkill(
                            proxy, proxy, action.skill(), action.effects(), stance, level, suppression, elementMods);
                    BattleFighter benefited = cast.attacker();
                    // 折回目标本体属性（攻防/灵根/境界用目标自己的），保留护持带来的 HP/MP/buffs 变化。
                    BattleFighter healedTarget = new BattleFighter(
                            target.id(), target.name(), target.type(), target.refId(),
                            target.spiritRoot(), target.realm(), target.realmLevel(),
                            Math.min(target.maxHp(), benefited.hp()), target.maxHp(),
                            Math.min(target.maxMp(), benefited.mp()), target.maxMp(),
                            target.attack(), target.defense(), benefited.buffs());
                    if (mpChargedThisAction == 0) {
                        actor = actor.withHpMp(actor.hp(), Math.max(0, actor.mp() - Math.max(0, cast.mpCost())));
                        mpChargedThisAction = Math.max(1, cast.mpCost());
                    }
                    fighters.put(targetId, healedTarget);
                    if (t == 0) {
                        logs.add("第 " + round + " 回合：" + actor.name() + " 使用 " + action.skill().getName()
                                + (aoe ? "（群体护持）" : "") + "，" + cast.message());
                    }
                    continue;
                }
                BattleEngine.RoundResult result = BattleEngine.applySkill(
                        actor, target, action.skill(), action.effects(), stance, level, suppression, elementMods);
                BattleFighter resolvedActor = result.attacker();
                BattleFighter resolvedTarget = result.defender();
                if (aoe) {
                    resolvedTarget = scaleAoeEffect(target, resolvedTarget, aoePercent);
                }
                // MP 仅在该单位本动作首次扣除（applySkill 每次都扣，群体下只取第一次）。
                if (mpChargedThisAction == 0) {
                    actor = resolvedActor;
                    mpChargedThisAction = Math.max(1, result.mpCost());
                }
                // 群体技后续目标不再更新 actor（避免按目标数重复扣 MP / 重复消耗 CHARGED）。
                fighters.put(targetId, resolvedTarget);
                if (t == 0) {
                    logs.add("第 " + round + " 回合：" + actor.name() + " 使用 " + action.skill().getName()
                            + (aoe ? "（群体）" : "") + "，" + result.message());
                }
            }
            // 姿态在出手后施加（仅对玩家单位，与 1v1 一致）。
            if (BattleUnit.CONTROLLER_PLAYER.equals(actorUnit.controller())
                    || BattleUnit.CONTROLLER_PUPPET.equals(actorUnit.controller())) {
                actor = BattleEngine.applyStanceAfterAction(actor, stance);
            }
            fighters.put(actorId, actor);
        }

        // 回合末：持续效果结算 + tickBuffs。
        boolean finished = false;
        for (Map.Entry<String, BattleFighter> entry : new LinkedHashMap<>(fighters).entrySet()) {
            BattleFighter f = entry.getValue();
            if (f.hp() <= 0) {
                continue;
            }
            BattleEngine.StatusTick tick = BattleEngine.tickStatuses(f);
            BattleFighter next = tick.fighter();
            if (tick.damage() > 0) {
                logs.add("第 " + round + " 回合：" + f.name() + " 受持续影响，损失 " + tick.damage() + " 点体力");
            }
            if (tick.healing() > 0) {
                logs.add("第 " + round + " 回合：" + f.name() + " 气机回流，恢复 " + tick.healing() + " 点体力");
            }
            entry.setValue(next);
            fighters.put(entry.getKey(), next);
        }

        // 重建 units（保留元信息，更新 fighter）。
        List<BattleUnit> nextUnits = new ArrayList<>(room.units().size());
        for (BattleUnit unit : room.units()) {
            BattleFighter f = fighters.get(unit.unitId());
            nextUnits.add(unit.withFighter(f));
        }

        boolean alliesAlive = nextUnits.stream().anyMatch(u -> u.isAlly() && u.alive());
        boolean enemiesAlive = nextUnits.stream().anyMatch(u -> u.isEnemy() && u.alive());
        finished = !alliesAlive || !enemiesAlive;

        if (finished) {
            // 判胜：我方存活则胜，双方都不存活则按谁先灭团判（当前逻辑下同回合双灭视为我方胜）
            Long winnerId = alliesAlive ? room.playerId() : null;
            logs.add(alliesAlive ? "战斗结束：我方获胜" : "战斗结束：我方落败");
            return rebuild(room, nextUnits, "FINISHED", round, Instant.now(), winnerId, logs);
        }
        // tick 后的 units 再做一次 buff 回合衰减。
        List<BattleUnit> tickedUnits = new ArrayList<>(nextUnits.size());
        for (BattleUnit unit : nextUnits) {
            tickedUnits.add(unit.alive() ? unit.withFighter(unit.fighter().tickBuffs()) : unit);
        }
        return rebuild(room, tickedUnits, "ACTIVE", round + 1, Instant.now().plusSeconds(roundSeconds), null, logs);
    }

    private static String normalizeScope(String scope) {
        return scope == null || scope.isBlank() ? "SINGLE_ENEMY" : scope.trim().toUpperCase();
    }

    private static List<String> interleaveOrder(BattleRoom room) {
        List<BattleUnit> allies = room.allies();
        List<BattleUnit> enemies = room.enemies();
        int max = Math.max(allies.size(), enemies.size());
        List<String> order = new ArrayList<>();
        for (int i = 0; i < max; i++) {
            if (i < allies.size()) {
                order.add(allies.get(i).unitId());
            }
            if (i < enemies.size()) {
                order.add(enemies.get(i).unitId());
            }
        }
        return order;
    }

    /** 按作用域解析目标 unitId 列表（含死亡重定向）。 */
    private static List<String> resolveTargets(
            BattleRoom room, Map<String, BattleFighter> fighters, BattleUnit actor, UnitAction action) {
        String scope = action.targetScope() == null || action.targetScope().isBlank()
                ? "SINGLE_ENEMY" : action.targetScope().trim().toUpperCase();
        List<BattleUnit> allies = actor.isAlly() ? room.allies() : room.enemies();
        List<BattleUnit> foes = actor.isAlly() ? room.enemies() : room.allies();
        return switch (scope) {
            case "SELF" -> List.of(actor.unitId());
            case "ALL_ENEMY" -> livingIds(foes, fighters);
            case "ALL_ALLY" -> livingIds(allies, fighters);
            case "SINGLE_ALLY" -> {
                String chosen = chooseSingle(action.targetUnitId(), allies, fighters, actor.unitId());
                yield chosen == null ? List.of() : List.of(chosen);
            }
            default -> { // SINGLE_ENEMY
                String chosen = chooseSingle(action.targetUnitId(), foes, fighters, null);
                yield chosen == null ? List.of() : List.of(chosen);
            }
        };
    }

    private static List<String> livingIds(List<BattleUnit> units, Map<String, BattleFighter> fighters) {
        List<String> ids = new ArrayList<>();
        for (BattleUnit u : units) {
            BattleFighter f = fighters.get(u.unitId());
            if (f != null && f.hp() > 0) {
                ids.add(u.unitId());
            }
        }
        return ids;
    }

    /** 单体目标：优先用指定 targetUnitId（若仍存活），否则取该侧首个存活；fallbackSelf 用于 SINGLE_ALLY 缺省自身。 */
    private static String chooseSingle(String targetUnitId, List<BattleUnit> side, Map<String, BattleFighter> fighters, String fallbackSelf) {
        if (targetUnitId != null && !targetUnitId.isBlank()) {
            BattleFighter f = fighters.get(targetUnitId);
            if (f != null && f.hp() > 0) {
                boolean onSide = side.stream().anyMatch(u -> u.unitId().equals(targetUnitId));
                if (onSide) {
                    return targetUnitId;
                }
            }
        }
        if (fallbackSelf != null) {
            BattleFighter self = fighters.get(fallbackSelf);
            if (self != null && self.hp() > 0) {
                return fallbackSelf;
            }
        }
        // 重定向到该侧首个存活单位
        for (BattleUnit u : side) {
            BattleFighter f = fighters.get(u.unitId());
            if (f != null && f.hp() > 0) {
                return u.unitId();
            }
        }
        return null;
    }

    /** 群体效果二次缩放：把单体结算造成的净伤害/治疗按 aoePercent 折算。 */
    private static BattleFighter scaleAoeEffect(BattleFighter before, BattleFighter after, int aoePercent) {
        int hpDelta = after.hp() - before.hp();
        if (hpDelta == 0) {
            return after;
        }
        int scaledDelta = Math.round(hpDelta * Math.max(0, aoePercent) / 100.0f);
        // 至少 1 点（与单体 Math.max(1, damage) 一致的非零保证）
        if (hpDelta < 0 && scaledDelta == 0) {
            scaledDelta = -1;
        }
        int nextHp = Math.max(0, Math.min(before.maxHp(), before.hp() + scaledDelta));
        return after.withHpMp(nextHp, after.mp());
    }

    private static BattleRoom rebuild(BattleRoom room, List<BattleUnit> units, String status, int roundNumber, Instant deadline, Long winnerId, List<String> logs) {
        int nextVersion = (room.version() == null ? 0 : room.version()) + 1;
        return new BattleRoom(
                room.roomId(), nextVersion, room.playerId(), room.npcTemplateId(), room.defenderPlayerId(),
                room.pvp(), room.defenderAuto(), null, "", null, "",
                room.sourceType(), room.sourceId(), room.sourceName(), status, roundNumber, deadline,
                units, BattleRoom.SCHEMA_VERSION, room.supplies(), room.playerCooldowns(), room.npcCooldowns(),
                winnerId, room.stats(), null, logs);
    }
}
