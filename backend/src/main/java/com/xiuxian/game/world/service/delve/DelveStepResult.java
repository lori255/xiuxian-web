package com.xiuxian.game.world.service.delve;

import java.util.List;

/** 探幽产出原型一步(或核心)的产出结果。 */
public record DelveStepResult(String title, String detail, long exp, long spiritStone, List<DelveStepItem> items) {

    public static DelveStepResult of(String title, String detail, long exp, long spiritStone, List<DelveStepItem> items) {
        return new DelveStepResult(title, detail, exp, spiritStone, items == null ? List.of() : items);
    }
}
