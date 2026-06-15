package com.xiuxian.game.realm;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.service.RealmService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Phase 0 · 0a 验收：6 新境界落库后，境界轴自动扩展到 10 境、maxCombatLevel=90。
 *
 * <p>本测试运行即触发 Flyway 应用 V123–V126，是"实跑迁移"的验证点（[[verify-with-real-run]]）。
 */
@SpringBootTest
class RealmLadderTest {

    @Autowired
    private RealmService realmService;

    @Test
    void tenRealmsAndAxisExtendedToNinety() {
        List<RealmTemplate> realms = realmService.getAllRealms();
        assertThat(realms).as("共10境界").hasSize(10);
        assertThat(realms).extracting(RealmTemplate::getCode).containsExactly(
                "QI_REFINING", "FOUNDATION", "GOLDEN_CORE", "NASCHANT_SOUL",
                "SOUL_FORMATION", "VOID_REFINEMENT", "INTEGRATION", "MAHAYANA", "TRIBULATION", "ASCENSION");
        assertThat(realmService.getMaxCombatLevel()).isEqualTo(90);
        assertThat(realmService.getRealmCodeByOrder(9)).isEqualTo("ASCENSION");
        assertThat(realmService.combatLevel("ASCENSION", 9)).isEqualTo(90);
        assertThat(realmService.combatLevel("SOUL_FORMATION", 1)).isEqualTo(37);
    }

    @Test
    void newRealmNamesAndHuntBaseLoaded() {
        assertThat(realmService.getRealmName("SOUL_FORMATION")).isEqualTo("化神");
        assertThat(realmService.getRealmName("ASCENSION")).isEqualTo("飞升");
        RealmTemplate ascension = realmService.getTemplate("ASCENSION").orElseThrow();
        assertThat(ascension.getHuntBaseExp()).isEqualTo(38400L);
        assertThat(ascension.getHuntBaseStone()).isEqualTo(28800L);
        assertThat(ascension.getNatalMaxStage()).isEqualTo(10);
    }
}
