package com.xiuxian.game.achievement.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("achievement_template")
public class AchievementTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String achievementType;
    private String conditionJson;
    private String titleCode;
    private String targetRealm;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
