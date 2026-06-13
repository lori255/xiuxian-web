package com.xiuxian.game.world.service.delve;

import com.xiuxian.game.meta.service.GameConfigService;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/** 灵机波动:基础同稳产,但当日天象顺时整体产出抬升(上限受控);鼓励"看今天哪张图开"。 */
@Component
public class DynamicArchetype implements DelveArchetype {

    private final GameConfigService config;

    public DynamicArchetype(GameConfigService config) {
        this.config = config;
    }

    @Override
    public String code() {
        return "DYNAMIC";
    }

    @Override
    public int yieldPercent(int delvesDoneToday) {
        List<Integer> curve = config.requiredIntList("world.delve.dynamic.yield");
        return curve.get(Math.min(Math.max(0, delvesDoneToday), curve.size() - 1));
    }

    @Override
    public DelveStepResult rollStep(DelveContext ctx) {
        int depth = ctx.depth();
        int bonusCap = config.intValue("world.delve.dynamic.sky_bonus_percent", 20);
        int skyBonus = Math.max(0, Math.min(bonusCap, ctx.skyComplexEventPercent()));
        int effYield = ctx.yieldPercent() + skyBonus;
        if (ctx.hasDrops() && ThreadLocalRandom.current().nextInt(100) < 55) {
            DelveDrop gather = DelveMath.weightedPick(ctx.drops());
            int qty = Math.max(1, DelveMath.scale(Math.min(3, 1 + depth / 2), effYield));
            return DelveStepResult.of("应时而获", "第 " + depth + " 层顺灵机采得" + gather.itemName() + " x" + qty,
                    DelveMath.scale(6L + depth * 2L, effYield), 0,
                    List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), qty)));
        }
        return DelveStepResult.of("灵机流转", "第 " + depth + " 层灵机浮动，修为微长",
                DelveMath.scale(8L + depth * 3L, effYield), 0, List.of());
    }

    @Override
    public DelveStepResult coreReward(DelveContext ctx) {
        int depth = ctx.maxDepth();
        int yield = ctx.yieldPercent();
        long stone = DelveMath.scale(45L + depth * 15L, yield);
        if (!ctx.hasDrops()) {
            return DelveStepResult.of("汇聚灵机", "你于" + ctx.nodeDisplayName() + "汇聚当日灵机：灵石 +" + stone,
                    DelveMath.scale(35L + depth * 6L, yield), stone, List.of());
        }
        DelveDrop gather = ctx.drops().get(0);
        int qty = Math.max(1, DelveMath.scale(2, yield));
        return DelveStepResult.of("汇聚灵机", "你于" + ctx.nodeDisplayName() + "汇聚灵机：灵石 +" + stone + "、" + gather.itemName() + " x" + qty,
                DelveMath.scale(35L + depth * 6L, yield), stone,
                List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), qty)));
    }
}
