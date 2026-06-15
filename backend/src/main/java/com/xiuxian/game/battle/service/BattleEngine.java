package com.xiuxian.game.battle.service;

import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleStats;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillEffect;
import com.xiuxian.game.player.service.SpiritRootProfile;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

final class BattleEngine {

    private static final int ROOT_OUTGOING_DAMAGE_PERCENT = 65;
    // 连控衰减：每次成功控制叠加 25 点压力（上限 100），按 effectRolls 直接从命中率扣减。
    // 放缓曲线（25 而非 50）使第二次控制仍保留约 75% 命中，避免"控一次后第二次直接失效"，
    // 需连控 4 次才达到免疫阈值，符合 V91"只做连控衰减"而非"控一次即免疫"的设计意图。
    private static final int CONTROL_PRESSURE_PER_CONTROL = 25;
    private static final int MAX_CONTROL_PRESSURE = 100;
    private static final int CONTROL_PRESSURE_ROUNDS = 2;
    private static final Map<String, SkillEffectHandler> EFFECT_HANDLERS = effectHandlers();

    private BattleEngine() {
    }

    private static Map<String, SkillEffectHandler> effectHandlers() {
        Map<String, SkillEffectHandler> handlers = new HashMap<>();
        handlers.put("DAMAGE", context -> damageEffect(context.attacker(), context.defender(), context.skill(), context.value(), context.stance(), context.affinity(), context.suppression(), context.elementDamageModifiers()));
        handlers.put("HEAL", context -> healEffect(context.attacker(), context.defender(), context.value(), context.affinity()));
        handlers.put("SHIELD", context -> shieldEffect(context.attacker(), context.defender(), context.value(), context.duration(), context.affinity()));
        handlers.put("CONTROL", context -> controlEffect(context.attacker(), context.defender(), context.effect(), context.duration(), context.prefix()));
        handlers.put("DOT", context -> statusEffect(context.attacker(), context.defender(), statusCode(context.effect(), "DOT"), context.value(), context.duration(), context.prefix() + "持续伤害"));
        handlers.put("HOT", context -> selfStatusEffect(context.attacker(), context.defender(), statusCode(context.effect(), "HOT"), context.value(), context.duration(), "持续治疗"));
        handlers.put("STAT_REDUCE", context -> statusEffect(context.attacker(), context.defender(), reducedStatCode(context.effect()), context.value(), context.duration(), context.prefix() + statName(context.effect().getStatKey()) + "削弱"));
        handlers.put("MP_RESTORE", context -> mpRestoreEffect(context.attacker(), context.defender(), context.value()));
        handlers.put("SHIELD_BREAK", context -> shieldBreakEffect(context.attacker(), context.defender(), context.value(), context.prefix()));
        return Map.copyOf(handlers);
    }

    static BattleRoom resolveRound(BattleRoom room, PlayerSkillAction playerSkill, Skill npcSkill, String stance, boolean playerTimeout, long roundSeconds) {
        return resolveRound(room, playerSkill, npcSkill, 1, stance, playerTimeout, roundSeconds);
    }

    static BattleRoom resolveRound(BattleRoom room, PlayerSkillAction playerSkill, Skill npcSkill, int npcSkillLevel, String stance, boolean playerTimeout, long roundSeconds) {
        return resolveRound(room, playerSkill, npcSkill, npcSkillLevel, stance, "BALANCED", playerTimeout, roundSeconds);
    }

    static BattleRoom resolveRound(BattleRoom room, PlayerSkillAction playerSkill, Skill npcSkill, int npcSkillLevel, String stance, String defenderStance, boolean playerTimeout, long roundSeconds) {
        return resolveRound(room, playerSkill, npcSkill, npcSkillLevel, stance, defenderStance, playerTimeout, roundSeconds, LevelSuppression.NONE);
    }

    static BattleRoom resolveRound(BattleRoom room, PlayerSkillAction playerSkill, Skill npcSkill, int npcSkillLevel, String stance, String defenderStance, boolean playerTimeout, long roundSeconds, LevelSuppression suppression) {
        return resolveRound(room, playerSkill, npcSkill, List.of(), npcSkillLevel, stance, defenderStance, playerTimeout, roundSeconds, suppression);
    }

    static BattleRoom resolveRound(BattleRoom room, PlayerSkillAction playerSkill, Skill npcSkill, int npcSkillLevel, String stance, String defenderStance, boolean playerTimeout, long roundSeconds, LevelSuppression suppression, List<ElementDamageModifier> elementDamageModifiers) {
        return resolveRound(room, playerSkill, npcSkill, List.of(), npcSkillLevel, stance, defenderStance, playerTimeout, roundSeconds, suppression, elementDamageModifiers);
    }

    static BattleRoom resolveRound(BattleRoom room, PlayerSkillAction playerSkill, Skill npcSkill, List<SkillEffect> npcEffects, int npcSkillLevel, String stance, String defenderStance, boolean playerTimeout, long roundSeconds, LevelSuppression suppression) {
        return resolveRound(room, playerSkill, npcSkill, npcEffects, npcSkillLevel, stance, defenderStance, playerTimeout, roundSeconds, suppression, List.of());
    }

    static BattleRoom resolveRound(BattleRoom room, PlayerSkillAction playerSkill, Skill npcSkill, List<SkillEffect> npcEffects, int npcSkillLevel, String stance, String defenderStance, boolean playerTimeout, long roundSeconds, LevelSuppression suppression, List<ElementDamageModifier> elementDamageModifiers) {
        List<String> logs = new ArrayList<>(room.battleLog());
        BattleFighter player = room.player();
        BattleFighter npc = room.npc();
        BattleStats stats = BattleStats.from(room.stats());
        List<ElementDamageModifier> activeElementDamageModifiers = activeElementDamageModifiers(elementDamageModifiers);
        String normalizedStance = normalizeStance(stance);
        String normalizedDefenderStance = normalizeStance(defenderStance);
        if (Boolean.TRUE.equals(room.pvp()) && !playerTimeout) {
            npc = applyIncomingStanceBeforeAction(npc, normalizedDefenderStance);
        }
        boolean playerUsedSkill = false;
        if (playerTimeout) {
            logs.add("第 " + room.roundNumber() + " 回合：" + player.name() + " 犹豫过久，错失出手机会");
        } else if (player.hasBuff("STUN")) {
            logs.add("第 " + room.roundNumber() + " 回合：" + player.name() + " 被眩晕压制，未能出手");
        } else if (player.hasBuff("SILENCE")) {
            logs.add("第 " + room.roundNumber() + " 回合：" + player.name() + " 被封禁压制，未能施展技能");
        } else {
            RoundResult playerResult = applySkill(player, npc, playerSkill.skill(), playerSkill.effects(), normalizedStance, playerSkill.level(), suppression, activeElementDamageModifiers);
            player = playerResult.attacker();
            npc = playerResult.defender();
            stats = stats.recordPlayerAction(playerResult.damage(), playerResult.healing(), playerResult.mpCost(), room.roundNumber());
            player = applyStanceAfterAction(player, normalizedStance);
            playerUsedSkill = true;
            logs.add("第 " + room.roundNumber() + " 回合：" + player.name() + " 使用 " + playerSkill.skill().getName() + "，" + stanceLabel(normalizedStance) + "，" + playerResult.message());
        }

        boolean npcUsedSkill = false;
        if (npc.hp() > 0 && npc.hasBuff("STUN")) {
            logs.add("第 " + room.roundNumber() + " 回合：" + npc.name() + " 被眩晕压制，未能出手");
        } else if (npc.hp() > 0 && npc.hasBuff("SILENCE")) {
            logs.add("第 " + room.roundNumber() + " 回合：" + npc.name() + " 被封禁压制，未能施展技能");
        } else if (npc.hp() > 0 && npcSkill != null) {
            String npcActionStance = Boolean.TRUE.equals(room.pvp()) ? normalizedDefenderStance : "BALANCED";
            RoundResult npcResult = applySkill(npc, player, npcSkill, npcEffects, npcActionStance, Math.max(1, npcSkillLevel), suppression, activeElementDamageModifiers);
            npc = npcResult.attacker();
            player = npcResult.defender();
            npcUsedSkill = true;
            stats = stats.recordNpcAction(npcResult.damage());
            if (Boolean.TRUE.equals(room.pvp())) {
                npc = applyStanceAfterAction(npc, normalizedDefenderStance);
            }
            logs.add("第 " + room.roundNumber() + " 回合：" + npc.name() + " 使用 " + npcSkill.getName() + "，" + npcResult.message());
        } else if (npc.hp() > 0) {
            logs.add("第 " + room.roundNumber() + " 回合：" + npc.name() + " 灵力不足，未能出手");
        }

        StatusTickResult statusTick = applyRoundEndStatuses(player, npc, room.roundNumber());
        player = statusTick.player();
        npc = statusTick.npc();
        if (statusTick.npcDamage() > 0 || statusTick.playerHealing() > 0) {
            stats = stats.recordPlayerAction(statusTick.npcDamage(), statusTick.playerHealing(), 0, room.roundNumber());
        }
        if (statusTick.playerDamage() > 0) {
            stats = stats.recordNpcAction(statusTick.playerDamage());
        }
        logs.addAll(statusTick.logs());

        Map<String, Integer> playerCooldowns = tickCooldowns(room.playerCooldowns());
        if (playerUsedSkill) {
            int playerCooldown = cooldownRemainingAfterUse(playerSkill.skill());
            if (playerCooldown > 0) {
                playerCooldowns.put(String.valueOf(playerSkill.skill().getId()), playerCooldown);
            }
        }
        Map<String, Integer> npcCooldowns = tickCooldowns(room.npcCooldowns());
        if (npcUsedSkill) {
            int npcCooldown = cooldownRemainingAfterUse(npcSkill);
            if (npcCooldown > 0) {
                npcCooldowns.put(String.valueOf(npcSkill.getId()), npcCooldown);
            }
        }

        if (player.hp() <= 0 || npc.hp() <= 0) {
            // 决定胜者：敌方死亡则玩家赢（即使玩家同时归零，击杀者优先）；否则玩家败。
            Long winnerId = npc.hp() <= 0 ? room.playerId()
                : (player.hp() > 0 && Boolean.TRUE.equals(room.pvp()) ? room.defenderPlayerId() : null);
            logs.add(winnerId != null ? "战斗结束：" + (winnerId.equals(room.playerId()) ? player.name() : npc.name()) + " 获胜" : "战斗结束：" + player.name() + " 战败");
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
                    Instant.now(),
                    player,
                    npc,
                    room.supplies(),
                    playerCooldowns,
                    npcCooldowns,
                    winnerId,
                    stats,
                    null,
                    logs
            );
        }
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
                "ACTIVE",
                room.roundNumber() + 1,
                Instant.now().plusSeconds(roundSeconds),
                player.tickBuffs(),
                npc.tickBuffs(),
                room.supplies(),
                playerCooldowns,
                npcCooldowns,
                null,
                stats,
                null,
                logs
        );
    }

    static String normalizeStance(String stance) {
        if (stance == null || stance.isBlank()) {
            return "BALANCED";
        }
        return switch (stance) {
            case "ATTACK", "DEFENSE", "CHARGE" -> stance;
            default -> "BALANCED";
        };
    }

    private static int roomVersion(BattleRoom room) {
        return room.version() == null ? 0 : room.version();
    }

    static RoundResult applySkill(BattleFighter attacker, BattleFighter defender, Skill skill, List<SkillEffect> effects, String stance, int level, LevelSuppression suppression, List<ElementDamageModifier> elementDamageModifiers) {
        List<SkillEffect> activeEffects = activeEffects(effects);
        if (!activeEffects.isEmpty()) {
            return applyConfiguredSkill(attacker, defender, skill, activeEffects, stance, level, suppression, elementDamageModifiers);
        }
        return applyLegacySkill(attacker, defender, skill, stance, level, suppression, elementDamageModifiers);
    }

    private static RoundResult applyConfiguredSkill(BattleFighter attacker, BattleFighter defender, Skill skill, List<SkillEffect> effects, String stance, int level, LevelSuppression suppression, List<ElementDamageModifier> elementDamageModifiers) {
        RootAffinity affinity = rootAffinity(attacker, skill);
        int mpCost = adjustedMpCost(skill, affinity);
        BattleFighter nextAttacker = attacker.withHpMp(attacker.hp(), Math.max(0, attacker.mp() - mpCost));
        BattleFighter nextDefender = defender;
        int totalDamage = 0;
        int totalHealing = 0;
        List<String> messages = new ArrayList<>();
        for (SkillEffect effect : effects) {
            if (!effectRolls(effect, nextAttacker, nextDefender, suppression)) {
                continue;
            }
            EffectResult result = applyEffect(nextAttacker, nextDefender, skill, effect, stance, level, affinity, suppression, elementDamageModifiers);
            nextAttacker = result.attacker();
            nextDefender = result.defender();
            totalDamage += result.damage();
            totalHealing += result.healing();
            if (!result.message().isBlank()) {
                messages.add(result.message());
            }
            if (nextDefender.hp() <= 0) {
                break;
            }
        }
        if (messages.isEmpty()) {
            messages.add("灵机流转，却未形成有效影响");
        }
        return new RoundResult(nextAttacker, nextDefender, totalDamage, totalHealing, mpCost, String.join("，", messages));
    }

    private static EffectResult applyEffect(BattleFighter attacker, BattleFighter defender, Skill skill, SkillEffect effect, String stance, int level, RootAffinity affinity, LevelSuppression suppression, List<ElementDamageModifier> elementDamageModifiers) {
        String type = normalize(effect.getEffectType());
        int value = effectValue(effect, level);
        int duration = effectDuration(effect, level);
        EffectAdjustment adjustment = suppressibleEnemyEffect(effect, type)
                ? suppression.adjustEffect(attacker, defender, value, duration)
                : new EffectAdjustment(value, duration, "");
        SkillEffectHandler handler = EFFECT_HANDLERS.get(type);
        if (handler == null) {
            return new EffectResult(attacker, defender, 0, 0, "");
        }
        return handler.apply(new SkillEffectContext(attacker, defender, skill, effect, stance, level, affinity, suppression, elementDamageModifiers, adjustment.value(), adjustment.duration(), adjustment.prefix()));
    }

    private static RoundResult applyLegacySkill(BattleFighter attacker, BattleFighter defender, Skill skill, String stance, int level, LevelSuppression suppression, List<ElementDamageModifier> elementDamageModifiers) {
        RootAffinity affinity = rootAffinity(attacker, skill);
        int mpCost = adjustedMpCost(skill, affinity);
        int nextMp = Math.max(0, attacker.mp() - mpCost);
        if ("SUPPORT".equals(skill.getType()) || skill.getDamage() < 0) {
            int heal = applyAffinity(SkillGrowth.activeValue(skill.getDamage(), level), affinity);
            BattleFighter nextAttacker = attacker.withHpMp(Math.min(attacker.maxHp(), attacker.hp() + heal), nextMp);
            return new RoundResult(nextAttacker, defender, 0, heal, mpCost, affinity.prefix() + "恢复 " + heal + " 点体力");
        }
        if ("DEFENSE".equals(skill.getType())) {
            int shieldRounds = SkillGrowth.shieldRounds(level);
            BattleFighter nextAttacker = attacker.withHpMp(attacker.hp(), nextMp)
                    .withBuff("SHIELD", shieldRounds, affinity.active() ? affinity.percent() : null);
            return new RoundResult(nextAttacker, defender, 0, 0, mpCost, affinity.prefix() + "进入护身状态，持续 " + shieldRounds + " 回合");
        }
        int shieldReduction = shieldReduction(defender);
        int skillDamage = SkillGrowth.activeValue(Math.max(0, skill.getDamage()), level);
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
        DamageModifier rootModifier = applyRootOutgoingModifier(attacker, damage);
        damage = rootModifier.damage();
        prefix.append(rootModifier.prefix());
        damage = applyIncomingStanceModifier(defender, damage);
        ElementalAffinity.Result elemental = ElementalAffinity.adjust(skill.getElement(), defender.realm(), defender.type(), damage);
        damage = applyAffinity(elemental.damage(), affinity);
        prefix.append(elemental.prefix());
        prefix.append(affinity.prefix());
        ElementDamageResult elementDamageResult = applyElementDamageModifiers(skill, damage, elementDamageModifiers);
        damage = elementDamageResult.damage();
        prefix.append(elementDamageResult.prefix());
        SuppressionResult suppressionResult = suppression.adjust(attacker, defender, damage);
        damage = suppressionResult.damage();
        prefix.append(suppressionResult.prefix());
        BattleFighter nextDefender = defender.withHpMp(Math.max(0, defender.hp() - damage), defender.mp());
        return new RoundResult(nextAttacker, nextDefender, damage, 0, mpCost, prefix + "造成 " + damage + " 点影响");
    }

    private static EffectResult damageEffect(BattleFighter attacker, BattleFighter defender, Skill skill, int skillDamage, String stance, RootAffinity affinity, LevelSuppression suppression, List<ElementDamageModifier> elementDamageModifiers) {
        int shieldReduction = shieldReduction(defender);
        int damage = Math.max(1, effectiveAttack(attacker) + Math.max(0, skillDamage) - effectiveDefense(defender) - shieldReduction);
        StringBuilder prefix = new StringBuilder();
        BattleFighter nextAttacker = attacker;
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
        DamageModifier rootModifier = applyRootOutgoingModifier(attacker, damage);
        damage = rootModifier.damage();
        prefix.append(rootModifier.prefix());
        damage = applyIncomingStanceModifier(defender, damage);
        ElementalAffinity.Result elemental = ElementalAffinity.adjust(skill.getElement(), defender.realm(), defender.type(), damage);
        damage = applyAffinity(elemental.damage(), affinity);
        prefix.append(elemental.prefix());
        prefix.append(affinity.prefix());
        ElementDamageResult elementDamageResult = applyElementDamageModifiers(skill, damage, elementDamageModifiers);
        damage = elementDamageResult.damage();
        prefix.append(elementDamageResult.prefix());
        SuppressionResult suppressionResult = suppression.adjust(attacker, defender, damage);
        damage = suppressionResult.damage();
        prefix.append(suppressionResult.prefix());
        BattleFighter nextDefender = defender.withHpMp(Math.max(0, defender.hp() - damage), defender.mp());
        return new EffectResult(nextAttacker, nextDefender, damage, 0, prefix + "造成 " + damage + " 点影响");
    }

    private static EffectResult healEffect(BattleFighter attacker, BattleFighter defender, int value, RootAffinity affinity) {
        int heal = applyAffinity(Math.max(0, value), affinity);
        BattleFighter nextAttacker = attacker.withHpMp(Math.min(attacker.maxHp(), attacker.hp() + heal), attacker.mp());
        return new EffectResult(nextAttacker, defender, 0, heal, affinity.prefix() + "恢复 " + heal + " 点体力");
    }

    private static EffectResult shieldEffect(BattleFighter attacker, BattleFighter defender, int value, int duration, RootAffinity affinity) {
        int shieldValue = applyAffinity(Math.max(12, value), affinity);
        BattleFighter nextAttacker = attacker.withBuff("SHIELD", duration, shieldValue);
        return new EffectResult(nextAttacker, defender, 0, 0, affinity.prefix() + "进入护身状态，减伤 " + shieldValue + "，持续 " + duration + " 回合");
    }

    private static EffectResult controlEffect(BattleFighter attacker, BattleFighter defender, SkillEffect effect, int duration, String prefix) {
        String control = switch (normalize(effect.getStatKey())) {
            case "ROOT" -> "ROOT";
            case "SILENCE" -> "SILENCE";
            default -> "STUN";
        };
        BattleFighter nextDefender = addControlPressure(defender.withBuff(control, duration), duration);
        return new EffectResult(attacker, nextDefender, 0, 0, prefix + controlName(control) + " " + duration + " 回合");
    }

    private static EffectResult statusEffect(BattleFighter attacker, BattleFighter defender, String code, int value, int duration, String label) {
        BattleFighter nextDefender = defender.withBuff(code, duration, Math.max(0, value));
        return new EffectResult(attacker, nextDefender, 0, 0, label + " " + Math.max(0, value) + "，持续 " + duration + " 回合");
    }

    private static EffectResult selfStatusEffect(BattleFighter attacker, BattleFighter defender, String code, int value, int duration, String label) {
        BattleFighter nextAttacker = attacker.withBuff(code, duration, Math.max(0, value));
        return new EffectResult(nextAttacker, defender, 0, 0, label + " " + Math.max(0, value) + "，持续 " + duration + " 回合");
    }

    private static EffectResult mpRestoreEffect(BattleFighter attacker, BattleFighter defender, int value) {
        int restored = Math.max(0, value);
        BattleFighter nextAttacker = attacker.withHpMp(attacker.hp(), Math.min(attacker.maxMp(), attacker.mp() + restored));
        return new EffectResult(nextAttacker, defender, 0, 0, "回灵 " + restored + " 点");
    }

    private static EffectResult shieldBreakEffect(BattleFighter attacker, BattleFighter defender, int value, String prefix) {
        if (!defender.hasBuff("SHIELD")) {
            return new EffectResult(attacker, defender, 0, 0, "");
        }
        int remainingShield = shieldReduction(defender) - Math.max(0, value);
        BattleFighter nextDefender = remainingShield <= 0
                ? defender.withoutBuff("SHIELD")
                : defender.withBuff("SHIELD", 1, remainingShield);
        return new EffectResult(attacker, nextDefender, 0, 0, prefix + "破开护身 " + Math.max(0, value) + " 点");
    }

    private static RootAffinity rootAffinity(BattleFighter attacker, Skill skill) {
        if (!"PLAYER".equals(attacker.type()) || skill == null) {
            return RootAffinity.none();
        }
        String element = skill.getElement() == null ? "" : skill.getElement().trim().toUpperCase();
        if (element.isBlank()) {
            return RootAffinity.none();
        }
        if (attacker.spiritRoot() == null || attacker.spiritRoot().isBlank()) {
            return RootAffinity.none();
        }
        SpiritRootProfile root = SpiritRootProfile.of(attacker.spiritRoot());
        if (root.affinityElements().stream().noneMatch(element::equals)) {
            return RootAffinity.none();
        }
        return new RootAffinity(Math.max(0, root.elementDamagePercent()), "灵根亲和，");
    }

    private static int adjustedMpCost(Skill skill, RootAffinity affinity) {
        int base = Math.max(0, skill.getMpCost() == null ? 0 : skill.getMpCost());
        if (!affinity.active() || !"WATER".equalsIgnoreCase(skill.getElement())) {
            return base;
        }
        return Math.max(0, Math.round(base * 0.95f));
    }

    private static int shieldReduction(BattleFighter defender) {
        if (!defender.hasBuff("SHIELD")) {
            return 0;
        }
        int magnitude = defender.buffMagnitude("SHIELD").orElse(0);
        if (magnitude >= 12) {
            return magnitude;
        }
        return Math.max(1, Math.round(12 * (1.0f + Math.max(0, magnitude) / 100.0f)));
    }

    private static int applyAffinity(int value, RootAffinity affinity) {
        if (!affinity.active() || value <= 0) {
            return value;
        }
        return Math.max(1, Math.round(value * (1.0f + affinity.percent() / 100.0f)));
    }

    private static ElementDamageResult applyElementDamageModifiers(Skill skill, int damage, List<ElementDamageModifier> modifiers) {
        if (damage <= 0 || modifiers == null || modifiers.isEmpty()) {
            return new ElementDamageResult(Math.max(1, damage), "");
        }
        String skillElement = normalize(skill == null ? null : skill.getElement());
        if (skillElement.isBlank()) {
            return new ElementDamageResult(damage, "");
        }
        int percent = modifiers.stream()
                .filter(modifier -> normalize(modifier.element()).equals(skillElement))
                .mapToInt(ElementDamageModifier::percent)
                .sum();
        if (percent == 0) {
            return new ElementDamageResult(damage, "");
        }
        int adjusted = Math.max(1, Math.round(damage * (1.0f + percent / 100.0f)));
        return new ElementDamageResult(adjusted, "天象灵潮，");
    }

    private static List<ElementDamageModifier> activeElementDamageModifiers(List<ElementDamageModifier> modifiers) {
        if (modifiers == null || modifiers.isEmpty()) {
            return List.of();
        }
        return modifiers.stream()
                .filter(modifier -> !normalize(modifier.element()).isBlank())
                .filter(modifier -> modifier.percent() != 0)
                .toList();
    }

    private static DamageModifier applyRootOutgoingModifier(BattleFighter attacker, int damage) {
        if (!attacker.hasBuff("ROOT")) {
            return new DamageModifier(damage, "");
        }
        return new DamageModifier(Math.max(1, Math.round(damage * ROOT_OUTGOING_DAMAGE_PERCENT / 100.0f)), "定身牵制，");
    }

    private static BattleFighter addControlPressure(BattleFighter defender, int duration) {
        int current = defender.buffMagnitude("CONTROL_PRESSURE").orElse(0);
        int added = Math.max(CONTROL_PRESSURE_PER_CONTROL, CONTROL_PRESSURE_PER_CONTROL * Math.max(1, duration));
        int nextPressure = Math.min(MAX_CONTROL_PRESSURE, current + added);
        return defender.withBuff("CONTROL_PRESSURE", Math.max(CONTROL_PRESSURE_ROUNDS, duration + 1), nextPressure);
    }

    static BattleFighter applyStanceAfterAction(BattleFighter player, String stance) {
        return switch (stance) {
            case "ATTACK" -> player.withBuff("STANCE_ATTACK");
            case "DEFENSE" -> player.withBuff("STANCE_DEFENSE");
            case "CHARGE" -> player.withBuff("STANCE_CHARGE").withBuff("CHARGED", 2);
            default -> player;
        };
    }

    private static BattleFighter applyIncomingStanceBeforeAction(BattleFighter fighter, String stance) {
        return switch (stance) {
            case "ATTACK" -> fighter.withBuff("STANCE_ATTACK");
            case "DEFENSE" -> fighter.withBuff("STANCE_DEFENSE");
            case "CHARGE" -> fighter.withBuff("STANCE_CHARGE");
            default -> fighter;
        };
    }

    private static int applyIncomingStanceModifier(BattleFighter defender, int damage) {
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

    private static String stanceLabel(String stance) {
        return switch (stance) {
            case "ATTACK" -> "攻势";
            case "DEFENSE" -> "守势";
            case "CHARGE" -> "蓄势";
            default -> "平衡";
        };
    }

    private static int cooldownRemainingAfterUse(Skill skill) {
        return Math.max(0, (skill.getCooldown() == null ? 0 : skill.getCooldown()) - 1);
    }

    private static Map<String, Integer> tickCooldowns(Map<String, Integer> current) {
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

    private static List<SkillEffect> activeEffects(List<SkillEffect> effects) {
        if (effects == null || effects.isEmpty()) {
            return List.of();
        }
        return effects.stream()
                .filter(effect -> "ACTIVE".equals(normalize(effect.getScope())))
                .filter(effect -> !Integer.valueOf(0).equals(effect.getEnabled()))
                .sorted(Comparator.comparingInt(effect -> effect.getPriority() == null ? 0 : effect.getPriority()))
                .toList();
    }

    private static boolean effectRolls(SkillEffect effect, BattleFighter attacker, BattleFighter defender, LevelSuppression suppression) {
        int chance = effect.getChancePercent() == null ? 100 : Math.max(0, Math.min(100, effect.getChancePercent()));
        if ("CONTROL".equals(normalize(effect.getEffectType())) && targetsEnemy(effect)) {
            chance = suppression.adjustEffectChance(attacker, defender, chance);
            chance = Math.max(0, chance - defender.buffMagnitude("CONTROL_PRESSURE").orElse(0));
        }
        return chance >= 100 || ThreadLocalRandom.current().nextInt(100) < chance;
    }

    private static int effectValue(SkillEffect effect, int level) {
        int base = effect.getBaseValue() == null ? 0 : effect.getBaseValue();
        int perLevel = effect.getValuePerLevel() == null ? 0 : effect.getValuePerLevel();
        int value = base + perLevel * Math.max(0, level - 1);
        int percent = (effect.getPercentValue() == null ? 0 : effect.getPercentValue())
                + (effect.getPercentPerLevel() == null ? 0 : effect.getPercentPerLevel()) * Math.max(0, level - 1);
        if (percent != 0) {
            value = Math.round(value * (1.0f + percent / 100.0f));
        }
        return Math.max(0, value);
    }

    private static int effectDuration(SkillEffect effect, int level) {
        int base = effect.getDurationRounds() == null ? 1 : effect.getDurationRounds();
        int perLevel = effect.getDurationPerLevel() == null ? 0 : effect.getDurationPerLevel();
        return Math.max(1, base + perLevel * Math.max(0, level - 1));
    }

    private static boolean suppressibleEnemyEffect(SkillEffect effect, String type) {
        if (!targetsEnemy(effect)) {
            return false;
        }
        return switch (type) {
            case "CONTROL", "DOT", "STAT_REDUCE", "SHIELD_BREAK" -> true;
            default -> false;
        };
    }

    private static boolean targetsEnemy(SkillEffect effect) {
        String target = normalize(effect.getTarget());
        return target.isBlank() || "ENEMY".equals(target);
    }

    private static int effectiveAttack(BattleFighter fighter) {
        return Math.max(1, fighter.attack() - fighter.buffMagnitude("REDUCE_ATTACK").orElse(0));
    }

    private static int effectiveDefense(BattleFighter fighter) {
        return Math.max(0, fighter.defense() - fighter.buffMagnitude("REDUCE_DEFENSE").orElse(0));
    }

    private static String statusCode(SkillEffect effect, String fallback) {
        String key = normalize(effect.getStatKey());
        if (key.isBlank()) {
            return fallback;
        }
        if ("DOT".equals(fallback) || "HOT".equals(fallback)) {
            return fallback + "_" + key;
        }
        return key;
    }

    private static String reducedStatCode(SkillEffect effect) {
        String key = normalize(effect.getStatKey());
        return key.isBlank() ? "REDUCE_ATTACK" : "REDUCE_" + key;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private static String controlName(String control) {
        return switch (control) {
            case "ROOT" -> "定身";
            case "SILENCE" -> "封禁";
            default -> "眩晕";
        };
    }

    private static String statName(String statKey) {
        return switch (normalize(statKey)) {
            case "ATTACK" -> "攻击";
            case "DEFENSE" -> "防御";
            case "MP" -> "灵力";
            default -> "属性";
        };
    }

    private static StatusTickResult applyRoundEndStatuses(BattleFighter player, BattleFighter npc, int round) {
        List<String> logs = new ArrayList<>();
        StatusTick playerTick = tickStatuses(player);
        StatusTick npcTick = tickStatuses(npc);
        BattleFighter nextPlayer = playerTick.fighter();
        BattleFighter nextNpc = npcTick.fighter();
        if (playerTick.damage() > 0) {
            logs.add("第 " + round + " 回合：" + player.name() + " 受持续影响，损失 " + playerTick.damage() + " 点体力");
        }
        if (playerTick.healing() > 0) {
            logs.add("第 " + round + " 回合：" + player.name() + " 气机回流，恢复 " + playerTick.healing() + " 点体力");
        }
        if (npcTick.damage() > 0) {
            logs.add("第 " + round + " 回合：" + npc.name() + " 受持续影响，损失 " + npcTick.damage() + " 点体力");
        }
        if (npcTick.healing() > 0) {
            logs.add("第 " + round + " 回合：" + npc.name() + " 气机回流，恢复 " + npcTick.healing() + " 点体力");
        }
        return new StatusTickResult(
                nextPlayer,
                nextNpc,
                logs,
                playerTick.damage(),
                playerTick.healing(),
                npcTick.damage(),
                npcTick.healing()
        );
    }

    static StatusTick tickStatuses(BattleFighter fighter) {
        int damage = 0;
        int healing = 0;
        for (String buff : fighter.buffs()) {
            if (buff.startsWith("DOT_")) {
                damage += buffMagnitude(buff);
            }
            if (buff.startsWith("HOT_")) {
                healing += buffMagnitude(buff);
            }
        }
        BattleFighter next = fighter.withHpMp(
                Math.min(fighter.maxHp(), Math.max(0, fighter.hp() - damage) + healing),
                fighter.mp()
        );
        return new StatusTick(next, damage, healing);
    }

    private static int buffMagnitude(String buff) {
        String[] parts = buff.split(":", 3);
        if (parts.length < 3) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(parts[2]));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    record PlayerSkillAction(Skill skill, int level, List<SkillEffect> effects) {
        PlayerSkillAction(Skill skill, int level) {
            this(skill, level, List.of());
        }
    }

    private record EffectResult(BattleFighter attacker, BattleFighter defender, int damage, int healing, String message) {
    }

    record StatusTick(BattleFighter fighter, int damage, int healing) {
    }

    private record StatusTickResult(
            BattleFighter player,
            BattleFighter npc,
            List<String> logs,
            int playerDamage,
            int playerHealing,
            int npcDamage,
            int npcHealing
    ) {
    }

    // 等级压制：以「境界序号*9 + 层数」为综合战斗等级，按双方等级差对最终伤害做乘算。
    // 高打低增伤、低打高减伤，差距越大越夸张，使跨等级作战变得困难。perLevelPercent/maxPercent 为 0 时不生效。
    record LevelSuppression(int perLevelPercent, int maxPercent, com.xiuxian.game.realm.model.RealmAxis axis) {
        static final LevelSuppression NONE = new LevelSuppression(0, 0);

        /** 2 参兼容构造：未显式传境界轴时用 4 境界默认轴（与旧硬编码 switch 逐位一致）。 */
        LevelSuppression(int perLevelPercent, int maxPercent) {
            this(perLevelPercent, maxPercent, com.xiuxian.game.realm.model.RealmAxis.legacyFourRealm());
        }

        boolean active() {
            return perLevelPercent > 0 && maxPercent > 0;
        }

        SuppressionResult adjust(BattleFighter attacker, BattleFighter defender, int damage) {
            if (!active() || damage <= 0) {
                return new SuppressionResult(Math.max(1, damage), "");
            }
            int boundedPercent = boundedPercent(attacker, defender);
            if (boundedPercent == 0) {
                return new SuppressionResult(damage, "");
            }
            int adjusted = Math.max(1, Math.round(damage * (1.0f + boundedPercent / 100.0f)));
            String prefix = boundedPercent > 0 ? "等级压制，" : "境界差距，";
            return new SuppressionResult(adjusted, prefix);
        }

        EffectAdjustment adjustEffect(BattleFighter attacker, BattleFighter defender, int value, int duration) {
            if (!active()) {
                return new EffectAdjustment(Math.max(0, value), Math.max(1, duration), "");
            }
            int boundedPercent = boundedPercent(attacker, defender);
            if (boundedPercent == 0) {
                return new EffectAdjustment(Math.max(0, value), Math.max(1, duration), "");
            }
            int adjustedValue = value <= 0
                    ? 0
                    : Math.max(1, Math.round(value * (1.0f + boundedPercent / 100.0f)));
            int adjustedDuration = Math.max(1, duration);
            if (boundedPercent < 0 && duration > 1) {
                int durationPenalty = Math.max(1, Math.abs(boundedPercent) / 35);
                adjustedDuration = Math.max(1, duration - durationPenalty);
            }
            String prefix = boundedPercent > 0 ? "等级压制，" : "境界差距，";
            return new EffectAdjustment(adjustedValue, adjustedDuration, prefix);
        }

        int adjustEffectChance(BattleFighter attacker, BattleFighter defender, int chance) {
            if (!active() || chance <= 0) {
                return Math.max(0, chance);
            }
            int boundedPercent = boundedPercent(attacker, defender);
            if (boundedPercent == 0) {
                return Math.min(100, chance);
            }
            return Math.max(1, Math.min(100, Math.round(chance * (1.0f + boundedPercent / 100.0f))));
        }

        private int boundedPercent(BattleFighter attacker, BattleFighter defender) {
            int diff = combatLevel(attacker) - combatLevel(defender);
            if (diff == 0) {
                return 0;
            }
            int rawPercent = diff * perLevelPercent;
            return Math.max(-maxPercent, Math.min(maxPercent, rawPercent));
        }

        /** 战斗等级 = 境界轴序号 × 每境界层数 + 子层级（轴来自 RealmService，取代写死的 switch/×9）。 */
        private int combatLevel(BattleFighter fighter) {
            return axis.combatLevel(fighter.realm(), fighter.realmLevel());
        }
    }


    record SuppressionResult(int damage, String prefix) {
    }

    record EffectAdjustment(int value, int duration, String prefix) {
    }

    private record DamageModifier(int damage, String prefix) {
    }

    record ElementDamageModifier(String element, int percent) {
    }

    private record ElementDamageResult(int damage, String prefix) {
    }

    private record SkillEffectContext(
            BattleFighter attacker,
            BattleFighter defender,
            Skill skill,
            SkillEffect effect,
            String stance,
            int level,
            RootAffinity affinity,
            LevelSuppression suppression,
            List<ElementDamageModifier> elementDamageModifiers,
            int value,
            int duration,
            String prefix
    ) {
    }

    @FunctionalInterface
    private interface SkillEffectHandler {
        EffectResult apply(SkillEffectContext context);
    }

    private record RootAffinity(int percent, String prefix) {
        boolean active() {
            return percent > 0;
        }

        static RootAffinity none() {
            return new RootAffinity(0, "");
        }
    }

    record RoundResult(BattleFighter attacker, BattleFighter defender, int damage, int healing, int mpCost, String message) {
    }
}
