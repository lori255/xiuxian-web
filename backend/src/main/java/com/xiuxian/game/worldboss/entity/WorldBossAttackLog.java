package com.xiuxian.game.worldboss.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_boss_attack_log")
public class WorldBossAttackLog {
    @TableId
    private Long id;
    private Long spawnId;
    private Long playerId;
    private String battleRoomId;
    private Long damage;
    private Long bossRemainingHp;
    private Integer settled;
    private LocalDateTime createdAt;
}
