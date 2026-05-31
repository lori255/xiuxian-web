package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_path")
public class PlayerPath {
    @TableId
    private Long playerId;
    private String pathCode;
    private Integer level;
    private Long exp;
    private LocalDateTime selectedAt;
    private LocalDateTime updatedAt;
}
