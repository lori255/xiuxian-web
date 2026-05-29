package com.xiuxian.game.facility.dto;

import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record FacilityActionResponse(
        FacilityResponse facility,
        PlayerProfileResponse player,
        List<String> messages
) {
}
