package com.xiuxian.game.profession.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("recipe_output")
public class RecipeOutput {
    @TableId
    private Long id;
    private Long recipeId;
    private Long itemTemplateId;
    private Integer quantity;
    private LocalDateTime createdAt;
}
