package com.xiuxian.game.facility.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("facility_task")
public class FacilityTask {
    @TableId
    private Long id;
    private String facilityCode;
    private String longTaskTemplateCode;
    private Integer requiredLevel;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
