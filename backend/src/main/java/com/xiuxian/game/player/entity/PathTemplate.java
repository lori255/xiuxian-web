package com.xiuxian.game.player.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("path_template")
public class PathTemplate {
    @TableId
    private String code;
    private String name;
    private String description;
    private String bonusJson;
    private String explorationBonusJson;
    private String combatStyleJson;
    private String unlockJson;
    private String battleHintsJson;
    private String explorationHintsJson;
    private String bonusDescription;
    private String recommendedActionsJson;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
