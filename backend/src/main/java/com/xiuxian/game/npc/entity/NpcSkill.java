package com.xiuxian.game.npc.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("npc_skill")
public class NpcSkill {
    @TableId
    private Long id;
    private Long npcTemplateId;
    private Long skillId;
    private Integer ordinal;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
