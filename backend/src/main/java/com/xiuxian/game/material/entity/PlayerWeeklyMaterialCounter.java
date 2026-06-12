package com.xiuxian.game.material.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_weekly_material_counter")
public class PlayerWeeklyMaterialCounter {
    @TableId
    private Long id;
    private Long playerId;
    private String weekKey;
    private String counterType;
    private Integer count;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
