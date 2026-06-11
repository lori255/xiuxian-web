package com.xiuxian.game.worldboss.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_boss_reward_tier")
public class WorldBossRewardTier {
    @TableId
    private Long id;
    private Long bossTemplateId;
    private String bossCode;
    private String tierCode;
    private String label;
    private Long minDamage;
    private BigDecimal minPercent;
    private Long rewardRuleId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
