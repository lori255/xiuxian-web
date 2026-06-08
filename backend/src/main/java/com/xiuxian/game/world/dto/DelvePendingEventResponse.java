package com.xiuxian.game.world.dto;

import java.util.List;

/** 探幽中触发的待决策复杂事件，透出给前端渲染选项。 */
public record DelvePendingEventResponse(
        Long eventId,
        String code,
        String title,
        String description,
        List<DelveEventChoiceResponse> choices
) {
}
