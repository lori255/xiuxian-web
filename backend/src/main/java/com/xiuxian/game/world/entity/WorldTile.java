package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_tile")
public class WorldTile {
    @TableId
    private Long id;
    private Integer x;
    private Integer y;
    private Long regionId;
    private String terrainType;
    private Integer spiritDensity;
    private Integer riskLevel;
    private Long controllingSectId;
    private Long discoveredByPlayerId;
    private String specialLocationType;
    private String specialLocationCode;
    private String resourceTagsJson;
    private String encounterTagsJson;
    private LocalDateTime generatedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
