package com.xiuxian.game.world.service.delve;

/**
 * 探幽地形规则修饰:在产出原型之上叠加节点特有的"地形规则"(塌方、连胜、毒雾等)。
 * 以后处理方式作用于原型产出结果,可独立测试、可组合。新增修饰 = 新增一个实现,无需改 WorldMapService。
 */
public interface DelveModifier {

    /** 本修饰是否适用于该上下文(通常按 node_type 判断)。 */
    boolean appliesTo(DelveContext ctx);

    /** 在原型产出 base 之上施加修饰,返回修饰后的结果。 */
    DelveStepResult apply(DelveStepResult base, DelveContext ctx);
}
