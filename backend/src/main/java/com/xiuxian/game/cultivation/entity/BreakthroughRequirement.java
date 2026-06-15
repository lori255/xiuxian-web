package com.xiuxian.game.cultivation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("breakthrough_requirement")
public class BreakthroughRequirement {
    @TableId
    private Long id;
    private String sourceRealm;
    private Integer minRealmLevel;
    private Long itemTemplateId;
    private Integer quantity;
    private Integer sortOrder;
    private String status;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String itemCode;
}
