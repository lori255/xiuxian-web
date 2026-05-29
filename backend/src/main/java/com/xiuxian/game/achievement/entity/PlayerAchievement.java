package com.xiuxian.game.achievement.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_achievement")
public class PlayerAchievement {
    @TableId
    private Long id;
    private Long playerId;
    private String achievementCode;
    private Integer progress;
    private Integer completed;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
