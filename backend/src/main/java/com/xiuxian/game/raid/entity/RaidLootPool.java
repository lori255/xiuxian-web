package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("raid_loot_pool")
public class RaidLootPool {
    @TableId
    private Long id;
    private String raidCode;
    private Long itemTemplateId;
    private Integer quantity;
    private Integer weight;
    private Integer enabled;
}
