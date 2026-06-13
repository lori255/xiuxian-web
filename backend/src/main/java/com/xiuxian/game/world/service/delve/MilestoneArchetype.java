package com.xiuxian.game.world.service.delve;

import com.xiuxian.game.meta.service.GameConfigService;
import java.util.List;
import org.springframework.stereotype.Component;

/** 进度/打卡:逐层产出克制,核心一次性大奖。重复价值低、首通价值高。 */
@Component
public class MilestoneArchetype implements DelveArchetype {

    private final GameConfigService config;

    public MilestoneArchetype(GameConfigService config) {
        this.config = config;
    }

    @Override
    public String code() {
        return "MILESTONE";
    }

    @Override
    public int yieldPercent(int delvesDoneToday) {
        List<Integer> curve = config.requiredIntList("world.delve.milestone.yield");
        return curve.get(Math.min(Math.max(0, delvesDoneToday), curve.size() - 1));
    }

    @Override
    public DelveStepResult rollStep(DelveContext ctx) {
        int depth = ctx.depth();
        int yield = ctx.yieldPercent();
        return DelveStepResult.of("试炼推进", "第 " + depth + " 层试炼，你稳步逼近核心",
                DelveMath.scale(8L + depth * 2L, yield), 0, List.of());
    }

    @Override
    public DelveStepResult coreReward(DelveContext ctx) {
        int depth = ctx.maxDepth();
        int yield = ctx.yieldPercent();
        long stone = DelveMath.scale(120L + depth * 30L, yield);
        if (!ctx.hasDrops()) {
            return DelveStepResult.of("通关首功", "你通关" + ctx.nodeDisplayName() + "，获门票级奖励：灵石 +" + stone,
                    DelveMath.scale(80L + depth * 10L, yield), stone, List.of());
        }
        DelveDrop gather = ctx.drops().get(0);
        int qty = Math.max(2, DelveMath.scale(3, yield));
        return DelveStepResult.of("通关首功", "你通关" + ctx.nodeDisplayName() + "：灵石 +" + stone + "、" + gather.itemName() + " x" + qty,
                DelveMath.scale(80L + depth * 10L, yield), stone,
                List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), qty)));
    }
}
