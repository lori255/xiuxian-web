package com.xiuxian.game.merchant.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("merchant_template")
public class MerchantTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String description;
    private Integer buyMarkupPercent;
    private Integer sellDiscountPercent;
    private Integer dailySpecialCount;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
