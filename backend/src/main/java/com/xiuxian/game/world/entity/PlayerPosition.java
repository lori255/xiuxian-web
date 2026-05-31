package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_position")
public class PlayerPosition {
    @TableId
    private Long playerId;
    private Long tileId;
    private Long currentNodeId;
    private LocalDateTime lastMovedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
