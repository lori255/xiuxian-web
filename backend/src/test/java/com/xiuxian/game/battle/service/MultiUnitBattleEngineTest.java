package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleUnit;
import com.xiuxian.game.player.entity.Skill;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * 多单位引擎核心行为：交错行动序、单体目标重定向、群体技 AOE 折算、整侧全灭判定、护持治疗队友。
 */
class MultiUnitBattleEngineTest {

    private BattleFighter fighter(String id, int hp, int attack) {
        return new BattleFighter(id, id, "PLAYER", 1L, "FIRE", "QI_REFINING", 1,
                hp, 200, 100, 100, attack, 5, List.of());
    }

    private BattleFighter npc(String id, int hp, int attack) {
        return new BattleFighter(id, id, "NPC", 1L, "FIRE", "QI_REFINING", 1,
                hp, 200, 100, 100, attack, 5, List.of());
    }

    private Skill attackSkill() {
        Skill s = new Skill();
        s.setId(1L);
        s.setCode("ATK");
        s.setName("斩击");
        s.setType("ATTACK");
        s.setElement("METAL");
        s.setDamage(20);
        s.setMpCost(5);
        s.setCooldown(0);
        return s;
    }

    private Skill healSkill() {
        Skill s = new Skill();
        s.setId(2L);
        s.setCode("HEAL");
        s.setName("回春");
        s.setType("SUPPORT");
        s.setElement("WOOD");
        s.setDamage(-40);
        s.setMpCost(5);
        s.setCooldown(0);
        return s;
    }

    private BattleRoom room(List<BattleUnit> units) {
        return BattleRoom.singleUnit(
                "room-mu", 0, 1L, 3001L, null, false, false,
                null, "", null, "", "HUNT", null, "结伴狩猎",
                "ACTIVE", 1, Instant.now().plusSeconds(30),
                units.get(0).fighter(), units.get(units.size() - 1).fighter(),
                List.of(), Map.of(), Map.of(), null, null, null, List.of("战斗开始")
        ).withUnits(units);
    }

    private MultiUnitBattleEngine.UnitAction attack(String unitId, String targetUnitId) {
        return new MultiUnitBattleEngine.UnitAction(unitId, attackSkill(), 1, List.of(), "SINGLE_ENEMY", "BALANCED", targetUnitId);
    }

    private BattleRoom resolve(BattleRoom room, Map<String, MultiUnitBattleEngine.UnitAction> actions) {
        return MultiUnitBattleEngine.resolveRound(room, actions, 30, 60, BattleEngine.LevelSuppression.NONE, List.of());
    }

    @Test
    void twoVsTwoInterleavesAndDealsDamage() {
        List<BattleUnit> units = List.of(
                BattleUnit.ofPlayer("ALLY", 0, BattleUnit.CONTROLLER_PLAYER, 1L, fighter("a0", 200, 100)),
                BattleUnit.ofPlayer("ALLY", 1, BattleUnit.CONTROLLER_PUPPET, 2L, fighter("a1", 200, 100)),
                BattleUnit.ofNpc("ENEMY", 0, 3001L, npc("e0", 200, 30)),
                BattleUnit.ofNpc("ENEMY", 1, 3002L, npc("e1", 200, 30)));
        BattleRoom next = resolve(room(units), Map.of(
                "ALLY-0", attack("ALLY-0", "ENEMY-0"),
                "ALLY-1", attack("ALLY-1", "ENEMY-1"),
                "ENEMY-0", attack("ENEMY-0", "ALLY-0"),
                "ENEMY-1", attack("ENEMY-1", "ALLY-1")));

        assertThat(next.status()).isEqualTo("ACTIVE");
        assertThat(next.roundNumber()).isEqualTo(2);
        // 两个敌人各被一个我方单位击中 → 受伤
        assertThat(next.enemies().get(0).fighter().hp()).isLessThan(200);
        assertThat(next.enemies().get(1).fighter().hp()).isLessThan(200);
    }

    @Test
    void singleTargetRedirectsWhenTargetAlreadyDead() {
        List<BattleUnit> units = List.of(
                BattleUnit.ofPlayer("ALLY", 0, BattleUnit.CONTROLLER_PLAYER, 1L, fighter("a0", 200, 100)),
                BattleUnit.ofNpc("ENEMY", 0, 3001L, npc("e0", 1, 30)),  // 濒死
                BattleUnit.ofNpc("ENEMY", 1, 3002L, npc("e1", 200, 30)));
        // ALLY-0 先打 ENEMY-0 致死；若再有一击指向 ENEMY-0 应重定向到 ENEMY-1。
        BattleRoom afterFirst = resolve(room(units), Map.of("ALLY-0", attack("ALLY-0", "ENEMY-0")));
        assertThat(afterFirst.enemies().get(0).fighter().hp()).isZero();

        // 第二回合 ALLY-0 仍指向已死的 ENEMY-0，应自动重定向到 ENEMY-1
        BattleRoom afterSecond = resolve(afterFirst, Map.of("ALLY-0", attack("ALLY-0", "ENEMY-0")));
        assertThat(afterSecond.enemies().get(1).fighter().hp()).isLessThan(200);
    }

    @Test
    void wholeSideWipeoutFinishesBattle() {
        List<BattleUnit> units = List.of(
                BattleUnit.ofPlayer("ALLY", 0, BattleUnit.CONTROLLER_PLAYER, 1L, fighter("a0", 200, 100)),
                BattleUnit.ofNpc("ENEMY", 0, 3001L, npc("e0", 1, 30)));
        BattleRoom next = resolve(room(units), Map.of("ALLY-0", attack("ALLY-0", "ENEMY-0")));
        assertThat(next.status()).isEqualTo("FINISHED");
        assertThat(next.winnerId()).isEqualTo(1L);
    }

    @Test
    void aoeScalesDamageByConfiguredPercent() {
        List<BattleUnit> units = List.of(
                BattleUnit.ofPlayer("ALLY", 0, BattleUnit.CONTROLLER_PLAYER, 1L, fighter("a0", 200, 100)),
                BattleUnit.ofNpc("ENEMY", 0, 3001L, npc("e0", 200, 30)),
                BattleUnit.ofNpc("ENEMY", 1, 3002L, npc("e1", 200, 30)));
        MultiUnitBattleEngine.UnitAction aoe = new MultiUnitBattleEngine.UnitAction(
                "ALLY-0", attackSkill(), 1, List.of(), "ALL_ENEMY", "BALANCED", null);
        BattleRoom next = resolve(room(units), Map.of("ALLY-0", aoe));
        int dmg0 = 200 - next.enemies().get(0).fighter().hp();
        int dmg1 = 200 - next.enemies().get(1).fighter().hp();
        // 两个敌人都受到 AOE 伤害，且伤害相等（同属性同防御）
        assertThat(dmg0).isPositive();
        assertThat(dmg1).isEqualTo(dmg0);
    }

    @Test
    void singleAllyHealsTeammate() {
        BattleFighter woundedAlly = fighter("a1", 50, 100);
        List<BattleUnit> units = List.of(
                BattleUnit.ofPlayer("ALLY", 0, BattleUnit.CONTROLLER_PLAYER, 1L, fighter("a0", 200, 100)),
                BattleUnit.ofPlayer("ALLY", 1, BattleUnit.CONTROLLER_PUPPET, 2L, woundedAlly),
                BattleUnit.ofNpc("ENEMY", 0, 3001L, npc("e0", 200, 30)));
        MultiUnitBattleEngine.UnitAction heal = new MultiUnitBattleEngine.UnitAction(
                "ALLY-0", healSkill(), 1, List.of(), "SINGLE_ALLY", "BALANCED", "ALLY-1");
        BattleRoom next = resolve(room(units), Map.of("ALLY-0", heal));
        // 受伤队友被治疗，HP 上升
        assertThat(next.allies().get(1).fighter().hp()).isGreaterThan(50);
    }
}
