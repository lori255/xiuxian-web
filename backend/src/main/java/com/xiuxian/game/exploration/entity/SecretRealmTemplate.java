package com.xiuxian.game.exploration.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("secret_realm_template")
public class SecretRealmTemplate {
    @TableId
    private Long id;
    private String code;
    private String name;
    private String minRealm;
    private String entranceRuleJson;
    private Integer stepCount;
    /**
     * 步骤结构（step/title/type/npcTemplateId）唯一载体；步骤奖励发放已由 SECRET_REALM_STEP reward_rule 承载。
     * 删除前提：秘境步骤结构化模型（独立大项）。
     */
    private String dropTableJson;
    private Long defaultNpcTemplateId;
    private Long bossNpcTemplateId;
    private String difficultyGrade;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
