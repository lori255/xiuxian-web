package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_intel")
public class PlayerIntel {
    @TableId
    private Long id;
    private Long playerId;
    private String intelType;
    private String sourceType;
    private String sourceId;
    private String title;
    private String contentJson;
    private String visibility;
    private String routeTarget;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
