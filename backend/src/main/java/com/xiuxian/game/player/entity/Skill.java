package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("skill")
public class Skill {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String type;
    private String pathType;
    private String element;
    private String targetScope;
    private Integer damage;
    private Integer mpCost;
    private Integer cooldown;
    private String realmRequired;
    private Long learnExp;
    private Long learnSpiritStone;
    private Long upgradeExpBase;
    private Long upgradeSpiritStoneBase;
    private Integer enabled;
    private String availabilityScope;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
