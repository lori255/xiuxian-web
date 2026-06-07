package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_teleport_log")
public class PlayerTeleportLog {
    @TableId
    private Long id;
    private Long playerId;
    private Long fromNodeId;
    private Long toNodeId;
    private Integer spiritStoneCost;
    private LocalDateTime teleportedAt;
}
