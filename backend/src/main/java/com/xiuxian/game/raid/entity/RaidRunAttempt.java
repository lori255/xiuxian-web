package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("raid_run_attempt")
public class RaidRunAttempt {
    @TableId
    private Long id;
    private Long runId;
    private Long playerId;
    private String weekKey;
    private Integer stageIndex;
    private String battleRoomId;
    private String result;          // WIN / LOSE
    private LocalDateTime createdAt;
}
