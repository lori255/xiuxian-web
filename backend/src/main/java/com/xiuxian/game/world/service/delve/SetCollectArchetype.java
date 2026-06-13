package com.xiuxian.game.world.service.delve;

import com.xiuxian.game.meta.service.GameConfigService;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/** 集碎片:逐层高概率稳掉碎片材料(取节点 GATHER 掉落表首项作碎片),为"集齐兑换"供料。 */
@Component
public class SetCollectArchetype implements DelveArchetype {

    private final GameConfigService config;

    public SetCollectArchetype(GameConfigService config) {
        this.config = config;
    }

    @Override
    public String code() {
        return "SET_COLLECT";
    }

    @Override
    public int yieldPercent(int delvesDoneToday) {
        List<Integer> curve = config.requiredIntList("world.delve.set_collect.yield");
        return curve.get(Math.min(Math.max(0, delvesDoneToday), curve.size() - 1));
    }

    @Override
    public DelveStepResult rollStep(DelveContext ctx) {
        int depth = ctx.depth();
        int yield = ctx.yieldPercent();
        if (ctx.hasDrops() && ThreadLocalRandom.current().nextInt(100) < 70) {
            DelveDrop fragment = ctx.drops().get(0); // 约定:掉落表首项为碎片
            return DelveStepResult.of("拾得残片", "第 " + depth + " 层拾得" + fragment.itemName() + " x1",
                    DelveMath.scale(7L + depth * 2L, yield), 0,
                    List.of(new DelveStepItem(fragment.itemCode(), fragment.itemName(), 1)));
        }
        return DelveStepResult.of("断简残痕", "第 " + depth + " 层只余残痕，修为微长",
                DelveMath.scale(9L + depth * 3L, yield), 0, List.of());
    }

    @Override
    public DelveStepResult coreReward(DelveContext ctx) {
        int depth = ctx.maxDepth();
        int yield = ctx.yieldPercent();
        long stone = DelveMath.scale(40L + depth * 12L, yield);
        if (!ctx.hasDrops()) {
            return DelveStepResult.of("拓全残碑", "你于" + ctx.nodeDisplayName() + "拓全一段残碑：灵石 +" + stone,
                    DelveMath.scale(30L + depth * 6L, yield), stone, List.of());
        }
        DelveDrop fragment = ctx.drops().get(0);
        int qty = Math.max(2, DelveMath.scale(3, yield));
        return DelveStepResult.of("拓全残碑", "你于" + ctx.nodeDisplayName() + "拓全残碑：灵石 +" + stone + "、" + fragment.itemName() + " x" + qty,
                DelveMath.scale(30L + depth * 6L, yield), stone,
                List.of(new DelveStepItem(fragment.itemCode(), fragment.itemName(), qty)));
    }
}
