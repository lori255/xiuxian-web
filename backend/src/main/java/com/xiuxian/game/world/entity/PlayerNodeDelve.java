package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_node_delve")
public class PlayerNodeDelve {
    @TableId
    private Long id;
    private Long playerId;
    private Long nodeId;
    private Integer currentDepth;
    private Integer maxDepth;
    private String status;
    private Integer riskPercent;
    private Integer yieldPercent;
    private String pendingHaulJson;
    private String stateJson;
    private LocalDateTime startedAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiresAt;
}
