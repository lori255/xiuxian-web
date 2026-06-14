package com.xiuxian.game.world.service.delve;

import com.xiuxian.game.meta.service.GameConfigService;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/** 矿洞塌方:MINE 节点低概率塌方,本层经验打折,但有几率在碎石中多刨得一份矿料(险中得矿)。 */
@Component
public class CaveInModifier implements DelveModifier {

    private final GameConfigService config;

    public CaveInModifier(GameConfigService config) {
        this.config = config;
    }

    @Override
    public boolean appliesTo(DelveContext ctx) {
        return ctx.node() != null && "MINE".equalsIgnoreCase(ctx.node().getNodeType());
    }

    @Override
    public DelveStepResult apply(DelveStepResult base, DelveContext ctx) {
        int chance = config.intValue("world.delve.mine.cave_in_percent", 18);
        if (ThreadLocalRandom.current().nextInt(100) >= chance) {
            return base;
        }
        long exp = Math.round(base.exp() * 0.6);
        List<DelveStepItem> items = base.items();
        String tail = "（矿道塌方，你勉力脱身";
        if (!items.isEmpty() && ThreadLocalRandom.current().nextInt(100) < 50) {
            DelveStepItem first = items.get(0);
            items = List.of(new DelveStepItem(first.code(), first.name(), first.quantity() + 1));
            tail += "，却在碎石中多刨得一份" + first.name();
        }
        tail += "）";
        return new DelveStepResult(base.title(), base.detail() + tail, exp, base.spiritStone(), items);
    }
}
