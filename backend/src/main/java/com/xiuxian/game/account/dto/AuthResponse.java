package com.xiuxian.game.account.dto;

import com.xiuxian.game.player.dto.PlayerProfileResponse;

public record AuthResponse(String token, PlayerProfileResponse player) {
}
