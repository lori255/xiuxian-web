package com.xiuxian.game.sky.service;

public record SkyPhenomenonEffect(
        String phenomenonCode,
        String type,
        String element,
        String professionCode,
        String itemTag,
        Integer percent,
        Integer extraCount
) {
}
