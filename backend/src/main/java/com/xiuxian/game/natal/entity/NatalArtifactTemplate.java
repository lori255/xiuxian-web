package com.xiuxian.game.natal.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("natal_artifact_template")
public class NatalArtifactTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String pathCode;
    private String description;
    private String perStageBonusJson;
    private String milestonePercentJson;
    private String stageSkillJson;
    private String preferredAuxJson;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
