package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_state_template")
public class WorldStateTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String summary;
    private String modifierJson;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
