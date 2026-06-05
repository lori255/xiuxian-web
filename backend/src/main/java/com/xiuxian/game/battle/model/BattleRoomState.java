package com.xiuxian.game.battle.model;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("battle_room_state")
public class BattleRoomState {
    @TableId
    private String roomId;
    private Long playerId;
    private Long defenderPlayerId;
    private String sourceType;
    private String sourceId;
    private String status;
    private LocalDateTime turnDeadline;
    private String roomJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
