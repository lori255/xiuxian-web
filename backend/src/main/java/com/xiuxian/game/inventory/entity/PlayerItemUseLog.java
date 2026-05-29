package com.xiuxian.game.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_item_use_log")
public class PlayerItemUseLog {
    @TableId
    private Long id;
    private Long playerId;
    private Long itemTemplateId;
    private Integer quantity;
    private String effectResultJson;
    private LocalDateTime createdAt;
}
