package com.xiuxian.game.realm;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.service.RealmService;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Phase 0 · 0g 验收：6 新境界落库后，存量"4 境界假设"重构生效——
 * 突破链/境界名/排行序号在 10 境界下全部连通、无断裂（父 spec §2.2 加境界零代码改）。
 */
@SpringBootTest
class RealmExtensibilityProbe {

    @Autowired private RealmService realmService;
    @Autowired private PlayerService playerService;

    /** 突破链：从练气沿 getRealmCodeByOrder(order+1) 应连续到飞升，无 null、无提前断裂（覆盖 advanceRealm 取下一境界）。 */
    @Test
    void breakthroughChainReachesAscension() {
        String code = "QI_REFINING";
        List<String> chain = new ArrayList<>();
        for (int i = 0; i < 12 && code != null; i++) {
            chain.add(code);
            int order = realmService.getRealmOrder(code);
            String next = realmService.getRealmCodeByOrder(order + 1);
            if (next == null || next.equals(code)) {
                break; // 顶境界（飞升 9 层）无更高境界
            }
            code = next;
        }
        assertThat(chain).containsExactly(
                "QI_REFINING", "FOUNDATION", "GOLDEN_CORE", "NASCHANT_SOUL",
                "SOUL_FORMATION", "VOID_REFINEMENT", "INTEGRATION", "MAHAYANA", "TRIBULATION", "ASCENSION");
    }

    /** 境界名非空 + 排行序号(playerService.realmIndex)单调 0..9——新境界不再显示成"练气"或排到榜尾。 */
    @Test
    void realmNamesNonBlankAndOrderMonotonic() {
        List<RealmTemplate> realms = realmService.getAllRealms();
        for (int i = 0; i < realms.size(); i++) {
            RealmTemplate r = realms.get(i);
            assertThat(r.getName()).as("境界名非空：%s", r.getCode()).isNotBlank();
            assertThat(playerService.realmIndex(r.getCode())).as("排行序号单调：%s", r.getCode()).isEqualTo(i);
        }
    }
}
