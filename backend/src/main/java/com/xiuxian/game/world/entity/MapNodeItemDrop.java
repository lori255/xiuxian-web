package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("map_node_item_drop")
public class MapNodeItemDrop {
    @TableId
    private Long id;
    private Long mapNodeId;
    private Long itemTemplateId;
    private String dropType;
    private Integer quantityMin;
    private Integer quantityMax;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String itemCode;
    @TableField(exist = false)
    private String itemName;
    @TableField(exist = false)
    private String nodeName;
}
