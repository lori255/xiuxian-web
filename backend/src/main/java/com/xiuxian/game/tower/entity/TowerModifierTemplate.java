package com.xiuxian.game.tower.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("tower_modifier_template")
public class TowerModifierTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String description;
    private String effectJson;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
