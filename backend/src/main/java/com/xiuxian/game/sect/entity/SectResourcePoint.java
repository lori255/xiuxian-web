package com.xiuxian.game.sect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("sect_resource_point")
public class SectResourcePoint {
    @TableId
    private Long id;
    private Long sectId;
    private Long tileId;
    private String resourceType;
    private String resourceName;
    private Integer riskLevel;
    private String terrainType;
    private Long discoveredByPlayerId;
    private LocalDateTime discoveredAt;
    private LocalDateTime lastReportedAt;
    private Integer reportCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
