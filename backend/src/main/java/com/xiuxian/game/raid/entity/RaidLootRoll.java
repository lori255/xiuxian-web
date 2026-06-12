package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("raid_loot_roll")
public class RaidLootRoll {
    @TableId
    private Long id;
    private Long runId;
    private Long itemTemplateId;
    private Integer quantity;
    private LocalDateTime deadline;
    private Long assignedPlayerId;
    private Integer settled;
    private LocalDateTime createdAt;
}
