package com.xiuxian.game.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("item_template")
public class ItemTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String itemType;
    private String rarity;
    private String realmRequired;
    private String effectJson;
    private String sourceText;
    private String description;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
