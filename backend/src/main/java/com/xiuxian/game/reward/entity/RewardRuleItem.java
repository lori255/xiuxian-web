package com.xiuxian.game.reward.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("reward_rule_item")
public class RewardRuleItem {
    @TableId
    private Long id;
    private Long rewardRuleId;
    private String targetType;
    private Long targetId;
    private String targetCode;
    private Integer quantityMin;
    private Integer quantityMax;
    private String bindType;
    private Long conditionRuleGroupId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
