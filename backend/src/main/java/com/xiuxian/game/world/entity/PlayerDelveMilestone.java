package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_delve_milestone")
public class PlayerDelveMilestone {
    @TableId
    private Long id;
    private Long playerId;
    private Long nodeId;
    private String milestoneType;
    private LocalDateTime claimedAt;
}
