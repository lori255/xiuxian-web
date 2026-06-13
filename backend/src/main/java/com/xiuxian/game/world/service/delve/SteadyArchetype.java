package com.xiuxian.game.world.service.delve;

import com.xiuxian.game.meta.service.GameConfigService;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/**
 * 稳产管饱:多次小额、低方差、量大单价低。缺基础料就稳刷,当日衰减明显。
 * 行为逐项复刻原 WorldMapService.rollDelveEvent(55/25/22/8 权重)、coreBoon 与全局衰减曲线,
 * 作为产出原型框架的"零行为变化"安全垫。
 */
@Component
public class SteadyArchetype implements DelveArchetype {

    private final GameConfigService config;

    public SteadyArchetype(GameConfigService config) {
        this.config = config;
    }

    @Override
    public String code() {
        return "STEADY";
    }

    @Override
    public int yieldPercent(int delvesDoneToday) {
        List<Integer> curve = config.requiredIntList("world.delve.daily_yield");
        return curve.get(Math.min(Math.max(0, delvesDoneToday), curve.size() - 1));
    }

    @Override
    public DelveStepResult rollStep(DelveContext ctx) {
        int depth = ctx.depth();
        int yield = ctx.yieldPercent();
        int wResource = ctx.hasDrops() ? 55 : 0;
        int wClue = 25;
        int wEmpty = 22;
        int wWindfall = ctx.hasDrops() ? 8 : 0;
        int roll = ThreadLocalRandom.current().nextInt(wResource + wClue + wEmpty + wWindfall);
        if (roll < wResource) {
            DelveDrop gather = DelveMath.weightedPick(ctx.drops());
            int qty = Math.max(1, DelveMath.scale(Math.min(3, 1 + depth / 2), yield));
            return DelveStepResult.of("采得灵材", "在第 " + depth + " 层采得" + gather.itemName() + " x" + qty,
                    DelveMath.scale(6L + depth * 2L, yield), 0,
                    List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), qty)));
        }
        roll -= wResource;
        if (roll < wClue) {
            return DelveStepResult.of("察觉线索", "第 " + depth + " 层留意到一条地脉线索，修为微长",
                    DelveMath.scale(10L + depth * 3L, yield), 0, List.of());
        }
        roll -= wClue;
        if (roll < wEmpty) {
            return DelveStepResult.of("一无所获", "第 " + depth + " 层空寂无物，唯余更深的去路",
                    DelveMath.scale(3L, yield), 0, List.of());
        }
        DelveDrop gather = DelveMath.weightedPick(ctx.drops());
        long stone = DelveMath.scale(20L + depth * 10L, yield);
        int qty = Math.max(1, DelveMath.scale(2, yield));
        return DelveStepResult.of("奇遇", "第 " + depth + " 层得一处秘藏：灵石 +" + stone + "、" + gather.itemName() + " x" + qty,
                DelveMath.scale(15L + depth * 3L, yield), stone,
                List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), qty)));
    }

    @Override
    public DelveStepResult coreReward(DelveContext ctx) {
        int depth = ctx.maxDepth();
        int yield = ctx.yieldPercent();
        long stone = DelveMath.scale(40L + depth * 15L, yield);
        if (!ctx.hasDrops()) {
            return DelveStepResult.of("贯通核心", "你贯通" + ctx.nodeDisplayName() + "核心，获灵石 +" + stone,
                    DelveMath.scale(30L + depth * 5L, yield), stone, List.of());
        }
        DelveDrop gather = ctx.drops().get(0);
        int qty = Math.max(1, DelveMath.scale(3, yield));
        return DelveStepResult.of("贯通核心", "你贯通" + ctx.nodeDisplayName() + "核心，获灵石 +" + stone + "、" + gather.itemName() + " x" + qty,
                DelveMath.scale(30L + depth * 5L, yield), stone,
                List.of(new DelveStepItem(gather.itemCode(), gather.itemName(), qty)));
    }
}
