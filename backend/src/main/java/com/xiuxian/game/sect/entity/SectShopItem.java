package com.xiuxian.game.sect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("sect_shop_item")
public class SectShopItem {
    @TableId
    private Long id;
    private Integer sectLevelRequired;
    private Long itemTemplateId;
    private Long costContribution;
    private Integer weeklyLimit;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
