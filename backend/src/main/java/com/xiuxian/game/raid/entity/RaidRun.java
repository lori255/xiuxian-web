package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("raid_run")
public class RaidRun {
    @TableId
    private Long id;
    private Long teamId;
    private String raidCode;
    private String weekKey;
    private LocalDateTime startedAt;
    private LocalDateTime expiresAt;
    private LocalDateTime scheduledWindowStart;
    private String stageStateJson;
    private String status;          // ACTIVE / CLEARED / FAILED
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
