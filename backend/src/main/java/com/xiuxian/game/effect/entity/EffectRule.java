package com.xiuxian.game.effect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("effect_rule")
public class EffectRule {
    @TableId
    private Long id;
    private String ownerType;
    private Long ownerId;
    private String ownerCode;
    private String name;
    private String effectScope;
    private String effectMode;
    private Long conditionRuleGroupId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
