package com.xiuxian.game.natal.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("natal_forge_log")
public class NatalForgeLog {
    @TableId
    private Long id;
    private Long playerId;
    private Integer targetStage;
    private Integer success;
    private Integer pityTriggered;
    private LocalDateTime createdAt;
}
