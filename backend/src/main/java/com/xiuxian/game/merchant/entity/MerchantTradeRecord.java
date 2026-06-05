package com.xiuxian.game.merchant.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("merchant_trade_record")
public class MerchantTradeRecord {
    @TableId
    private Long id;
    private Long playerId;
    private Long merchantId;
    private Long offerId;
    private Long itemTemplateId;
    private String tradeType;
    private Integer quantity;
    private Long unitPrice;
    private Long totalPrice;
    private Long estimateUnitPrice;
    private LocalDateTime createdAt;
}
