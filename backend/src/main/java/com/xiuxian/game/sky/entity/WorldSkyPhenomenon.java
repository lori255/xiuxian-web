package com.xiuxian.game.sky.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("world_sky_phenomenon")
public class WorldSkyPhenomenon {
    @TableId
    private Long id;
    private String phenomenonCode;
    private LocalDate activeDate;
    private LocalDateTime createdAt;
}
