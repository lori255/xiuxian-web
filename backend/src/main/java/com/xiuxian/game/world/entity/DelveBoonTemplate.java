package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("delve_boon_template")
public class DelveBoonTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String description;
    private String effectJson;
    private String rarity;
    private Integer weight;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
