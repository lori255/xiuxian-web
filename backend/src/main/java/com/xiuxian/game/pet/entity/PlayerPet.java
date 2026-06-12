package com.xiuxian.game.pet.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_pet")
public class PlayerPet {
    @TableId
    private Long id;
    private Long playerId;
    private String petCode;
    private String nickname;
    private Integer level;
    private Long exp;
    private String skillJson;
    private Integer active;
    private LocalDateTime capturedAt;
    private LocalDateTime updatedAt;
}
