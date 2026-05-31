package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("event_chain_template")
public class EventChainTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String regionTag;
    private String terrainTag;
    private String routeTagsJson;
    private String minRealm;
    private Integer maxSteps;
    private String triggerJson;
    private String linkedSystemsJson;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
