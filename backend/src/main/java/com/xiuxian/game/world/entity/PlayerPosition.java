package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_position")
public class PlayerPosition {
    @TableId
    private Long playerId;
    private Long tileId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long currentNodeId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long destinationNodeId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long destinationTileId;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime travelStartedAt;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime travelArriveAt;
    private LocalDateTime lastMovedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
