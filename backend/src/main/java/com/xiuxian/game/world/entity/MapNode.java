package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("map_node")
public class MapNode {
    @TableId
    private Long id;
    private String code;
    private Long regionId;
    private String name;
    private String nodeType;
    private String parentCode;
    private String continentName;
    private String zoneName;
    private Integer dangerLevel;
    private Integer spiritDensity;
    private String resourceTagsJson;
    private String encounterTagsJson;
    private String unlockRuleJson;
    private String description;
    private Integer sortOrder;
    private Integer enabled;
    private Integer hasTeleport;
    private Integer capabilities;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
