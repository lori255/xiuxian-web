package com.xiuxian.game.progression.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("daily_task_template")
public class DailyTaskTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String taskType;
    private Integer targetCount;
    private String realmRequired;
    private String conditionJson;
    private String rewardJson;
    private String recommendationTitle;
    private String routeTarget;
    private String shortDesc;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
