package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("exploration_event_template")
public class ExplorationEventTemplate {
    @TableId
    private Long id;
    private String code;
    private Long regionId;
    private String name;
    private String eventType;
    private String description;
    private String choicesJson;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
