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
    // 境界固有强度（V120）：结伴狩猎基础奖励、本命法宝阶数上限。加新境界=填这几列。
    private Long huntBaseExp;
    private Long huntBaseStone;
    private Integer natalMaxStage;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
