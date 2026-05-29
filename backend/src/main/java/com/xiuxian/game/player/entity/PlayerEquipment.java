package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_equipment")
public class PlayerEquipment {
    @TableId
    private Long id;
    private Long playerId;
    private String slot;
    private Long itemTemplateId;
    private Integer level;
    private String affixJson;
    private Integer durability;
    private Integer maxDurability;
    private LocalDateTime equippedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
