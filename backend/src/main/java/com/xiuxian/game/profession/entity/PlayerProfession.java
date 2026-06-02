package com.xiuxian.game.profession.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_profession")
public class PlayerProfession {
    @TableId
    private Long id;
    private Long playerId;
    private String professionCode;
    private Integer level;
    private Long exp;
    private Integer selected;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
