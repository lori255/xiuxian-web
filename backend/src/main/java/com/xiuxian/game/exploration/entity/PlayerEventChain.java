package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_event_chain")
public class PlayerEventChain {
    @TableId
    private Long id;
    private Long playerId;
    private Long nodeId;
    private Long tileId;
    private String chainCode;
    private Integer currentStep;
    private String status;
    private String stateJson;
    private String discoveredCluesJson;
    private LocalDateTime expiresAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
