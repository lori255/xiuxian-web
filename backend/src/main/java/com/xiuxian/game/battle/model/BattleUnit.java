package com.xiuxian.game.battle.model;

/**
 * 同场共战房中的一个战斗单位。是 {@link BattleFighter}（纯战斗属性）之上的一层薄封装，
 * 附加「站位、阵营、控制者、来源」等房间级元信息。
 *
 * <p>一期多单位引擎引入：房间持有 {@code List<BattleUnit>}（≤6，我方/敌方各 ≤3）。
 * 1v1 即 ALLY×1 + ENEMY×1，所有现有入口通过 {@link BattleRoom#singleUnit} 构造单单位房，行为不变。</p>
 *
 * <p>战斗状态（hp/mp/buffs/控制压力/姿态）全部内聚在 {@link #fighter}：控制压力是 buff
 * {@code CONTROL_PRESSURE}，存活 = {@code fighter.hp() > 0}，姿态由 buff {@code STANCE_*} 表达。
 * 不另起平行状态容器，避免与既有引擎原语重复。</p>
 *
 * @param unitId        房间内唯一编号（如 "ALLY-0" / "ENEMY-1"）
 * @param side          阵营：ALLY / ENEMY
 * @param slotIndex     0..2，决定固定交错行动序
 * @param controller    控制者：PLAYER（在线真人）/ PUPPET（玩家快照 AI）/ NPC
 * @param playerId      PLAYER/PUPPET 时的玩家 ID
 * @param npcTemplateId NPC 时的模板 ID
 * @param fighter       该单位的战斗属性快照与实时状态
 */
public record BattleUnit(
        String unitId,
        String side,
        int slotIndex,
        String controller,
        Long playerId,
        Long npcTemplateId,
        BattleFighter fighter
) {
    public static final String SIDE_ALLY = "ALLY";
    public static final String SIDE_ENEMY = "ENEMY";
    public static final String CONTROLLER_PLAYER = "PLAYER";
    public static final String CONTROLLER_PUPPET = "PUPPET";
    public static final String CONTROLLER_NPC = "NPC";

    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isAlly() {
        return SIDE_ALLY.equals(side);
    }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isEnemy() {
        return SIDE_ENEMY.equals(side);
    }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean alive() {
        return fighter != null && fighter.hp() > 0;
    }

    public BattleUnit withFighter(BattleFighter nextFighter) {
        return new BattleUnit(unitId, side, slotIndex, controller, playerId, npcTemplateId, nextFighter);
    }

    /** 以玩家身份构造我方/敌方单位（在线真人或离线傀儡快照）。 */
    public static BattleUnit ofPlayer(String side, int slotIndex, String controller, Long playerId, BattleFighter fighter) {
        return new BattleUnit(side + "-" + slotIndex, side, slotIndex, controller, playerId, null, fighter);
    }

    /** 以 NPC 身份构造敌方单位。 */
    public static BattleUnit ofNpc(String side, int slotIndex, Long npcTemplateId, BattleFighter fighter) {
        return new BattleUnit(side + "-" + slotIndex, side, slotIndex, CONTROLLER_NPC, null, npcTemplateId, fighter);
    }
}
