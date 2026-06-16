package com.xiuxian.game;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.account.dto.RegisterRequest;
import com.xiuxian.game.account.service.AccountService;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.service.BattleService;
import com.xiuxian.game.cultivation.service.CultivationService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 端到端冒烟：驱动真实领域服务，验证元婴之上 6 境界内容"可玩"而非仅"数据存在"。
 *
 * <p>① 完整突破链 元婴→化神→炼虚→合体→大乘→渡劫→飞升 用真实激活的破境丹走通（advanceRealm 数据驱动 + 破境料消耗）；
 * ② 用真实战斗引擎打新境界怪（化神小怪 + 飞升主宰），验证 npc 四维/技能/决策树可战、引擎不崩。
 * 突破有成功率(~0.9)，故每境界重试至成功（确定性）。
 */
@SpringBootTest
class EndgameSmokeTest {

    @Autowired private AccountService accountService;
    @Autowired private PlayerService playerService;
    @Autowired private PlayerMapper playerMapper;
    @Autowired private DirectRewardGrantService directRewardGrantService;
    @Autowired private CultivationService cultivationService;
    @Autowired private BattleService battleService;
    @Autowired private NpcTemplateMapper npcTemplateMapper;

    /** (源境界, 破境丹 code, 目标境界)。 */
    private static final String[][] CHAIN = {
        {"NASCHANT_SOUL",   "SOUL_FORMATION_BREAKTHROUGH_PILL",  "SOUL_FORMATION"},
        {"SOUL_FORMATION",  "VOID_REFINEMENT_BREAKTHROUGH_PILL", "VOID_REFINEMENT"},
        {"VOID_REFINEMENT", "INTEGRATION_BREAKTHROUGH_PILL",     "INTEGRATION"},
        {"INTEGRATION",     "MAHAYANA_BREAKTHROUGH_PILL",        "MAHAYANA"},
        {"MAHAYANA",        "TRIBULATION_BREAKTHROUGH_PILL",     "TRIBULATION"},
        {"TRIBULATION",     "ASCENSION_BREAKTHROUGH_PILL",       "ASCENSION"},
    };

    @Test
    void fullBreakthroughChainAndNewRealmBattlesAreplayable() {
        Player player = ensureSmokePlayer();
        Long pid = player.getId();

        for (String[] step : CHAIN) {
            String source = step[0];
            String pill = step[1];
            String target = step[2];
            boolean advanced = false;
            for (int attempt = 0; attempt < 60 && !advanced; attempt++) {
                // 每次尝试：把玩家压到 源境界9层 + 充足修为/灵石，发一颗破境丹。
                Player p = playerService.requirePlayer(pid);
                p.setRealm(source);
                p.setRealmLevel(9);
                p.setExp(300_000L);
                p.setSpiritStone(100_000L);
                p.setCultivationStatus(null);
                p.setHp(p.getMaxHp());
                p.setMp(p.getMaxMp());
                playerMapper.updateById(p);
                directRewardGrantService.grant(pid, "SMOKE", "bt-" + target + "-" + attempt,
                        "冒烟破境丹", 0L, 0L,
                        List.of(new DirectRewardGrantService.DirectItemGrant(pill, 1)));
                try {
                    cultivationService.breakthrough(pid);
                } catch (RuntimeException e) {
                    // 突破可能因随机失败/状态校验抛错；重试。
                }
                advanced = target.equals(playerService.requirePlayer(pid).getRealm());
            }
            assertThat(advanced).as("应能突破 %s → %s", source, target).isTrue();
        }

        Player ascended = playerService.requirePlayer(pid);
        assertThat(ascended.getRealm()).as("最终抵达飞升").isEqualTo("ASCENSION");

        // 用真实战斗引擎打新境界怪：化神小怪(34001) + 飞升主宰(39007)。验证引擎能解析新 npc 并打完(不崩、出胜负)。
        assertBattleResolves(pid, 34001L);
        assertBattleResolves(pid, 39007L);
    }

    private void assertBattleResolves(Long playerId, long npcId) {
        NpcTemplate npc = npcTemplateMapper.selectById(npcId);
        assertThat(npc).as("新境界怪 %d 存在", npcId).isNotNull();
        // 满状态再战
        Player p = playerService.requirePlayer(playerId);
        p.setHp(p.getMaxHp());
        p.setMp(p.getMaxMp());
        playerMapper.updateById(p);
        BattleRoom room = battleService.autoResolveTowerBattle(playerId, npc, "smoke-" + npcId, npc.getName());
        // 冒烟目标：战斗引擎能解析新境界 npc(四维/技能/决策树)并完整打完不崩溃 → status FINISHED。
        // 胜负不强求（无装备无技能的强制满级玩家 vs 顶级Boss 可能打满回合上限判平/负），关键是引擎不报错、能收场。
        assertThat(room.status()).as("对 %s 的战斗应正常打完", npc.getCode()).isEqualTo("FINISHED");
    }

    private Player ensureSmokePlayer() {
        String username = "smoke_endgame_user";
        Player existing = playerService.findByUsername(username);
        if (existing != null) {
            return existing;
        }
        accountService.register(new RegisterRequest(username, "Smoke123456", "冒烟道友", "FIVE_ELEMENTS"));
        Player created = playerService.findByUsername(username);
        assertThat(created).as("冒烟玩家注册成功").isNotNull();
        return created;
    }
}
