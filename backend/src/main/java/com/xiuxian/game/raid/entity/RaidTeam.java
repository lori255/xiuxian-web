package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("raid_team")
public class RaidTeam {
    @TableId
    private Long id;
    private String name;
    private Long leaderId;
    private LocalDateTime createdAt;
    private LocalDateTime disbandedAt;
}
