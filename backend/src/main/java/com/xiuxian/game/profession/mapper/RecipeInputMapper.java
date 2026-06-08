package com.xiuxian.game.profession.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.profession.entity.RecipeInput;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RecipeInputMapper extends BaseMapper<RecipeInput> {

    /**
     * 按配方 ID 查询所有输入材料（含物品模板信息）。
     * 返回 code 和 quantity，供 ProfessionService 构造 ItemQuantity。
     */
    @Select("""
            SELECT it.code, ri.quantity
            FROM recipe_input ri
            JOIN item_template it ON ri.item_template_id = it.id
            WHERE ri.recipe_id = #{recipeId}
            ORDER BY ri.id
            """)
    List<ItemQuantityRow> selectInputsByRecipe(@Param("recipeId") Long recipeId);

    /**
     * DTO for SELECT result (code + quantity).
     */
    record ItemQuantityRow(String code, Integer quantity) {}
}
