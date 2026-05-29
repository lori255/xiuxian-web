package com.xiuxian.game.longtask.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("long_task_template")
public class LongTaskTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String taskType;
    private Integer durationMinutes;
    private String costJson;
    private String rewardJson;
    private String slotType;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
