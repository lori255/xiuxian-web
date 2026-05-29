package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_state_daily")
public class WorldStateDaily {
    @TableId
    private Long id;
    private LocalDate stateDate;
    private String groupScope;
    private String stateCode;
    private LocalDateTime generatedAt;
}
