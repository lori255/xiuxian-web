package com.xiuxian.game.drop.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("drop_rule_item")
public class DropRuleItem {
    @TableId
    private Long id;
    private Long dropRuleId;
    private String targetType;
    private Long targetId;
    private String targetCode;
    private BigDecimal probability;
    private Integer weight;
    private Integer quantityMin;
    private Integer quantityMax;
    private Integer guaranteeAfter;
    private String realmMin;
    private String realmMax;
    private String bindType;
    private Long conditionRuleGroupId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
