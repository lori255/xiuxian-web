package com.xiuxian.game.longtask.dto;

import java.util.List;

public record LongTaskListResponse(
        List<LongTaskTemplateResponse> templates,
        List<PlayerLongTaskResponse> tasks
) {
}
