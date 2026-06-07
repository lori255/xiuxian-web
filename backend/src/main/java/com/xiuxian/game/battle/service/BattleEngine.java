package com.xiuxian.game.battle.service;

import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleStats;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.service.SpiritRootProfile;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class BattleEngine {

    private BattleEngine() {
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
        List<String> logs = new ArrayList<>(room.battleLog());
        BattleFighter player = room.player();
        BattleFighter npc = room.npc();
        BattleStats stats = BattleStats.from(room.stats());
        String normalizedStance = normalizeStance(stance);
        String normalizedDefenderStance = normalizeStance(defenderStance);
        if (Boolean.TRUE.equals(room.pvp()) && !playerTimeout) {
            npc = applyIncomingStanceBeforeAction(npc, normalizedDefenderStance);
        }
        if (playerTimeout) {
            logs.add("第 " + room.roundNumber() + " 回合：" + player.name() + " 犹豫过久，错失出手机会");
        } else {
            RoundResult playerResult = applySkill(player, npc, playerSkill.skill(), normalizedStance, playerSkill.level(), suppression);
            player = playerResult.attacker();
            npc = playerResult.defender();
            stats = stats.recordPlayerAction(playerResult.damage(), playerResult.healing(), playerResult.mpCost(), room.roundNumber());
            player = applyStanceAfterAction(player, normalizedStance);
            logs.add("第 " + room.roundNumber() + " 回合：" + player.name() + " 使用 " + playerSkill.skill().getName() + "，" + stanceLabel(normalizedStance) + "，" + playerResult.message());
        }

        if (npc.hp() > 0 && npcSkill != null) {
            String npcActionStance = Boolean.TRUE.equals(room.pvp()) ? normalizedDefenderStance : "BALANCED";
            RoundResult npcResult = applySkill(npc, player, npcSkill, npcActionStance, Math.max(1, npcSkillLevel), suppression);
            npc = npcResult.attacker();
            player = npcResult.defender();
            stats = stats.recordNpcAction(npcResult.damage());
            if (Boolean.TRUE.equals(room.pvp())) {
                npc = applyStanceAfterAction(npc, normalizedDefenderStance);
            }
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

        if (player.hp() <= 0 || npc.hp() <= 0) {
            Long winnerId = player.hp() > 0 ? room.playerId() : (npc.hp() > 0 && Boolean.TRUE.equals(room.pvp()) ? room.defenderPlayerId() : null);
            logs.add(winnerId != null ? "战斗结束：" + (winnerId.equals(room.playerId()) ? player.name() : npc.name()) + " 获胜" : "战斗结束：" + player.name() + " 战败");
            return new BattleRoom(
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
        return new BattleRoom(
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

    private static RoundResult applySkill(BattleFighter attacker, BattleFighter defender, Skill skill, String stance, int level, LevelSuppression suppression) {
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
        damage = applyIncomingStanceModifier(defender, damage);
        ElementalAffinity.Result elemental = ElementalAffinity.adjust(skill.getElement(), defender.realm(), defender.type(), damage);
        damage = applyAffinity(elemental.damage(), affinity);
        prefix.append(elemental.prefix());
        prefix.append(affinity.prefix());
        SuppressionResult suppressionResult = suppression.adjust(attacker, defender, damage);
        damage = suppressionResult.damage();
        prefix.append(suppressionResult.prefix());
        BattleFighter nextDefender = defender.withHpMp(Math.max(0, defender.hp() - damage), defender.mp());
        return new RoundResult(nextAttacker, nextDefender, damage, 0, mpCost, prefix + "造成 " + damage + " 点影响");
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
        int bonusPercent = defender.buffMagnitude("SHIELD").orElse(0);
        return Math.max(1, Math.round(12 * (1.0f + Math.max(0, bonusPercent) / 100.0f)));
    }

    private static int applyAffinity(int value, RootAffinity affinity) {
        if (!affinity.active() || value <= 0) {
            return value;
        }
        return Math.max(1, Math.round(value * (1.0f + affinity.percent() / 100.0f)));
    }

    private static BattleFighter applyStanceAfterAction(BattleFighter player, String stance) {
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

    record PlayerSkillAction(Skill skill, int level) {
    }

    // 等级压制：以「境界序号*9 + 层数」为综合战斗等级，按双方等级差对最终伤害做乘算。
    // 高打低增伤、低打高减伤，差距越大越夸张，使跨等级作战变得困难。perLevelPercent/maxPercent 为 0 时不生效。
    record LevelSuppression(int perLevelPercent, int maxPercent) {
        static final LevelSuppression NONE = new LevelSuppression(0, 0);

        boolean active() {
            return perLevelPercent > 0 && maxPercent > 0;
        }

        SuppressionResult adjust(BattleFighter attacker, BattleFighter defender, int damage) {
            if (!active() || damage <= 0) {
                return new SuppressionResult(Math.max(1, damage), "");
            }
            int diff = combatLevel(attacker) - combatLevel(defender);
            if (diff == 0) {
                return new SuppressionResult(damage, "");
            }
            int rawPercent = diff * perLevelPercent;
            int boundedPercent = Math.max(-maxPercent, Math.min(maxPercent, rawPercent));
            int adjusted = Math.max(1, Math.round(damage * (1.0f + boundedPercent / 100.0f)));
            String prefix = diff > 0 ? "等级压制，" : "境界差距，";
            return new SuppressionResult(adjusted, prefix);
        }
    }

    private static int combatLevel(BattleFighter fighter) {
        int realmIndex = switch (fighter.realm() == null ? "" : fighter.realm()) {
            case "QI_REFINING" -> 0;
            case "FOUNDATION" -> 1;
            case "GOLDEN_CORE" -> 2;
            case "NASCHANT_SOUL" -> 3;
            default -> 0;
        };
        int realmLevel = fighter.realmLevel() == null ? 1 : Math.max(1, fighter.realmLevel());
        return realmIndex * 9 + realmLevel;
    }

    record SuppressionResult(int damage, String prefix) {
    }

    private record RootAffinity(int percent, String prefix) {
        boolean active() {
            return percent > 0;
        }

        static RootAffinity none() {
            return new RootAffinity(0, "");
        }
    }

    private record RoundResult(BattleFighter attacker, BattleFighter defender, int damage, int healing, int mpCost, String message) {
    }
}
