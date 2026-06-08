package com.xiuxian.game.npc.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("npc_drop")
public class NpcDrop {
    @TableId
    private Long id;
    private Long npcTemplateId;
    private Long itemTemplateId;
    private BigDecimal dropChance;
    private Integer minQuantity;
    private Integer maxQuantity;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
