package com.xiuxian.game.npc.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("npc_spawn")
public class NpcSpawn {
    @TableId
    private Long id;
    private Long templateId;
    private Long regionId;
    private Integer maxCount;
    private Integer respawnSeconds;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
