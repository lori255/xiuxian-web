package com.xiuxian.game.spiritroot.dto;

import java.util.List;

public record SpiritRootOptionsResponse(
        String currentRoot,
        String currentRootName,
        List<SpiritRootOptionResponse> options
) {
}
