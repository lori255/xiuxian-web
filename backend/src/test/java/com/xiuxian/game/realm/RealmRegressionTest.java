package com.xiuxian.game.realm;

import static org.assertj.core.api.Assertions.assertThat;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.mapper.RealmTemplateMapper;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 回归基线：钉死 1–4 境界 realm_template 行的真实值（来自线上探针 + V120）。
 *
 * <p>父 spec §2.1 回归保护——后期境界扩展不得改变现有 1–4 境界的任何数值表现。
 * 本测试在扩展开始前先建立，作为整个工程的"回归网"。
 */
@SpringBootTest
class RealmRegressionTest {

    @Autowired
    private RealmTemplateMapper realmTemplateMapper;

    @Test
    void legacyFourRealmRowsUnchanged() {
        Map<String, RealmTemplate> byCode = new HashMap<>();
        for (RealmTemplate r : realmTemplateMapper.selectList(new LambdaQueryWrapper<>())) {
            byCode.put(r.getCode(), r);
        }
        // order, huntBaseExp, huntBaseStone, natalMaxStage —— 线上真值（探针 2026-06-15）
        assertRow(byCode.get("QI_REFINING"), 0, 60L, 45L, 2);
        assertRow(byCode.get("FOUNDATION"), 1, 120L, 90L, 4);
        assertRow(byCode.get("GOLDEN_CORE"), 2, 300L, 220L, 7);
        assertRow(byCode.get("NASCHANT_SOUL"), 3, 600L, 450L, 10);
    }

    private void assertRow(RealmTemplate r, int order, long huntExp, long huntStone, int natalMax) {
        assertThat(r).as("境界行存在").isNotNull();
        assertThat(r.getDisplayOrder()).as("display_order").isEqualTo(order);
        assertThat(r.getHuntBaseExp()).as("hunt_base_exp").isEqualTo(huntExp);
        assertThat(r.getHuntBaseStone()).as("hunt_base_stone").isEqualTo(huntStone);
        assertThat(r.getNatalMaxStage()).as("natal_max_stage").isEqualTo(natalMax);
        assertThat(r.getEnabled()).as("enabled").isEqualTo(1);
    }
}
