package com.xiuxian.game.chat.service;

public record ChatPresenceChangedEvent(Long playerId, boolean online) {
}
