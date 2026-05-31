package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("map_region")
public class MapRegion {
    @TableId
    private Long id;
    private String code;
    private Long parentId;
    private String name;
    private String hierarchyType;
    private String regionType;
    private String minRealm;
    private BigDecimal cultivationRate;
    private Integer riskLevel;
    private String description;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
