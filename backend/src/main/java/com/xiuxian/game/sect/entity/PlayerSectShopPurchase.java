package com.xiuxian.game.sect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_sect_shop_purchase")
public class PlayerSectShopPurchase {
    @TableId
    private Long id;
    private Long playerId;
    private Long sectId;
    private Long shopItemId;
    private LocalDate weekStart;
    private Integer quantity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
