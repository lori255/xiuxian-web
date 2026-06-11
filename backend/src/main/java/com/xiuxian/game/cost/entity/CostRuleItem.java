package com.xiuxian.game.cost.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("cost_rule_item")
public class CostRuleItem {
    @TableId
    private Long id;
    private Long costRuleId;
    private String targetType;
    private Long targetId;
    private String targetCode;
    private Integer quantity;
    private String bindType;
    private Long conditionRuleGroupId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
