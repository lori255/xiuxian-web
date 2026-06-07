package com.xiuxian.game.sect.dto;

import java.util.List;

public record SectOverviewResponse(
        SectResponse sect,
        SectMemberResponse me,
        List<SectMemberResponse> members,
        int dailyTaskLimit
) {
}
