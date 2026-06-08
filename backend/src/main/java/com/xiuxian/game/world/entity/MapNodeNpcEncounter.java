package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("map_node_npc_encounter")
public class MapNodeNpcEncounter {
    @TableId
    private Long id;
    private Long mapNodeId;
    private Long npcTemplateId;
    private String sourceType;
    private Integer priority;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
