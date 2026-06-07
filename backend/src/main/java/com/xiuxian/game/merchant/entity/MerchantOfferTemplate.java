package com.xiuxian.game.merchant.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("merchant_offer_template")
public class MerchantOfferTemplate {
    @TableId
    private Long id;
    private Long merchantId;
    private Long itemTemplateId;
    private String offerType;
    private String poolCode;
    private Integer poolChancePercent;
    private Integer stockLimit;
    private Integer rarityWeight;
    private Integer sortOrder;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String itemCode;
}
