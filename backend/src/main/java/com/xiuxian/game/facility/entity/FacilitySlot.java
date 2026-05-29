package com.xiuxian.game.facility.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("facility_slot")
public class FacilitySlot {
    @TableId
    private Long id;
    private Long playerFacilityId;
    private Integer slotIndex;
    private String slotType;
    private Integer unlocked;
    private Long occupiedTaskId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
