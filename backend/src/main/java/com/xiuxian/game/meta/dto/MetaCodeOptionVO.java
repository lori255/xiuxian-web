package com.xiuxian.game.meta.dto;

public record MetaCodeOptionVO(
        String category,
        String code,
        String name,
        String description,
        int sortOrder
) {
}
