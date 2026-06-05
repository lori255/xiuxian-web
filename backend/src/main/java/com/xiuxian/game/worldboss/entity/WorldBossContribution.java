package com.xiuxian.game.worldboss.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_boss_contribution")
public class WorldBossContribution {
    @TableId
    private Long id;
    private Long spawnId;
    private Long playerId;
    private Long damage;
    private Integer attackCount;
    private LocalDateTime lastAttackAt;
    private Integer rewardClaimed;
    private String claimedTier;
    private LocalDateTime rewardClaimedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
