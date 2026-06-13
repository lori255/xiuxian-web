package com.xiuxian.game.world.service.delve;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** 探幽产出原型共用的数值工具:产出系数缩放(与 WorldMapService.scaleYield 一致)、加权抽取。 */
public final class DelveMath {

    private DelveMath() {
    }

    public static long scale(long value, int yieldPercent) {
        return Math.round(value * yieldPercent / 100.0);
    }

    public static int scale(int value, int yieldPercent) {
        return (int) Math.round(value * yieldPercent / 100.0);
    }

    /** 按 weight 加权抽取;总权重 <= 0 时回退首个(与 WorldMapService.selectWeightedDrop 一致)。 */
    public static DelveDrop weightedPick(List<DelveDrop> drops) {
        int total = drops.stream().mapToInt(DelveDrop::weight).sum();
        if (total <= 0) {
            return drops.get(0);
        }
        int cursor = ThreadLocalRandom.current().nextInt(total);
        for (DelveDrop drop : drops) {
            cursor -= drop.weight();
            if (cursor < 0) {
                return drop;
            }
        }
        return drops.get(drops.size() - 1);
    }
}
