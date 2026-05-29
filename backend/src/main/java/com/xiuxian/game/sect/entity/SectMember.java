package com.xiuxian.game.sect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("sect_member")
public class SectMember {
    @TableId
    private Long id;
    private Long sectId;
    private Long playerId;
    private String role;
    private Long contribution;
    private LocalDateTime joinedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
