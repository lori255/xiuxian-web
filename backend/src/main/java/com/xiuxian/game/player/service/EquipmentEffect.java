package com.xiuxian.game.player.service;

public record EquipmentEffect(
        String slot,
        int hpBonus,
        int mpBonus,
        int attackBonus,
        int defenseBonus
) {
    public EquipmentEffect plus(EquipmentEffect other) {
        return new EquipmentEffect(
                slot == null || slot.isBlank() ? other.slot() : slot,
                hpBonus + other.hpBonus(),
                mpBonus + other.mpBonus(),
                attackBonus + other.attackBonus(),
                defenseBonus + other.defenseBonus()
        );
    }

    public static EquipmentEffect empty(String slot) {
        return new EquipmentEffect(slot, 0, 0, 0, 0);
    }
}
