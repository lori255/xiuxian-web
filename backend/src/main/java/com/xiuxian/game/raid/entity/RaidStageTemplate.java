package com.xiuxian.game.raid.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("raid_stage_template")
public class RaidStageTemplate {
    @TableId
    private Long id;
    private String raidCode;
    private Integer stageIndex;
    private String stageType;       // SMALL_BOSS / MECHANISM / FINAL_BOSS
    private String name;
    private String npcGroupJson;
    private String mechanismJson;
    private Integer bossHp;
    private Integer enabled;
}
