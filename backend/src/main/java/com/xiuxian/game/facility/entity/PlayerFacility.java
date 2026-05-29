package com.xiuxian.game.facility.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_facility")
public class PlayerFacility {
    @TableId
    private Long id;
    private Long playerId;
    private String facilityCode;
    private Integer level;
    private Integer slotCount;
    private LocalDateTime unlockedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
