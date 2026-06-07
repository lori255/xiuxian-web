package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("exploration_supply_template")
public class ExplorationSupplyTemplate {
    @TableId
    private Long id;
    private Long itemTemplateId;
    private String effectCode;
    private Integer riskReduction;
    private Integer maxQuantity;
    private Integer sortOrder;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String itemCode;
    @TableField(exist = false)
    private String itemName;
}
