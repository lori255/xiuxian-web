package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_skill")
public class PlayerSkill {
    @TableId
    private Long id;
    private Long playerId;
    private Long skillId;
    private Integer level;
    private Long exp;
    private Integer equipped;
    private String slotType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
