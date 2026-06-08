package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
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

    // 需要能够被设置为 null（跨天重置时清空冷却时间），所以必须使用 ALWAYS 策略
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime nextAvailableAt;

    // 需要能够被设置为 null（跨天重置时清空情报），所以必须使用 ALWAYS 策略
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long intelRegionId;

    private Integer intelRiskReduction;
    private String intelRewardHint;

    // 需要能够被设置为 null（跨天重置时清空情报过期时间），所以必须使用 ALWAYS 策略
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime intelExpiresAt;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
