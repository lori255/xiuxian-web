package com.xiuxian.game.spiritroot.dto;

import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record SpiritRootChangeResponse(
        String fromRoot,
        String fromRootName,
        String toRoot,
        String toRootName,
        String message,
        List<String> consumed,
        PlayerProfileResponse profile
) {
}
