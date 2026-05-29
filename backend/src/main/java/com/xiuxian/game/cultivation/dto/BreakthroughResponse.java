package com.xiuxian.game.cultivation.dto;

import com.xiuxian.game.player.dto.PlayerProfileResponse;
import java.util.List;

public record BreakthroughResponse(boolean success, String event, List<String> narrative, PlayerProfileResponse player) {
}
