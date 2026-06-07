package com.xiuxian.game.spiritroot.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("spirit_root_change_material")
public class SpiritRootChangeMaterial {
    @TableId
    private Long id;
    private Long changeConfigId;
    private Long itemTemplateId;
    private Integer quantity;
    private Integer sortOrder;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String itemCode;
}
