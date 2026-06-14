package com.xiuxian.game.world.service.delve;

import com.xiuxian.game.world.entity.MapNode;
import java.util.List;

/**
 * 探幽产出原型的上下文。承载当前节点、层数、产出系数与可采集掉落,
 * 让原型成为可独立测试的纯函数(不依赖 WorldMapService 的私有方法)。
 *
 * <p>{@code nodeDisplayName} 由调用方(WorldMapService)预先解析注入,
 * 以忠实复刻 {@code nodeDisplayName()}(名称为空时回退 node_type 显示名)的行为。
 *
 * <p>{@code skyYieldBonusPercent} 为当日天象给探幽产出的加成(百分点),
 * 由调用方从对应天象类型解析注入;无相关天象时为 0。供 DYNAMIC 等原型使用。
 */
public record DelveContext(
        MapNode node,
        String nodeDisplayName,
        int depth,
        int maxDepth,
        int yieldPercent,
        List<DelveDrop> drops,
        int delvesDoneToday,
        int skyYieldBonusPercent) {

    public boolean hasDrops() {
        return drops != null && !drops.isEmpty();
    }
}
