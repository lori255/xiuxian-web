package com.xiuxian.game.realm.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("realm_template")
public class RealmTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private Integer displayOrder;
    private Long minExp;
    private BigDecimal statMultiplier;
    private String description;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
