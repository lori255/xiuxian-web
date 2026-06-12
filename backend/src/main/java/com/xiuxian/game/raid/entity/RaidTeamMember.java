package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("raid_team_member")
public class RaidTeamMember {
    @TableId
    private Long id;
    private Long teamId;
    private Long playerId;
    private String role;        // MAIN / BREAK / GUARD
    private Integer isPuppet;
    private LocalDateTime joinedAt;
}
