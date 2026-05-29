package com.xiuxian.game.sect.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("sect")
public class Sect {
    @TableId
    private Long id;
    private String name;
    private Integer level;
    private Long fund;
    private String notice;
    private Long ownerPlayerId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
