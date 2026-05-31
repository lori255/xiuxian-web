package com.xiuxian.game.profession.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("recipe_template")
public class RecipeTemplate {
    @TableId
    private Long id;
    private String code;
    private String professionCode;
    private String name;
    private Integer minLevel;
    private String inputJson;
    private String outputJson;
    private String usageTagsJson;
    private String successRateJson;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
