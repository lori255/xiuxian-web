package com.xiuxian.game.auction.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("auction_pool_item")
public class AuctionPoolItem {
    @TableId
    private Long id;
    private Long itemTemplateId;
    private Integer quantity;
    private Integer startPrice;
    private Integer weight;
    private String minRealm;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
