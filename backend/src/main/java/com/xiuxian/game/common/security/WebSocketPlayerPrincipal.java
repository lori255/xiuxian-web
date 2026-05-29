package com.xiuxian.game.common.security;

import java.security.Principal;

public record WebSocketPlayerPrincipal(Long playerId) implements Principal {

    @Override
    public String getName() {
        return String.valueOf(playerId);
    }
}
