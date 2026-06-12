package com.xiuxian.game.gm.dto;

public record GmGrantRewardResponse(
        boolean success,
        String message,
        Long exp,
        Long spiritStone,
        java.util.List<String> items
) {
}
