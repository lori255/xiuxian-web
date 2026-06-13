package com.xiuxian.game.world.service.delve;

/** 探幽产出原型的入参掉落引用:节点 GATHER 掉落表中的一项(物品 + 权重)。 */
public record DelveDrop(String itemCode, String itemName, int weight) {
}
