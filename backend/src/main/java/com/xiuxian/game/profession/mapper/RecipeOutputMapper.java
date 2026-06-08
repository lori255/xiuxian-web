package com.xiuxian.game.profession.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.profession.entity.RecipeOutput;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RecipeOutputMapper extends BaseMapper<RecipeOutput> {

    /**
     * 按配方 ID 查询所有产物（含物品模板信息）。
     * 返回 code 和 quantity，供 ProfessionService 构造 ItemQuantity。
     */
    @Select("""
            SELECT it.code, ro.quantity
            FROM recipe_output ro
            JOIN item_template it ON ro.item_template_id = it.id
            WHERE ro.recipe_id = #{recipeId}
            ORDER BY ro.id
            """)
    List<ItemQuantityRow> selectOutputsByRecipe(@Param("recipeId") Long recipeId);

    /**
     * DTO for SELECT result (code + quantity).
     */
    record ItemQuantityRow(String code, Integer quantity) {}
}
