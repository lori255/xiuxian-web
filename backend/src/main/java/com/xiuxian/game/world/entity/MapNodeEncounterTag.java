package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("map_node_encounter_tag")
public class MapNodeEncounterTag {
    @TableId
    private Long id;
    private Long mapNodeId;
    private String tag;
    private Integer ordinal;
    private LocalDateTime createdAt;
}
