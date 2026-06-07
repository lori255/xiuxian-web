package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player")
public class Player {
    @TableId
    private Long id;
    private String username;
    private String passwordHash;
    private String role;
    private String nickname;
    private String spiritRoot;
    private String realm;
    private Integer realmLevel;
    private Long exp;
    private Integer hp;
    private Integer maxHp;
    private Integer mp;
    private Integer maxMp;
    private Integer attack;
    private Integer defense;
    private Long spiritStone;
    private Long currentRegionId;
    private LocalDateTime lastOnlineAt;
    private String cultivationStatus;
    private LocalDateTime cultivationStartedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;

    @Version
    private Integer version;
}
