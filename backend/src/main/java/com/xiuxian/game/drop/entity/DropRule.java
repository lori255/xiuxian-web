package com.xiuxian.game.drop.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("drop_rule")
public class DropRule {
    @TableId
    private Long id;
    private String ownerType;
    private Long ownerId;
    private String ownerCode;
    private String name;
    private String dropMode;
    private String dropChannel;
    private Integer rollCountMin;
    private Integer rollCountMax;
    private Long conditionRuleGroupId;
    private Integer priority;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
