package com.xiuxian.game.npc.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("npc_template")
public class NpcTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String npcType;
    private String realm;
    private Integer realmLevel;
    private Integer maxHp;
    private Integer maxMp;
    private Integer attack;
    private Integer defense;
    private String skillsJson;
    private String decisionTreeJson;
    private String dropTableJson;
    private String profileText;
    private String openingLine;
    private String defeatLine;
    private String victoryLine;
    private Integer respawnSeconds;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
