package com.xiuxian.game.gm.dto;

public record UpdatePlayerProfileRequest(
        String nickname,
        String realm,
        Integer realmLevel,
        Long exp,
        Long spiritStone,
        Integer hp,
        Integer mp,
        Integer attack,
        Integer defense,
        String reason
) {
}
