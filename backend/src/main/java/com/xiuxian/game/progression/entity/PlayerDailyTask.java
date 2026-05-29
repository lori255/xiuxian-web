package com.xiuxian.game.progression.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_daily_task")
public class PlayerDailyTask {
    @TableId
    private Long id;
    private Long playerId;
    private String taskCode;
    private Integer progress;
    private Integer claimed;
    private LocalDate taskDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
