package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("event_step_template")
public class EventStepTemplate {
    @TableId
    private Long id;
    private String chainCode;
    private Integer stepIndex;
    private String title;
    private String content;
    private String choicesJson;
    private String outcomeJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
