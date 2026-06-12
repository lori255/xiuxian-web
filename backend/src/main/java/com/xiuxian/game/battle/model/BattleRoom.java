package com.xiuxian.game.battle.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 同场共战房。一期多单位引擎后，战斗单位统一存于 {@link #units}（≤6，我方/敌方各 ≤3）。
 *
 * <p><b>1v1 兼容</b>：派生访问器 {@link #player()} / {@link #npc()} 分别返回我方/敌方首个单位的
 * {@link BattleFighter}，使既有的 1v1 引擎与战报逻辑无需改动即可继续以「玩家 vs NPC」视角读写。
 * 所有现有入口经 {@link #singleUnit} 构造单单位房，行为完全不变。</p>
 *
 * <p>{@code schemaVersion=2} 标记多单位序列化格式；发版前强制结清全部存量 v1 房（运维清单），
 * 不做双格式解析（见 {@code BattleService.readRoom} 的 schemaVersion 守卫）。</p>
 */
public record BattleRoom(
        String roomId,
        Integer version,
        Long playerId,
        Long npcTemplateId,
        Long defenderPlayerId,
        Boolean pvp,
        Boolean defenderAuto,
        Long pendingPlayerSkillId,
        String pendingPlayerStance,
        Long pendingDefenderSkillId,
        String pendingDefenderStance,
        String sourceType,
        String sourceId,
        String sourceName,
        String status,
        Integer roundNumber,
        Instant turnDeadline,
        List<BattleUnit> units,
        Integer schemaVersion,
        List<BattleSupply> supplies,
        Map<String, Integer> playerCooldowns,
        Map<String, Integer> npcCooldowns,
        Long winnerId,
        BattleStats stats,
        BattleSummary summary,
        List<String> battleLog
) {
    public static final int SCHEMA_VERSION = 2;

    /** 我方首个单位的战斗属性（1v1 视角的「玩家」）。 */
    @JsonIgnore
    public BattleFighter player() {
        BattleUnit ally = firstAlly();
        return ally == null ? null : ally.fighter();
    }

    /** 敌方首个单位的战斗属性（1v1 视角的「NPC/对手」）。 */
    @JsonIgnore
    public BattleFighter npc() {
        BattleUnit enemy = firstEnemy();
        return enemy == null ? null : enemy.fighter();
    }

    @JsonIgnore
    public BattleUnit firstAlly() {
        return firstOnSide(BattleUnit.SIDE_ALLY);
    }

    @JsonIgnore
    public BattleUnit firstEnemy() {
        return firstOnSide(BattleUnit.SIDE_ENEMY);
    }

    private BattleUnit firstOnSide(String side) {
        if (units == null) {
            return null;
        }
        return units.stream().filter(unit -> side.equals(unit.side())).findFirst().orElse(null);
    }

    @JsonIgnore
    public List<BattleUnit> allies() {
        return unitsOnSide(BattleUnit.SIDE_ALLY);
    }

    @JsonIgnore
    public List<BattleUnit> enemies() {
        return unitsOnSide(BattleUnit.SIDE_ENEMY);
    }

    private List<BattleUnit> unitsOnSide(String side) {
        if (units == null) {
            return List.of();
        }
        return units.stream().filter(unit -> side.equals(unit.side())).toList();
    }

    /**
     * 以「玩家 vs 对手」单单位口径构造房间，参数顺序与一期前的旧构造器一致，便于既有调用点机械迁移。
     * 玩家 → ALLY[0]，对手 → ENEMY[0]。
     */
    public static BattleRoom singleUnit(
            String roomId,
            Integer version,
            Long playerId,
            Long npcTemplateId,
            Long defenderPlayerId,
            Boolean pvp,
            Boolean defenderAuto,
            Long pendingPlayerSkillId,
            String pendingPlayerStance,
            Long pendingDefenderSkillId,
            String pendingDefenderStance,
            String sourceType,
            String sourceId,
            String sourceName,
            String status,
            Integer roundNumber,
            Instant turnDeadline,
            BattleFighter player,
            BattleFighter npc,
            List<BattleSupply> supplies,
            Map<String, Integer> playerCooldowns,
            Map<String, Integer> npcCooldowns,
            Long winnerId,
            BattleStats stats,
            BattleSummary summary,
            List<String> battleLog
    ) {
        boolean allyIsPlayer = player == null || "PLAYER".equals(player.type());
        BattleUnit ally = new BattleUnit(
                BattleUnit.SIDE_ALLY + "-0", BattleUnit.SIDE_ALLY, 0,
                allyIsPlayer ? BattleUnit.CONTROLLER_PLAYER : BattleUnit.CONTROLLER_NPC,
                playerId, allyIsPlayer ? null : npcTemplateId, player);
        String enemyController;
        Long enemyPlayerId;
        Long enemyNpcId;
        if (Boolean.TRUE.equals(pvp)) {
            enemyController = Boolean.TRUE.equals(defenderAuto) ? BattleUnit.CONTROLLER_PUPPET : BattleUnit.CONTROLLER_PLAYER;
            enemyPlayerId = defenderPlayerId;
            enemyNpcId = null;
        } else {
            enemyController = BattleUnit.CONTROLLER_NPC;
            enemyPlayerId = null;
            enemyNpcId = npcTemplateId;
        }
        BattleUnit enemy = new BattleUnit(
                BattleUnit.SIDE_ENEMY + "-0", BattleUnit.SIDE_ENEMY, 0,
                enemyController, enemyPlayerId, enemyNpcId, npc);
        List<BattleUnit> units = new ArrayList<>(2);
        units.add(ally);
        units.add(enemy);
        return new BattleRoom(
                roomId, version, playerId, npcTemplateId, defenderPlayerId, pvp, defenderAuto,
                pendingPlayerSkillId, pendingPlayerStance, pendingDefenderSkillId, pendingDefenderStance,
                sourceType, sourceId, sourceName, status, roundNumber, turnDeadline,
                units, SCHEMA_VERSION, supplies, playerCooldowns, npcCooldowns, winnerId, stats, summary, battleLog
        );
    }

    /** 复制并替换我方/敌方首个单位的战斗属性（1v1 引擎结算后重建房间用）。 */
    public BattleRoom withFighters(BattleFighter nextPlayer, BattleFighter nextNpc) {
        List<BattleUnit> nextUnits = new ArrayList<>(units == null ? List.of() : units);
        for (int i = 0; i < nextUnits.size(); i++) {
            BattleUnit unit = nextUnits.get(i);
            if (unit.isAlly() && unit.slotIndex() == 0 && nextPlayer != null) {
                nextUnits.set(i, unit.withFighter(nextPlayer));
            } else if (unit.isEnemy() && unit.slotIndex() == 0 && nextNpc != null) {
                nextUnits.set(i, unit.withFighter(nextNpc));
            }
        }
        return withUnits(nextUnits);
    }

    public BattleRoom withUnits(List<BattleUnit> nextUnits) {
        return new BattleRoom(
                roomId, version, playerId, npcTemplateId, defenderPlayerId, pvp, defenderAuto,
                pendingPlayerSkillId, pendingPlayerStance, pendingDefenderSkillId, pendingDefenderStance,
                sourceType, sourceId, sourceName, status, roundNumber, turnDeadline,
                nextUnits, schemaVersion, supplies, playerCooldowns, npcCooldowns, winnerId, stats, summary, battleLog
        );
    }
}
