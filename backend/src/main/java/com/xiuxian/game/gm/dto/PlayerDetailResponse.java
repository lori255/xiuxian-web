package com.xiuxian.game.gm.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PlayerDetailResponse(
        Long id,
        String username,
        String nickname,
        String role,
        String banStatus,
        String spiritRoot,
        String realm,
        Integer realmLevel,
        Long exp,
        Integer hp,
        Integer maxHp,
        Integer mp,
        Integer maxMp,
        Integer attack,
        Integer defense,
        Long spiritStone,
        String cultivationStatus,
        LocalDateTime cultivationStartedAt,
        LocalDateTime lastOnlineAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<PlayerItemSummary> items,
        List<RewardRecordSummary> recentRewards,
        List<BanRecordSummary> banRecords
) {
}
