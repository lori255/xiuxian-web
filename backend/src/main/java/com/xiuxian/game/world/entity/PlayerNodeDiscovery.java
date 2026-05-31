package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_node_discovery")
public class PlayerNodeDiscovery {
    @TableId
    private Long playerId;
    private Long nodeId;
    private String discoveryLevel;
    private Integer exploreDepth;
    private String unlockSource;
    private LocalDateTime discoveredAt;
    private LocalDateTime lastVisitedAt;
    private LocalDateTime updatedAt;
}
