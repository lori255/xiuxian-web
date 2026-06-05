package com.xiuxian.game.worldboss.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_boss_spawn")
public class WorldBossSpawn {
    @TableId
    private Long id;
    private String bossCode;
    private String status;
    private Long maxHp;
    private Long remainingHp;
    private LocalDateTime startedAt;
    private LocalDateTime endsAt;
    private LocalDateTime defeatedAt;
    private Long killerPlayerId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
