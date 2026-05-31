package com.xiuxian.game.exploration.dto;

public record EventChainStartRequest(
        Long tileId,
        String chainCode
) {
}
