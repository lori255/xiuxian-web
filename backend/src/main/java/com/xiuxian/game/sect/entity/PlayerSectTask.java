package com.xiuxian.game.sect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_sect_task")
public class PlayerSectTask {
    @TableId
    private Long id;
    private Long playerId;
    private Long sectId;
    private String taskCode;
    private LocalDate taskDate;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
