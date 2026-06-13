package com.xiuxian.game.spiritcodex.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_codex_entry")
public class PlayerCodexEntry {
    @TableId
    private Long id;
    private Long playerId;
    private String codexType;       // ITEM/PET/EVENT_CHAIN/SECRET_REALM/MAP_NODE
    private String refCode;
    private LocalDateTime unlockedAt;
}
