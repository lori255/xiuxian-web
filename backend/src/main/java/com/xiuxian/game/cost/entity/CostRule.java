package com.xiuxian.game.cost.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("cost_rule")
public class CostRule {
    @TableId
    private Long id;
    private String ownerType;
    private Long ownerId;
    private String ownerCode;
    private String name;
    private String costMode;
    private Long conditionRuleGroupId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
