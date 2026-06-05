package com.xiuxian.game.worldboss.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_boss_template")
public class WorldBossTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String realm;
    private Long maxHp;
    private Integer attack;
    private Integer defense;
    private Integer durationHours;
    private Integer attackCooldownSeconds;
    private Long npcTemplateId;
    private String contributionRewardJson;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
