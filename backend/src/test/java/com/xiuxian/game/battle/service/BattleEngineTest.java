package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.player.entity.Skill;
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
                new BattleEngine.PlayerSkillAction(skill(1001L, "火行剑气", "ATTACK", "FIRE", 20, 0, 1), 1),
                null,
                "BALANCED",
                false,
                30
        );
        BattleRoom matching = BattleEngine.resolveRound(
                room(playerWithRoot("FIRE"), npc(120)),
                new BattleEngine.PlayerSkillAction(skill(1001L, "火行剑气", "ATTACK", "FIRE", 20, 0, 1), 1),
                null,
                "BALANCED",
                false,
                30
        );

        assertThat(matching.npc().hp()).isLessThan(neutral.npc().hp());
        assertThat(matching.battleLog()).anySatisfy(log -> assertThat(log).contains("灵根亲和"));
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

    private BattleRoom room(BattleFighter player, BattleFighter npc) {
        return new BattleRoom(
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
        return new BattleRoom(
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
}
