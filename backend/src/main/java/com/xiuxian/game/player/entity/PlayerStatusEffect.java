package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_status_effect")
public class PlayerStatusEffect {
    @TableId
    private Long id;
    private Long playerId;
    private String effectCode;
    private String effectName;
    private String effectType;
    private Integer stackCount;
    private Integer effectValue;
    private String sourceType;
    private String sourceId;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
