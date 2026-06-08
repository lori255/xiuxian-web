package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 探幽复杂事件模板（原探索事件融入探幽）。挂在地标(node)维度，按层级(depthBand)在探幽逐层时触发，
 * 弹出多选项供玩家决策，奖励并入探幽暂存收获（延迟结算）。
 */
@Data
@TableName("delve_event_template")
public class DelveEventTemplate {
    @TableId
    private Long id;
    private String code;
    private Long nodeId;
    private String name;
    private String eventType;
    private String description;
    private String choicesJson;
    /** 触发层级：EARLY / MID / DEEP / ANY */
    private String depthBand;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
