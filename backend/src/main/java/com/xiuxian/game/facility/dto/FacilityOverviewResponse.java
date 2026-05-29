package com.xiuxian.game.facility.dto;

import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record FacilityOverviewResponse(
        List<FacilityResponse> facilities,
        int cultivationBonusPercent,
        PlayerProfileResponse player
) {
}
