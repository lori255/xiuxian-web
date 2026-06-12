package com.xiuxian.game.natal.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_natal_artifact")
public class PlayerNatalArtifact {
    @TableId
    private Long playerId;
    private String artifactCode;
    private Integer stage;
    private Integer failStreak;
    private Integer dormant;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime forgedAt;
    private LocalDateTime updatedAt;
}
