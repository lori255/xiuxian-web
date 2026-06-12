package com.xiuxian.game.tower.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_tower_progress")
public class PlayerTowerProgress {
    @TableId
    private Long id;
    private Long playerId;
    private String weekKey;
    private Integer highestFloor;
    private Integer previousHighestFloor;
    private Integer sweepUsed;
    private Integer weeklyRewardClaimed;
    private LocalDateTime updatedAt;
}
