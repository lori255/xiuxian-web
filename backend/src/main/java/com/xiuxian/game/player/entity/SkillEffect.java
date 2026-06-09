package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("skill_effect")
public class SkillEffect {
    @TableId
    private Long id;
    private Long skillId;
    private String scope;
    private String triggerTiming;
    private String target;
    private String effectType;
    private String statKey;
    private Integer baseValue;
    private Integer valuePerLevel;
    private Integer percentValue;
    private Integer percentPerLevel;
    private Integer durationRounds;
    private Integer durationPerLevel;
    private Integer chancePercent;
    private Integer maxStacks;
    private Integer priority;
    private String description;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
