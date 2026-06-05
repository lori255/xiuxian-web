package com.xiuxian.game.longtask.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_long_task")
public class PlayerLongTask {
    @TableId
    private Long id;
    private Long playerId;
    private String templateCode;
    private String status;
    private String slotType;
    private String durationTier;
    private String costJson;
    private String rewardJson;
    private LocalDateTime startedAt;
    private LocalDateTime finishAt;
    private LocalDateTime claimedAt;
    private LocalDateTime canceledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
