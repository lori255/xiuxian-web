package com.xiuxian.game.profession.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("craft_session")
public class CraftSession {
    @TableId
    private Long id;
    private Long playerId;
    private String recipeCode;
    private String status;
    private String inputSnapshotJson;
    private String resultJson;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
}
