package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.model.RealmAxis;
import com.xiuxian.game.realm.service.RealmService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Phase 0 · 0i 怪物/玩家数值落曲线校验。
 *
 * <p>纠正错误假设：npc_template 四维是手写死值，不会自动落曲线 → 需反向校验。本 probe：
 * ① 玩家裸四维（advanceRealm 线性累加）与 canonical(g) 逐位相等（验证"裸功率=线性怪物曲线"这条设计基线）；
 * ② canonical(g) 在 g=1..90 各维严格递增；
 * ③ 新境界 npc_template 四维 ≈ canonical(g)×role_coeff（容差内）——Phase 0 尚无新怪，建立口径，纵切据此校验。
 */
@SpringBootTest
class MonsterCurveProbe {

    private static final Set<String> NEW_REALMS = Set.of(
            "SOUL_FORMATION", "VOID_REFINEMENT", "INTEGRATION", "MAHAYANA", "TRIBULATION", "ASCENSION");

    @Autowired private RealmService realmService;
    @Autowired private GameConfigService config;
    @Autowired private NpcTemplateMapper npcTemplateMapper;

    /** 玩家裸四维 = advanceRealm 线性累加（major/minor 走 game_config），应与 canonical(g) 逐位相等。 */
    @Test
    void playerBareStatsEqualCanonicalAcrossAllLevels() {
        RealmAxis axis = realmService.axis();
        List<RealmTemplate> realms = realmService.getAllRealms();
        int minorHp = config.intValue("progression.minor_breakthrough.hp_gain", 5);
        int minorMp = config.intValue("progression.minor_breakthrough.mp_gain", 4);
        int minorAtk = config.intValue("progression.minor_breakthrough.attack_gain", 1);
        int minorDef = config.intValue("progression.minor_breakthrough.defense_gain", 1);

        int hp = 120, mp = 80, atk = 18, def = 8; // 初始（PlayerService 新建角色）
        for (int r = 0; r < realms.size(); r++) {
            String code = realms.get(r).getCode();
            for (int level = 1; level <= 9; level++) {
                int g = r * 9 + level;
                long[] c = MonsterThreatScaling.canonical(axis, g);
                assertThat((long) hp).as("玩家HP=canonical g=%d (%s.%d)", g, code, level).isEqualTo(c[0]);
                assertThat((long) mp).as("玩家MP=canonical g=%d", g).isEqualTo(c[1]);
                assertThat((long) atk).as("玩家ATK=canonical g=%d", g).isEqualTo(c[2]);
                assertThat((long) def).as("玩家DEF=canonical g=%d", g).isEqualTo(c[3]);
                if (level < 9) {
                    hp += minorHp; mp += minorMp; atk += minorAtk; def += minorDef;
                }
            }
            if (r < realms.size() - 1) {
                String key = "progression.major_breakthrough." + code + ".";
                hp += config.intValue(key + "hp", 40);
                mp += config.intValue(key + "mp", 30);
                atk += config.intValue(key + "attack", 8);
                def += config.intValue(key + "defense", 5);
            }
        }
    }

    /** canonical(g) 在 g=1..90 各维严格递增（高境界怪不塌陷）。 */
    @Test
    void canonicalStrictlyIncreasingToNinety() {
        RealmAxis axis = realmService.axis();
        long[] prev = null;
        for (int g = 1; g <= 90; g++) {
            long[] c = MonsterThreatScaling.canonical(axis, g);
            if (prev != null) {
                for (int i = 0; i < 4; i++) {
                    assertThat(c[i]).as("canonical 维%d 在 g=%d 递增", i, g).isGreaterThan(prev[i]);
                }
            }
            prev = c;
        }
    }

    /** 新境界 npc_template 四维须 ≈ canonical(g)×role_coeff（容差内）。Phase 0 暂无新怪 → 空过；纵切据此校验。 */
    @Test
    void newRealmMonstersOnCurve() {
        RealmAxis axis = realmService.axis();
        double tol = config.doubleValue("balance.monster.curve_tolerance_percent", 12) / 100.0;
        List<NpcTemplate> all = npcTemplateMapper.selectList(new LambdaQueryWrapper<>());
        List<String> offenders = new ArrayList<>();
        for (NpcTemplate n : all) {
            if (!NEW_REALMS.contains(n.getRealm())) {
                continue;
            }
            int g = realmService.combatLevel(n.getRealm(), n.getRealmLevel());
            long[] c = MonsterThreatScaling.canonical(axis, g);
            double coeff = config.doubleValue("monster.role_coeff." + n.getNpcType(), 1.0);
            offenders.addAll(offCurve(n, "HP", n.getMaxHp(), c[0] * coeff, tol));
            offenders.addAll(offCurve(n, "ATK", n.getAttack(), c[2] * coeff, tol));
            offenders.addAll(offCurve(n, "DEF", n.getDefense(), c[3] * coeff, tol));
        }
        assertThat(offenders).as("新境界怪四维脱离 canonical×role_coeff 容差：%s", offenders).isEmpty();
    }

    private List<String> offCurve(NpcTemplate n, String stat, int actual, double expected, double tol) {
        if (expected <= 0) {
            return List.of();
        }
        double diff = Math.abs(actual - expected) / expected;
        if (diff > tol) {
            return List.of("%s[%s] %s=%d 期望≈%.0f 偏离%.0f%%".formatted(
                    n.getCode(), n.getRealm(), stat, actual, expected, diff * 100));
        }
        return List.of();
    }
}
