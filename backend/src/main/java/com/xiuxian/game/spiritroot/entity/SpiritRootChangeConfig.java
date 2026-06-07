package com.xiuxian.game.spiritroot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("spirit_root_change_config")
public class SpiritRootChangeConfig {
    @TableId
    private Long id;
    private String targetRoot;
    private String minRealm;
    private Integer minRealmLevel;
    private Long spiritStoneCost;
    private Integer cooldownHours;
    private Integer sortOrder;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
