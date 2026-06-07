package com.xiuxian.game.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_item")
public class PlayerItem {
    @TableId
    private Long id;
    private Long playerId;
    private Long itemTemplateId;
    private Integer quantity;
    private String bindStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Version
    private Integer version;
}
