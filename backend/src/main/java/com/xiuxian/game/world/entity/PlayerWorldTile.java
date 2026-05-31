package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_world_tile")
public class PlayerWorldTile {
    @TableId
    private Long id;
    private Long playerId;
    private Long tileId;
    private String fogLevel;
    private LocalDateTime firstDiscoveredAt;
    private LocalDateTime fullyExploredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
