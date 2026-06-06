package com.xiuxian.game.progression.service;

import com.xiuxian.game.player.dto.SkillResponse;
import com.xiuxian.game.profession.dto.RecipeMaterialResponse;
import com.xiuxian.game.profession.dto.RecipeResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

final class GameObjectivePresentation {

    private GameObjectivePresentation() {
    }

    static String objectiveTypeName(String type) {
        return switch (type == null ? "" : type) {
            case "CLAIM" -> "领奖目标";
            case "BREAKTHROUGH" -> "破境目标";
            case "USE_PILL" -> "补给目标";
            case "EXPLORE", "WORLD_TILE", "WORLD" -> "探索目标";
            case "BATTLE", "ENCOUNTER" -> "战斗目标";
            case "BATTLE_HELP" -> "求援目标";
            case "EVENT_CHAIN" -> "事件链";
            case "SELECT_PATH", "PATH_GROWTH" -> "路线目标";
            case "LEARN_SKILL" -> "功法目标";
            case "RESOURCE", "MARKET_DEMAND", "MARKET_BUY_ORDER" -> "资源目标";
            case "PROFESSION_CRAFT", "PROFESSION_MATERIAL" -> "副业目标";
            case "SECRET_REALM" -> "秘境目标";
            case "REALM_STAGE" -> "境界阶段";
            default -> "修行目标";
        };
    }

    static String riskText(Integer riskLevel) {
        int risk = riskLevel == null ? 0 : riskLevel;
        if (risk >= 6) {
            return "高风险 " + risk;
        }
        if (risk >= 3) {
            return "有风险 " + risk;
        }
        return "低风险 " + risk;
    }

    static String realmName(String realmCode) {
        return switch (realmCode == null ? "" : realmCode) {
            case "HERB_GARDEN_REALM" -> "灵圃小境";
            case "RUIN_SWORD_REALM" -> "断碑剑境";
            case "MINE_HEART_REALM" -> "灵矿心窟";
            case "QINGXI_WATER_REALM" -> "清溪水府";
            case "FLAME_BONE_CRYPT" -> "炎骨窟";
            case "ASH_REFINING_VAULT" -> "灰烬熔窟";
            case "CORE_LIGHT_DAIS" -> "金丹照影台";
            default -> "未知秘境";
        };
    }

    static String battleRoute(Long npcTemplateId, String sourceType, String sourceName) {
        return "/world?intent=ENCOUNTER";
    }

    static String worldCenteredRoute(String route) {
        if (route == null || route.isBlank()) {
            return route;
        }
        if (route.equals("/battle") || route.startsWith("/battle?npc=")) {
            return "/world?intent=ENCOUNTER";
        }
        if (route.equals("/explore")) {
            return "/world?intent=CLUE";
        }
        if (route.equals("/secret-realm")) {
            return "/world?intent=SECRET_REALM";
        }
        return route;
    }

    static String eventChainRoute(String chainCode, String sourceType, String sourceName) {
        return "/explore?chainCode=" + encodeRouteParam(chainCode)
                + "&sourceType=" + encodeRouteParam(sourceType)
                + "&sourceName=" + encodeRouteParam(sourceName);
    }

    static int professionObjectivePriority(RecipeResponse recipe) {
        if (recipe == null) {
            return 70;
        }
        if ("CORE_PATTERN_SETTLED_CHARM_RECIPE".equals(recipe.code())) {
            return 88;
        }
        if ("CORE_PATTERN_TALISMAN_RECIPE".equals(recipe.code())) {
            return 87;
        }
        if ("CORE_LIGHT_SWORD_RECIPE".equals(recipe.code())) {
            return 86;
        }
        if (recipe.code() != null && recipe.code().startsWith("CORE_")) {
            return 84;
        }
        if ("ARTIFACT".equals(recipe.professionCode())) {
            return 78;
        }
        return 75;
    }

    static String professionCraftTitle(RecipeResponse recipe) {
        if ("ARTIFACT".equals(recipe.professionCode())) {
            return "锻造装备：" + recipe.name();
        }
        if ("TALISMAN".equals(recipe.professionCode())) {
            return "绘制符箓：" + recipe.name();
        }
        return "炼制补给：" + recipe.name();
    }

    static String professionActionVerb(RecipeResponse recipe) {
        if ("ARTIFACT".equals(recipe.professionCode())) {
            return "锻造";
        }
        if ("TALISMAN".equals(recipe.professionCode())) {
            return "绘制";
        }
        return "炼制";
    }

    static String professionMaterialRoute(RecipeMaterialResponse missing) {
        if ("CORE_LIGHT_FRAGMENT".equals(missing.code())) {
            return "/world?intent=SECRET_REALM";
        }
        if ("BRINE_SPIRIT_INK".equals(missing.code())) {
            return "/sect";
        }
        if ("CORE_PATTERN_TALISMAN".equals(missing.code())) {
            return "/professions";
        }
        return "/world";
    }

    static int skillObjectivePriority(SkillResponse skill) {
        if (skill == null || skill.learned()) {
            return 0;
        }
        if ("CORE_PATTERN_GUARD".equals(skill.code())) {
            return 88;
        }
        if ("CORE_PATTERN_REFLOW".equals(skill.code())) {
            return 86;
        }
        if (skill.code() != null && skill.code().startsWith("CORE_")) {
            return 85;
        }
        if ("FOUNDATION".equals(skill.realmRequired())) {
            return 80;
        }
        return 72;
    }

    static String skillObjectiveDescription(SkillResponse skill) {
        if ("CORE_PATTERN_GUARD".equals(skill.code())) {
            return "丹纹护身能把丹纹护符、丹纹复描和金丹期斗法串起来；学会后可在构筑页装配，用于抵住金丹照影类高压回合。";
        }
        if ("CORE_PATTERN_REFLOW".equals(skill.code())) {
            return "丹纹回息承接定佩巡纹后的回压痕路，装配后提升灵力、防御，并小幅降低探索风险，适合继续深入金丹照影台周边。";
        }
        return "当前已有可学习功法：" + skill.name() + "，学习后可装配进战斗构筑或作为后续成就目标。";
    }

    private static String encodeRouteParam(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
