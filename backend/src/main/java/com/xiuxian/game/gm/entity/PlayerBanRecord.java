package com.xiuxian.game.gm.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_ban_record")
public class PlayerBanRecord {
    @TableId
    private Long id;
    private Long playerId;
    private String banType;
    private String reason;
    private Long bannedBy;
    private LocalDateTime bannedAt;
    private Long unbannedBy;
    private LocalDateTime unbannedAt;
    private LocalDateTime expiresAt;
    private String status;
}
