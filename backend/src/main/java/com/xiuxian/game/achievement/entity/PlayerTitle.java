package com.xiuxian.game.achievement.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_title")
public class PlayerTitle {
    @TableId
    private Long id;
    private Long playerId;
    private String titleCode;
    private Integer equipped;
    private LocalDateTime acquiredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
