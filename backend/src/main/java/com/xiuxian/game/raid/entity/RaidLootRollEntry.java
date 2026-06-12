package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("raid_loot_roll_entry")
public class RaidLootRollEntry {
    @TableId
    private Long id;
    private Long rollId;
    private Long playerId;
    private Integer rollValue;
    private Integer passed;
    private LocalDateTime createdAt;
}
