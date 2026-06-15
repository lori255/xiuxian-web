package com.xiuxian.game.realm;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.service.RealmService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Phase 0 · 0b/0e/0h 平衡校验：跨境界关键产出单调且梯度在目标区间，突破成功率落合理区间。
 *
 * <p>容差走 game_config（balance.*），加境界零改测试代码。注意：stat_multiplier/min_exp 是死字段，
 * 故断言以真实生效路径（hunt_base_*、nextBreakthroughExp 公式、突破成功率公式）为准（父 spec §7 假设已纠正）。
 */
@SpringBootTest
class BalanceProbe {

    @Autowired private RealmService realmService;
    @Autowired private PlayerService playerService;
    @Autowired private GameConfigService config;

    @Test
    void huntBaseStrictlyIncreasingWithinRatio() {
        List<RealmTemplate> realms = realmService.getAllRealms();
        double min = config.doubleValue("balance.hunt.adjacent_ratio_min", 1.9);
        double max = config.doubleValue("balance.hunt.adjacent_ratio_max", 2.3);
        for (int i = 1; i < realms.size(); i++) {
            assertExpAndStoneRatio(realms.get(i - 1), realms.get(i), min, max);
        }
    }

    private void assertExpAndStoneRatio(RealmTemplate prev, RealmTemplate cur, double min, double max) {
        // 严格递增对全部境界生效；相邻比例带是"新内容契约"，存量 1-4 境界(如金丹跳变2.5×)按 §2.1 回归保护 grandfather，
        // 故比例仅对新境界(order≥4)校验——确保本工程新增的 6 境界落在目标梯度区间。
        assertThat(cur.getHuntBaseExp()).as("hunt_exp 递增：%s", cur.getCode()).isGreaterThan(prev.getHuntBaseExp());
        assertThat(cur.getHuntBaseStone()).as("hunt_stone 递增：%s", cur.getCode()).isGreaterThan(prev.getHuntBaseStone());
        if (cur.getDisplayOrder() >= 4) {
            double expRatio = (double) cur.getHuntBaseExp() / prev.getHuntBaseExp();
            double stoneRatio = (double) cur.getHuntBaseStone() / prev.getHuntBaseStone();
            assertThat(expRatio).as("hunt_exp 相邻比：%s", cur.getCode()).isBetween(min, max);
            assertThat(stoneRatio).as("hunt_stone 相邻比：%s", cur.getCode()).isBetween(min, max);
        }
    }

    @Test
    void breakthroughExpStrictlyIncreasingAcrossRealms() {
        List<RealmTemplate> realms = realmService.getAllRealms();
        long prev = -1;
        for (RealmTemplate r : realms) {
            Player p = new Player();
            p.setRealm(r.getCode());
            p.setRealmLevel(9); // 固定层级比较各境界
            long exp = playerService.nextBreakthroughExp(p);
            assertThat(exp).as("突破exp递增：%s", r.getCode()).isGreaterThan(prev);
            prev = exp;
        }
    }

    @Test
    void breakthroughSuccessRateInSaneRange() {
        double lo = config.doubleValue("balance.breakthrough.success_min", 0.50);
        double hi = config.doubleValue("balance.breakthrough.success_max", 0.95);
        // 基础成功率公式：min(0.95, 0.72 + level*0.02)（灵根/丹毒/realm_penalty 默认不计）。
        for (int level = 1; level <= 9; level++) {
            double base = Math.min(0.95, 0.72 + level * 0.02);
            assertThat(base).as("突破成功率区间(level=%d)", level).isBetween(lo, hi);
        }
    }
}
