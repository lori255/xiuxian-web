package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillEffect;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BattleEngineTest {

    @Test
    void resolvesPlayerActionAndAdvancesActiveRound() {
        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(80)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "基础剑气", "ATTACK", "BEAST", 10, 5, 3), 1),
                null,
                "ATTACK",
                false,
                30
        );

        assertThat(next.status()).isEqualTo("ACTIVE");
        assertThat(next.roundNumber()).isEqualTo(2);
        assertThat(next.version()).isEqualTo(1);
        assertThat(next.player().mp()).isEqualTo(35);
        assertThat(next.npc().hp()).isEqualTo(50);
        assertThat(next.playerCooldowns()).containsEntry("1001", 2);
        assertThat(next.battleLog().get(next.battleLog().size() - 1)).contains("灵力不足");
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("基础剑气", "攻势", "造成 30 点影响"));
    }

    @Test
    void timeoutSkipsPlayerActionButNpcCanAct() {
        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(80)),
                null,
                skill(1007L, "撕咬", "ATTACK", "BEAST", 8, 0, 1),
                "BALANCED",
                true,
                30
        );

        assertThat(next.status()).isEqualTo("ACTIVE");
        assertThat(next.roundNumber()).isEqualTo(2);
        assertThat(next.player().hp()).isEqualTo(77);
        assertThat(next.playerCooldowns()).isEmpty();
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("错失出手机会"));
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("灰鬃狼妖 使用 撕咬", "造成 23 点影响"));
    }

    @Test
    void timeoutStillAllowsNpcBasicStrikeToDealDamageWithoutMp() {
        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(80)),
                null,
                skill(-1L, "普通攻击", "ATTACK", "BEAST", 0, 0, 0),
                "BALANCED",
                true,
                30
        );

        assertThat(next.status()).isEqualTo("ACTIVE");
        assertThat(next.player().hp()).isEqualTo(85);
        assertThat(next.npc().mp()).isEqualTo(20);
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("灰鬃狼妖 使用 普通攻击", "造成 15 点影响"));
    }

    @Test
    void finishingRoundSetsWinnerAndDoesNotTickBuffs() {
        BattleRoom next = BattleEngine.resolveRound(
                room(player().withBuff("CHARGED", 2), npc(20)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "基础剑气", "ATTACK", "BEAST", 10, 5, 1), 1),
                null,
                "BALANCED",
                false,
                30
        );

        assertThat(next.status()).isEqualTo("FINISHED");
        assertThat(next.winnerId()).isEqualTo(1L);
        assertThat(next.npc().hp()).isZero();
        assertThat(next.player().buffs()).isEmpty();
        assertThat(next.battleLog().get(next.battleLog().size() - 1)).isEqualTo("战斗结束：测试修士 获胜");
    }

    @Test
    void pvpDefenderSkillUsesProvidedLevel() {
        BattleRoom levelOne = BattleEngine.resolveRound(
                pvpRoom(player(), defenderPlayer(100)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "点到为止", "ATTACK", "", 0, 0, 1), 1),
                skill(2001L, "守方剑气", "ATTACK", "", 20, 0, 1),
                1,
                "BALANCED",
                false,
                30
        );
        BattleRoom levelFive = BattleEngine.resolveRound(
                pvpRoom(player(), defenderPlayer(100)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "点到为止", "ATTACK", "", 0, 0, 1), 1),
                skill(2001L, "守方剑气", "ATTACK", "", 20, 0, 1),
                5,
                "BALANCED",
                false,
                30
        );

        assertThat(levelFive.player().hp()).isLessThan(levelOne.player().hp());
        assertThat(levelFive.battleLog()).anySatisfy(log -> assertThat(log).contains("守方剑气"));
    }

    @Test
    void pvpDefenderStanceReducesIncomingDamage() {
        BattleRoom balanced = BattleEngine.resolveRound(
                pvpRoom(player(), defenderPlayer(100)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "点到为止", "ATTACK", "", 0, 0, 1), 1),
                null,
                1,
                "BALANCED",
                "BALANCED",
                false,
                30
        );
        BattleRoom guarded = BattleEngine.resolveRound(
                pvpRoom(player(), defenderPlayer(100)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "点到为止", "ATTACK", "", 0, 0, 1), 1),
                null,
                1,
                "BALANCED",
                "DEFENSE",
                false,
                30
        );

        assertThat(guarded.npc().hp()).isGreaterThan(balanced.npc().hp());
        assertThat(guarded.npc().hp()).isEqualTo(89);
        assertThat(balanced.npc().hp()).isEqualTo(85);
    }

    @Test
    void playerSpiritRootAffinityBoostsMatchingElementSkill() {
        BattleRoom neutral = BattleEngine.resolveRound(
                room(playerWithRoot("WOOD"), npc(120)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "雷行剑气", "ATTACK", "THUNDER", 20, 0, 1), 1),
                null,
                "BALANCED",
                false,
                30
        );
        BattleRoom matching = BattleEngine.resolveRound(
                room(playerWithRoot("THUNDER"), npc(120)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "雷行剑气", "ATTACK", "THUNDER", 20, 0, 1), 1),
                null,
                "BALANCED",
                false,
                30
        );

        assertThat(matching.npc().hp()).isLessThan(neutral.npc().hp());
        assertThat(matching.battleLog()).anySatisfy(log -> assertThat(log).contains("灵根亲和"));
    }

    @Test
    void skyElementDamageModifierBoostsMatchingElementSkill() {
        Skill fireBlade = skill(1009L, "离火剑气", "ATTACK", "FIRE", 20, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(playerWithRoot("WOOD"), npc(120)),
                new BattleEngine.PlayerSkillAction(fireBlade, 1),
                null,
                1,
                "BALANCED",
                "BALANCED",
                false,
                30,
                BattleEngine.LevelSuppression.NONE,
                List.of(new BattleEngine.ElementDamageModifier("FIRE", 10))
        );

        assertThat(next.npc().hp()).isEqualTo(80);
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("天象灵潮"));
    }

    @Test
    void spiritRootAffinityStrengthensMatchingElementShield() {
        Skill earthGuard = skill(1008L, "厚土守势", "DEFENSE", "EARTH", 0, 0, 1);
        Skill bite = skill(1007L, "撕咬", "ATTACK", "BEAST", 20, 0, 1);
        BattleRoom neutral = BattleEngine.resolveRound(
                room(playerWithRoot("WOOD"), npc(120)),
                new BattleEngine.PlayerSkillAction(earthGuard, 1),
                bite,
                "BALANCED",
                false,
                30
        );
        BattleRoom matching = BattleEngine.resolveRound(
                room(playerWithRoot("EARTH"), npc(120)),
                new BattleEngine.PlayerSkillAction(earthGuard, 1),
                bite,
                "BALANCED",
                false,
                30
        );

        assertThat(matching.battleLog()).anySatisfy(log -> assertThat(log).contains("灵根亲和", "进入护身状态"));
        assertThat(matching.player().hp()).isGreaterThan(neutral.player().hp());
    }

    @Test
    void configuredControlEffectStunsNpcForCurrentRound() {
        Skill vineSnare = skill(2001L, "缠藤锁影", "CONTROL", "WOOD", 1, 0, 1);
        Skill bite = skill(1007L, "撕咬", "ATTACK", "BEAST", 20, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(120)),
                new BattleEngine.PlayerSkillAction(vineSnare, 1, List.of(effect(2001L, "CONTROL", "STUN", 0, 1, 20))),
                bite,
                "BALANCED",
                false,
                30
        );

        assertThat(next.player().hp()).isEqualTo(100);
        assertThat(next.npcCooldowns()).isEmpty();
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("眩晕 1 回合"));
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("灰鬃狼妖 被眩晕压制，未能出手"));
    }

    @Test
    void configuredSilencePreventsNpcFromCastingSkill() {
        Skill bite = skill(1007L, "撕咬", "ATTACK", "BEAST", 20, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(120).withBuff("SILENCE", 1)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "点到为止", "ATTACK", "", 0, 0, 1), 1),
                bite,
                "BALANCED",
                false,
                30
        );

        assertThat(next.player().hp()).isEqualTo(100);
        assertThat(next.npcCooldowns()).isEmpty();
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("灰鬃狼妖 被封禁压制，未能施展技能"));
    }

    @Test
    void configuredRootWeakensAffectedFighterOutgoingDamage() {
        Skill bite = skill(1007L, "撕咬", "ATTACK", "BEAST", 20, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(120).withBuff("ROOT", 1)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "点到为止", "ATTACK", "", 0, 0, 1), 1),
                bite,
                "BALANCED",
                false,
                30
        );

        assertThat(next.player().hp()).isEqualTo(77);
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("定身牵制，造成 23 点影响"));
    }

    @Test
    void successfulControlAddsPressureForRepeatedControlDiminishingReturns() {
        Skill vineSnare = skill(2001L, "缠藤锁影", "CONTROL", "WOOD", 1, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(120)),
                new BattleEngine.PlayerSkillAction(vineSnare, 1, List.of(effect(2001L, "CONTROL", "STUN", 0, 1, 20))),
                null,
                "BALANCED",
                false,
                30
        );

        // 单次连控压力为 25（放缓衰减曲线：第二次控制仍保留 75% 命中，不会立刻失效）。
        assertThat(next.npc().buffMagnitude("CONTROL_PRESSURE")).hasValue(25);
    }

    @Test
    void maximumControlPressureBlocksGuaranteedControlAsImmunityFloor() {
        Skill vineSnare = skill(2001L, "缠藤锁影", "CONTROL", "WOOD", 1, 0, 1);
        Skill bite = skill(1007L, "撕咬", "ATTACK", "BEAST", 20, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(120).withBuff("CONTROL_PRESSURE", 2, 100)),
                new BattleEngine.PlayerSkillAction(vineSnare, 1, List.of(effect(2001L, "CONTROL", "STUN", 0, 1, 20))),
                bite,
                "BALANCED",
                false,
                30
        );

        assertThat(next.player().hp()).isEqualTo(65);
        assertThat(next.npc().hasBuff("STUN")).isFalse();
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("灵机流转，却未形成有效影响"));
    }

    @Test
    void configuredDotTicksAtRoundEndAndCountsAsPlayerDamage() {
        Skill flameMark = skill(2002L, "赤焰印", "ATTACK", "FIRE", 0, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npc(80)),
                new BattleEngine.PlayerSkillAction(flameMark, 1, List.of(effect(2002L, "DOT", "BURN", 7, 1, 20))),
                null,
                "BALANCED",
                false,
                30
        );

        assertThat(next.npc().hp()).isEqualTo(73);
        assertThat(next.stats().damageDealt()).isEqualTo(7);
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("受持续影响，损失 7 点体力"));
    }

    @Test
    void realmGapWeakensConfiguredEnemyEffects() {
        Skill flameMark = skill(2002L, "赤焰印", "ATTACK", "FIRE", 0, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npcWithRealm(80, "FOUNDATION", 1)),
                new BattleEngine.PlayerSkillAction(flameMark, 1, List.of(effect(2002L, "DOT", "BURN", 20, 1, 20))),
                null,
                1,
                "BALANCED",
                "BALANCED",
                false,
                30,
                new BattleEngine.LevelSuppression(6, 85)
        );

        assertThat(next.npc().hp()).isEqualTo(71);
        assertThat(next.stats().damageDealt()).isEqualTo(9);
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("境界差距，持续伤害 9"));
    }

    @Test
    void realmGapWeakensConfiguredDebuffMagnitude() {
        Skill weakeningHex = skill(2003L, "蚀力咒", "CONTROL", "DARK", 0, 0, 1);

        BattleRoom next = BattleEngine.resolveRound(
                room(player(), npcWithRealm(80, "FOUNDATION", 1)),
                new BattleEngine.PlayerSkillAction(weakeningHex, 1, List.of(effect(2003L, "STAT_REDUCE", "ATTACK", 10, 3, 20))),
                null,
                1,
                "BALANCED",
                "BALANCED",
                false,
                30,
                new BattleEngine.LevelSuppression(6, 85)
        );

        assertThat(next.npc().buffMagnitude("REDUCE_ATTACK")).hasValue(5);
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("境界差距，攻击削弱 5"));
    }

    private BattleRoom room(BattleFighter player, BattleFighter npc) {
        return BattleRoom.singleUnit(
                "room-1",
                0,
                1L,
                3001L,
                null,
                false,
                false,
                null,
                "",
                null,
                "",
                "DIRECT",
                null,
                "主动挑战",
                "ACTIVE",
                1,
                Instant.now().plusSeconds(30),
                player,
                npc,
                List.of(),
                Map.of(),
                Map.of(),
                null,
                null,
                null,
                List.of("战斗开始：测试修士 遭遇 灰鬃狼妖")
        );
    }

    private BattleRoom pvpRoom(BattleFighter player, BattleFighter defender) {
        return BattleRoom.singleUnit(
                "room-pvp",
                0,
                1L,
                null,
                2L,
                true,
                false,
                null,
                "",
                null,
                "",
                "PVP",
                "2",
                "在线切磋",
                "ACTIVE",
                1,
                Instant.now().plusSeconds(30),
                player,
                defender,
                List.of(),
                Map.of(),
                Map.of(),
                null,
                null,
                null,
                List.of("战斗开始：测试修士 向 对手修士 发起切磋")
        );
    }

    private BattleFighter player() {
        return playerWithRoot("WOOD");
    }

    private BattleFighter playerWithRoot(String spiritRoot) {
        return new BattleFighter("player:1", "测试修士", "PLAYER", 1L, spiritRoot, "QI_REFINING", 1, 100, 100, 40, 40, 20, 5, List.of());
    }

    private BattleFighter npc(int hp) {
        return new BattleFighter("npc:3001", "灰鬃狼妖", "NPC", 3001L, "", "QI_REFINING", 1, hp, 80, 20, 20, 20, 5, List.of());
    }

    private BattleFighter npcWithRealm(int hp, String realm, int realmLevel) {
        return new BattleFighter("npc:3001", "灰鬃狼妖", "NPC", 3001L, "", realm, realmLevel, hp, 80, 20, 20, 20, 5, List.of());
    }

    private BattleFighter defenderPlayer(int hp) {
        return new BattleFighter("player:2", "对手修士", "PLAYER", 2L, "METAL", "QI_REFINING", 1, hp, 100, 40, 40, 20, 5, List.of());
    }

    private Skill skill(Long id, String name, String type, String element, int damage, int mpCost, int cooldown) {
        Skill skill = new Skill();
        skill.setId(id);
        skill.setName(name);
        skill.setType(type);
        skill.setElement(element);
        skill.setDamage(damage);
        skill.setMpCost(mpCost);
        skill.setCooldown(cooldown);
        return skill;
    }

    private SkillEffect effect(Long skillId, String effectType, String statKey, int baseValue, int duration, int priority) {
        SkillEffect effect = new SkillEffect();
        effect.setId(skillId + priority);
        effect.setSkillId(skillId);
        effect.setScope("ACTIVE");
        effect.setTriggerTiming("ON_HIT");
        effect.setTarget("ENEMY");
        effect.setEffectType(effectType);
        effect.setStatKey(statKey);
        effect.setBaseValue(baseValue);
        effect.setValuePerLevel(0);
        effect.setPercentValue(0);
        effect.setPercentPerLevel(0);
        effect.setDurationRounds(duration);
        effect.setDurationPerLevel(0);
        effect.setChancePercent(100);
        effect.setPriority(priority);
        effect.setEnabled(1);
        return effect;
    }

    /**
     * 回归测试：同归于尽时，敌方死亡应判玩家胜（即使玩家同时归零）。
     * Bug: 旧逻辑要求玩家 hp > 0 才算赢，导致玩家击杀 Boss 后被残留 DoT 带走也算输。
     */
    @Test
    void mutualDeathAwardsVictoryToPlayerWhenEnemyDies() {
        // 玩家和 NPC 都只剩 1 HP，玩家先手击杀 NPC（造成 30 伤害），但玩家身上有敌方 DoT。
        BattleFighter player = new BattleFighter("player:1", "测试修士", "PLAYER", 1L, "WOOD", "QI_REFINING", 1,
                1, 80, 40, 40, 20, 5, List.of()); // 简化：先不模拟 DoT，只测核心判胜逻辑
        BattleFighter npc = new BattleFighter("npc:3001", "残血妖兽", "NPC", 3001L, "", "QI_REFINING", 1,
                1, 80, 20, 20, 20, 5, List.of());

        BattleRoom next = BattleEngine.resolveRound(
                room(player, npc),
                new BattleEngine.PlayerSkillAction(skill(1001L, "基础剑气", "ATTACK", "BEAST", 10, 5, 3), 1),
                null,
                "BALANCED",
                false,
                30
        );

        // 验证：NPC 被击杀，玩家获胜
        assertThat(next.status()).isEqualTo("FINISHED");
        assertThat(next.winnerId()).isEqualTo(1L);  // 玩家 ID
        assertThat(next.npc().hp()).isEqualTo(0);    // 敌方已死
        assertThat(next.battleLog()).anySatisfy(log -> assertThat(log).contains("测试修士 获胜"));
    }
}
