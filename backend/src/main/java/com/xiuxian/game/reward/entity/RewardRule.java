package com.xiuxian.game.reward.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("reward_rule")
public class RewardRule {
    @TableId
    private Long id;
    private String ownerType;
    private Long ownerId;
    private String ownerCode;
    private String name;
    private String rewardMode;
    private Long conditionRuleGroupId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
