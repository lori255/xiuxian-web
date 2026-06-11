package com.xiuxian.game.codex.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_codex_unlock")
public class PlayerCodexUnlock {
    @TableId
    private Long id;
    private Long playerId;
    private Long codexEntryId;
    private LocalDateTime unlockedAt;
    private String unlockSourceType;
    private String unlockSourceId;
}
