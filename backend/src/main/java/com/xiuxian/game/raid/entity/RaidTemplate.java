package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("raid_template")
public class RaidTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String minRealm;
    private String bossElement;
    private String description;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
