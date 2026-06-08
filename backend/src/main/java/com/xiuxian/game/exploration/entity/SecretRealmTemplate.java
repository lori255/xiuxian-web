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
    private String entryCostJson;
    private Integer stepCount;
    private String dropTableJson;
    private String firstClearRewardJson;
    private Long defaultNpcTemplateId;
    private Long bossNpcTemplateId;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
