package com.xiuxian.game.battle.model;

public record BattleSupply(
        Long itemTemplateId,
        String code,
        String name,
        String supplyType,
        Integer quantity,
        Boolean consumed
) {
    public BattleSupply consumedCopy() {
        return new BattleSupply(itemTemplateId, code, name, supplyType, quantity, true);
    }
}
