package com.xiuxian.game.exploration.dto;

import java.util.List;

public record ExploreRequest(Long regionId, List<String> supplyCodes, String eventCode) {
}
