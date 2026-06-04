package com.xiuxian.game.spiritroot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("spirit_root_change_record")
public class SpiritRootChangeRecord {
    @TableId
    private Long id;
    private Long playerId;
    private String fromRoot;
    private String toRoot;
    private String costJson;
    private String status;
    private LocalDateTime createdAt;
}
