package com.xiuxian.game.market.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("market_listing")
public class MarketListing {
    @TableId
    private Long id;
    private Long sellerPlayerId;
    private Long buyerPlayerId;
    private Long itemTemplateId;
    private Integer quantity;
    private Long unitPrice;
    private Long estimateUnitPrice;
    private Integer taxRatePercent;
    private Long taxAmount;
    private String status;
    private LocalDateTime listedAt;
    private LocalDateTime soldAt;
    private LocalDateTime canceledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Version
    private Integer version;
}
