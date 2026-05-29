package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_chronicle")
public class WorldChronicle {
    @TableId
    private Long id;
    private String eventType;
    private Long playerId;
    private String title;
    private String content;
    private String payloadJson;
    private LocalDateTime createdAt;
}
