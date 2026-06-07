package com.xiuxian.game.market.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("market_buy_order")
public class MarketBuyOrder {
    @TableId
    private Long id;
    private Long buyerPlayerId;
    private Long sellerPlayerId;
    private Long itemTemplateId;
    private Integer quantity;
    private Long unitPrice;
    private Long estimateUnitPrice;
    private Integer taxRatePercent;
    private Long taxAmount;
    private Long escrowAmount;
    private String status;
    private String intentType;
    private String intentText;
    private LocalDateTime createdAt;
    private LocalDateTime filledAt;
    private LocalDateTime canceledAt;
    private LocalDateTime updatedAt;

    @Version
    private Integer version;
}
