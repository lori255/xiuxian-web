package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.realm.model.RealmAxis;
import org.junit.jupiter.api.Test;

/**
 * 回归基线：钉死 {@link MonsterThreatScaling#canonical} 在 g≤36 的逐位输出。
 *
 * <p>父 spec §2.1：怪物威胁曲线公式不得改变 g≤36 的现有表现。本测试用 4 境界默认轴
 * （maxCombatLevel=36）直接调包级 canonical，扩展若误改公式立即变红。
 * 值由公式实算：r=(g-1)/9, level=(g-1)%9+1, m=r*8+(level-1)。
 */
class CanonicalCurveRegressionTest {

    private final RealmAxis axis = RealmAxis.legacyFourRealm();

    @Test
    void canonicalSnapshotsBelow37Unchanged() {
        assertThat(MonsterThreatScaling.canonical(axis, 1)).containsExactly(120L, 80L, 18L, 8L);
        assertThat(MonsterThreatScaling.canonical(axis, 9)).containsExactly(160L, 112L, 26L, 16L);
        assertThat(MonsterThreatScaling.canonical(axis, 10)).containsExactly(200L, 142L, 34L, 21L);
        assertThat(MonsterThreatScaling.canonical(axis, 36)).containsExactly(400L, 298L, 74L, 55L);
    }
}
