package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_secret_run")
public class PlayerSecretRun {
    @TableId
    private Long id;
    private Long playerId;
    private String realmCode;
    private Long nodeId;
    private Integer currentStep;
    private Integer pendingStep;
    private String battleRoomId;
    private String status;
    private String rewardsJson;
    private LocalDateTime expiresAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
