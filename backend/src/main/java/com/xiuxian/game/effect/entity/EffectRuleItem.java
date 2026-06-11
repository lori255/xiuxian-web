package com.xiuxian.game.effect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("effect_rule_item")
public class EffectRuleItem {
    @TableId
    private Long id;
    private Long effectRuleId;
    private String effectType;
    private String statKey;
    private String valueType;
    private Integer valueAmount;
    private Integer percentValue;
    private Integer durationRounds;
    private String targetType;
    private String targetCode;
    private Long conditionRuleGroupId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
