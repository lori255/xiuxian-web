package com.xiuxian.game.facility.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("facility_template")
public class FacilityTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String facilityType;
    private Integer maxLevel;
    private Integer baseSlotCount;
    private String upgradeCostJson;
    private String effectJson;
    private String description;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
