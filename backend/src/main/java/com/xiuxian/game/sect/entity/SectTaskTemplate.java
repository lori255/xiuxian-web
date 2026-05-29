package com.xiuxian.game.sect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("sect_task_template")
public class SectTaskTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String taskType;
    private String costJson;
    private String rewardJson;
    private Integer contribution;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
