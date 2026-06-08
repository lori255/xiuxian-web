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
    /** 当前待决策的复杂事件模板ID；非空表示探幽挂起，必须先决策才能继续深入/收手。 */
    private Long pendingEventId;
    /** 待决策事件的选项快照（防模板变更），JSON 数组。 */
    private String pendingEventChoicesJson;
    private LocalDateTime startedAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiresAt;
}
