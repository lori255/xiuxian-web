package com.xiuxian.game.cost.model;

import java.util.List;

public record CostConsumeSummary(List<String> messages) {
    public CostConsumeSummary {
        messages = messages == null ? List.of() : List.copyOf(messages);
    }
}
