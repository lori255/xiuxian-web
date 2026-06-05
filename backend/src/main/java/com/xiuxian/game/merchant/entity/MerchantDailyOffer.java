package com.xiuxian.game.merchant.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("merchant_daily_offer")
public class MerchantDailyOffer {
    @TableId
    private Long id;
    private Long merchantId;
    private Long itemTemplateId;
    private String offerType;
    private Long buyPrice;
    private Long sellPrice;
    private Long estimateUnitPrice;
    private Integer stockLimit;
    private Integer remainingStock;
    private LocalDate refreshDate;
    private Integer rarityWeight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
