package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("map_route")
public class MapRoute {
    @TableId
    private Long id;
    private Long fromNodeId;
    private Long toNodeId;
    private String routeType;
    private Integer travelSeconds;
    private Integer spiritStoneCost;
    private String minRealm;
    private String unlockRuleJson;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
