package com.xiuxian.game.world.service.delve;

/**
 * 探幽产出原型策略。决定一张地图"产什么、怎么产、产出节奏"。
 * 每个实现是 Spring 组件,由 {@link DelveArchetypeRegistry} 按节点解析分发。
 */
public interface DelveArchetype {

    /** 原型代码,大写,如 "STEADY"。用于注册表索引与节点解析。 */
    String code();

    /** 单层产出。 */
    DelveStepResult rollStep(DelveContext ctx);

    /** 抵达核心/最深层的产出。 */
    DelveStepResult coreReward(DelveContext ctx);

    /** 当日第 delvesDoneToday 次(0 基)探幽该节点时的产出系数(百分比)。 */
    int yieldPercent(int delvesDoneToday);

    /** 在基础复杂事件触发率上做调整;默认不变。 */
    default int complexEventChance(int baseChance, DelveContext ctx) {
        return baseChance;
    }
}
