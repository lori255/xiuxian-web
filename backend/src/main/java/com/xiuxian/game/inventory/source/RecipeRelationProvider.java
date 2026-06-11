package com.xiuxian.game.inventory.source;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.inventory.dto.ItemSourceVO;
import com.xiuxian.game.inventory.dto.ItemUsageVO;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.profession.entity.RecipeInput;
import com.xiuxian.game.profession.entity.RecipeOutput;
import com.xiuxian.game.profession.entity.RecipeTemplate;
import com.xiuxian.game.profession.mapper.RecipeInputMapper;
import com.xiuxian.game.profession.mapper.RecipeOutputMapper;
import com.xiuxian.game.profession.mapper.RecipeTemplateMapper;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RecipeRelationProvider {

    private final RecipeInputMapper recipeInputMapper;
    private final RecipeOutputMapper recipeOutputMapper;
    private final RecipeTemplateMapper recipeTemplateMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final SourcePresentationAssembler assembler;

    public RecipeRelationProvider(RecipeInputMapper recipeInputMapper, RecipeOutputMapper recipeOutputMapper, RecipeTemplateMapper recipeTemplateMapper, ItemTemplateMapper itemTemplateMapper, SourcePresentationAssembler assembler) {
        this.recipeInputMapper = recipeInputMapper;
        this.recipeOutputMapper = recipeOutputMapper;
        this.recipeTemplateMapper = recipeTemplateMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.assembler = assembler;
    }

    public List<ItemSourceVO> outputSourcesFor(ItemTemplate item) {
        if (item == null || item.getId() == null) {
            return List.of();
        }
        List<ItemSourceVO> sources = new ArrayList<>();
        for (RecipeOutput output : recipeOutputMapper.selectList(new LambdaQueryWrapper<RecipeOutput>()
                .eq(RecipeOutput::getItemTemplateId, item.getId()))) {
            RecipeTemplate recipe = recipeTemplateMapper.selectById(output.getRecipeId());
            if (recipe == null || !Integer.valueOf(1).equals(recipe.getEnabled())) {
                continue;
            }
            sources.add(assembler.source(
                    "RECIPE_OUTPUT",
                    recipe.getId(),
                    recipe.getCode(),
                    recipe.getName(),
                    "副业产出 x" + Math.max(1, output.getQuantity() == null ? 1 : output.getQuantity()),
                    "/professions",
                    "前往副业",
                    List.of("合成"),
                    30,
                    "RECIPE_OUTPUT_RELATION"
            ));
        }
        return sources;
    }

    public List<ItemUsageVO> inputUsagesFor(ItemTemplate item) {
        if (item == null || item.getId() == null) {
            return List.of();
        }
        List<ItemUsageVO> usages = new ArrayList<>();
        for (RecipeInput input : recipeInputMapper.selectList(new LambdaQueryWrapper<RecipeInput>()
                .eq(RecipeInput::getItemTemplateId, item.getId()))) {
            RecipeTemplate recipe = recipeTemplateMapper.selectById(input.getRecipeId());
            if (recipe == null || !Integer.valueOf(1).equals(recipe.getEnabled())) {
                continue;
            }
            usages.add(assembler.usage(
                    "RECIPE_INPUT",
                    recipe.getId(),
                    recipe.getCode(),
                    recipe.getName(),
                    "炼制所需材料",
                    "/professions",
                    "前往副业",
                    "x" + Math.max(1, input.getQuantity() == null ? 1 : input.getQuantity()),
                    List.of("合成"),
                    20,
                    "RECIPE_INPUT_RELATION"
            ));
        }
        return usages;
    }
}
