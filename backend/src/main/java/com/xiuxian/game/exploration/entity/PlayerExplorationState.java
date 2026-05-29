package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_exploration_state")
public class PlayerExplorationState {
    @TableId
    private Long playerId;
    private LocalDate stateDate;
    private Integer dailyLimit;
    private Integer usedCount;
    private LocalDateTime nextAvailableAt;
    private Long intelRegionId;
    private Integer intelRiskReduction;
    private String intelRewardHint;
    private LocalDateTime intelExpiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
