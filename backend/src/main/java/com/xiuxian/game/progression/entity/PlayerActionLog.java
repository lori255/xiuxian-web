package com.xiuxian.game.progression.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_action_log")
public class PlayerActionLog {
    @TableId
    private Long id;
    private Long playerId;
    private String actionType;
    private Integer actionValue;
    private String detailJson;
    private LocalDateTime createdAt;
}
