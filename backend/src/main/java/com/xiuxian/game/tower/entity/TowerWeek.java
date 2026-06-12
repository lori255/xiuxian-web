package com.xiuxian.game.tower.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("tower_week")
public class TowerWeek {
    @TableId
    private Long id;
    private String weekKey;
    private Long seed;
    private String modifierJson;
    private LocalDateTime createdAt;
}
