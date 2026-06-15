package com.xiuxian.game.realm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.mapper.RealmTemplateMapper;
import com.xiuxian.game.realm.model.RealmAxis;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class RealmServiceTest {

    private RealmService realmService;

    @BeforeEach
    void setUp() {
        RealmTemplateMapper mapper = mock(RealmTemplateMapper.class);
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                realm("QI_REFINING", "练气", 0),
                realm("FOUNDATION", "筑基", 1),
                realm("GOLDEN_CORE", "金丹", 2),
                realm("NASCHANT_SOUL", "元婴", 3)));
        realmService = new RealmService(mapper);
        realmService.refreshCache();
    }

    @Test
    void axisReproducesLegacyCombatLevelMapping() {
        RealmAxis axis = realmService.axis();
        // 与 MonsterThreatScaling 旧硬编码逐位一致：g = order*9 + level。
        assertThat(axis.combatLevel("QI_REFINING", 1)).isEqualTo(1);
        assertThat(axis.combatLevel("GOLDEN_CORE", 2)).isEqualTo(20);
        assertThat(axis.combatLevel("NASCHANT_SOUL", 9)).isEqualTo(36);
        assertThat(axis.maxCombatLevel()).isEqualTo(36);
        assertThat(axis.realmCount()).isEqualTo(4);
        assertThat(axis.realmCodeByOrder(3)).isEqualTo("NASCHANT_SOUL");
        assertThat(axis.clampCombatLevel(999)).isEqualTo(36);
    }

    @Test
    void nascentSoulSpellingIsAliasedToNaschantSoul() {
        // 元婴正确拼写 NASCENT_SOUL 也应解析到序号 3（兼容引擎旧的双拼写容错）。
        assertThat(realmService.axis().combatLevel("NASCENT_SOUL", 9)).isEqualTo(36);
        assertThat(realmService.getRealmOrder("NASCENT_SOUL")).isEqualTo(3);
    }

    @Test
    void maxCombatLevelGrowsWhenARealmIsAdded() {
        RealmTemplateMapper mapper = mock(RealmTemplateMapper.class);
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                realm("QI_REFINING", "练气", 0),
                realm("FOUNDATION", "筑基", 1),
                realm("GOLDEN_CORE", "金丹", 2),
                realm("NASCHANT_SOUL", "元婴", 3),
                realm("SPIRIT_TRANSFORM", "化神", 4)));
        RealmService withNewRealm = new RealmService(mapper);
        withNewRealm.refreshCache();
        // 加一个境界 = realm_template 插一行,天花板自动抬到 45。
        assertThat(withNewRealm.axis().maxCombatLevel()).isEqualTo(45);
        assertThat(withNewRealm.axis().combatLevel("SPIRIT_TRANSFORM", 9)).isEqualTo(45);
    }

    @Test
    void exposesIntrinsicStatsFromTemplateWithSafeDefaults() {
        RealmTemplateMapper mapper = mock(RealmTemplateMapper.class);
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                intrinsic("GOLDEN_CORE", "金丹", 2, 300L, 220L, 7)));
        RealmService svc = new RealmService(mapper);
        svc.refreshCache();

        assertThat(svc.getHuntBaseExp("GOLDEN_CORE", 1L)).isEqualTo(300L);
        assertThat(svc.getHuntBaseStone("GOLDEN_CORE", 1L)).isEqualTo(220L);
        assertThat(svc.getNatalMaxStage("GOLDEN_CORE", 10)).isEqualTo(7);
        // 未知境界回退到调用方默认（保证未配置/新境界不崩）。
        assertThat(svc.getHuntBaseExp("UNKNOWN", 60L)).isEqualTo(60L);
        assertThat(svc.getNatalMaxStage("UNKNOWN", 10)).isEqualTo(10);
    }

    private RealmTemplate realm(String code, String name, int order) {
        RealmTemplate t = new RealmTemplate();
        t.setCode(code);
        t.setName(name);
        t.setDisplayOrder(order);
        t.setEnabled(1);
        return t;
    }

    private RealmTemplate intrinsic(String code, String name, int order, long exp, long stone, int stage) {
        RealmTemplate t = realm(code, name, order);
        t.setHuntBaseExp(exp);
        t.setHuntBaseStone(stone);
        t.setNatalMaxStage(stage);
        return t;
    }
}
