package com.xiuxian.game.world.service.delve;

import com.xiuxian.game.meta.service.GameConfigService;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/** 搏稀有:多数层小额保底,低概率(随深度上升)爆"稀有位"(灵石 + 额外材料)。当日衰减平缓,鼓励搏一把。 */
@Component
public class JackpotArchetype implements DelveArchetype {

    private final GameConfigService config;

    public JackpotArchetype(GameConfigService config) {
        this.config = config;
    }

    @Override
    public String code() {
        return "JACKPOT";
    }

    @Override
    public int yieldPercent(int delvesDoneToday) {
        return DelveMath.curveAt(config.requiredIntList("world.delve.jackpot.yield"), delvesDoneToday);
    }

    @Override
    public DelveStepResult rollStep(DelveContext ctx) {
        int depth = ctx.depth();
        int yield = ctx.yieldPercent();
        int rareChance = config.intValue("world.delve.jackpot.rare_chance_percent", 8) + depth * 2;
        if (ctx.hasDrops() && ThreadLocalRandom.current().nextInt(100) < rareChance) {
            DelveDrop gather = rareSlot(ctx.drops());
            long stone = DelveMath.scale(config.intValue("world.delve.jackpot.rare_stone_per_depth", 30) * (long) depth, yield);
            int qty = Math.max(1, DelveMath.scale(2 + depth / 2, yield));
            return DelveStepResult.of("天降横财", "第 " + depth + " 层险中得宝：灵石 +" + stone + "、" + gather.itemName() + " x" + qty,
                    DelveMath.scale(12L + depth * 4L, yield), stone,
                    List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), qty)));
        }
        if (ctx.hasDrops() && ThreadLocalRandom.current().nextInt(100) < 40) {
            DelveDrop gather = DelveMath.weightedPick(ctx.drops());
            return DelveStepResult.of("险中取材", "第 " + depth + " 层于险地拾得" + gather.itemName() + " x1",
                    DelveMath.scale(5L + depth * 2L, yield), 0,
                    List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), 1)));
        }
        return DelveStepResult.of("步步惊心", "第 " + depth + " 层凶险逼人，你谨慎前行",
                DelveMath.scale(6L + depth * 2L, yield), 0, List.of());
    }

    @Override
    public DelveStepResult coreReward(DelveContext ctx) {
        int depth = ctx.maxDepth();
        int yield = ctx.yieldPercent();
        long stone = DelveMath.scale(60L + depth * 25L, yield);
        if (!ctx.hasDrops()) {
            return DelveStepResult.of("凶地夺宝", "你击破" + ctx.nodeDisplayName() + "最深处守御，获灵石 +" + stone,
                    DelveMath.scale(40L + depth * 8L, yield), stone, List.of());
        }
        DelveDrop gather = DelveMath.weightedPick(ctx.drops());
        int qty = Math.max(2, DelveMath.scale(3, yield));
        return DelveStepResult.of("凶地夺宝", "你击破" + ctx.nodeDisplayName() + "最深处守御，获灵石 +" + stone + "、" + gather.itemName() + " x" + qty,
                DelveMath.scale(40L + depth * 8L, yield), stone,
                List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), qty)));
    }

    private DelveDrop rareSlot(List<DelveDrop> drops) {
        if (drops.size() <= 1) {
            return DelveMath.weightedPick(drops);
        }
        return DelveMath.weightedPick(drops.subList(1, drops.size()));
    }
}
