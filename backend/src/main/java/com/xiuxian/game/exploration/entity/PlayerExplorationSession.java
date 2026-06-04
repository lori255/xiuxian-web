package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_exploration_session")
public class PlayerExplorationSession {
    @TableId
    private Long id;
    private Long playerId;
    private Long regionId;
    private Long nodeId;
    private String terrainType;
    private String nodeContextJson;
    private String supplySnapshotJson;
    private Long eventTemplateId;
    private String status;
    private String selectedChoice;
    private String resultJson;
    private LocalDateTime expiresAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
