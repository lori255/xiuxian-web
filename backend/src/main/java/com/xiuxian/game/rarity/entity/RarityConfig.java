package com.xiuxian.game.rarity.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("rarity_config")
public class RarityConfig {
    @TableId
    private Long id;
    private String code;
    private String name;
    private Integer displayOrder;
    private BigDecimal priceMultiplier;
    private Integer dropWeight;
    private String colorHex;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
