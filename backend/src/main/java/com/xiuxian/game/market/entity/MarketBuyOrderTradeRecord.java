package com.xiuxian.game.market.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("market_buy_order_trade_record")
public class MarketBuyOrderTradeRecord {
    @TableId
    private Long id;
    private Long buyOrderId;
    private Long buyerPlayerId;
    private Long sellerPlayerId;
    private Long itemTemplateId;
    private Integer quantity;
    private Long unitPrice;
    private Long totalPrice;
    private Integer taxRatePercent;
    private Long taxAmount;
    private Long sellerIncome;
    private LocalDateTime createdAt;
}
