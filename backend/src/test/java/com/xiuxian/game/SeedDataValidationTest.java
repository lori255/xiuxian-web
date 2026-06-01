package com.xiuxian.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class SeedDataValidationTest {

    private static final Set<String> ALLOWED_EFFECT_TYPES = Set.of(
            "HEAL_HP",
            "RESTORE_MP",
            "ADD_EXP",
            "CLEAR_PILL_TOXIN",
            "REDUCE_PILL_TOXIN"
    );

    private static final Set<String> ALLOWED_EQUIPMENT_SLOTS = Set.of(
            "WEAPON",
            "ARMOR",
            "TALISMAN",
            "BOOTS"
    );

    private static final Set<String> ALLOWED_TITLE_ATTRS = Set.of(
            "hp",
            "mp",
            "attack",
            "defense"
    );

    private static final Set<String> REQUIRED_WORLD_MODIFIERS = Set.of(
            "cultivationRateMultiplier",
            "battleRewardMultiplier",
            "explorationRewardMultiplier",
            "explorationRiskMultiplier",
            "rareDropChanceMultiplier"
    );

    private static final Set<String> DROP_ALIASES = Set.of(
            "spirit_stone",
            "wolf_fang",
            "spirit_herb",
            "foundation_manual_page"
    );

    private static final Set<String> ALLOWED_LONG_TASK_EQUIPMENT_REWARDS = Set.of(
            "CORE_PATTERN_WARDING_240M:CORE_PATTERN_TALISMAN",
            "MINE_SWORD_SIGIL_ANCHOR_240M:MINE_SWORD_SIGIL_ANCHOR"
    );

    @Test
    void seedDataReferencesKnownSkillsItemsAndEffects() throws Exception {
        String sql = Files.readString(Path.of("src/main/resources/db/data.sql"));
        Set<String> skillCodes = codesFromInsertBlock(sql, "skill");
        Set<String> itemCodes = codesFromInsertBlock(sql, "item_template");
        Set<String> npcCodes = codesFromInsertBlock(sql, "npc_template");
        Set<String> explorationEventCodes = codesFromInsertBlock(sql, "exploration_event_template");
        Set<String> dailyTaskCodes = codesFromInsertBlock(sql, "daily_task_template");
        Set<String> sectTaskCodes = codesFromInsertBlock(sql, "sect_task_template");
        Set<String> shopItemCodes = idsToTemplateCodes(sql);
        Set<String> recipeCodes = codesFromInsertBlock(sql, "recipe_template");
        Set<String> titleCodes = codesFromInsertBlock(sql, "title_template");
        Set<String> achievementCodes = codesFromInsertBlock(sql, "achievement_template");
        Set<String> mapNodeCodes = codesFromInsertBlock(sql, "map_node");
        Set<String> longTaskCodes = codesFromInsertBlock(sql, "long_task_template");
        Set<String> worldStateCodes = codesFromInsertBlock(sql, "world_state_template");
        String schemaSql = Files.readString(Path.of("src/main/resources/db/schema.sql"));
        Set<String> secretRealmCodes = codesFromInsertBlock(sql, "secret_realm_template");
        Set<String> eventChainCodes = codesFromInsertBlock(schemaSql, "event_chain_template");

        assertThat(skillCodes).contains("BASIC_SWORD_QI", "BASIC_CLAW", "CORE_PATTERN_GUARD", "CORE_PATTERN_REFLOW");
        assertThat(skillCodes).contains("EARTH_GUARD", "VINE_BINDING", "WIND_CUT", "MIND_STILL_MANTRA", "WATER_NEEDLE", "CRACK_STONE_STRIKE", "EMBER_BLADE", "ASH_BODY_GUARD");
        assertThat(itemCodes).contains(
                "LOW_HEAL_PILL",
                "LOW_QI_PILL",
                "CLEAR_TOXIN_PILL",
                "BLACK_IRON_ORE",
                "WATER_SPIRIT_SHELL",
                "FIRE_BONE_CHIP",
                "WARM_JADE_DEW",
                "STONE_VEIN_SAND",
                "FIRE_CALM_POWDER",
                "VEIN_STABILIZING_PILL",
                "STREAM_JADE_CHARM",
                "BRINE_SPIRIT_INK",
                "IRON_VEIN_CORE",
                "TIDEWARD_PILL",
                "VEIN_GUARD_BRACER",
                "ASH_BONE_DUST",
                "SCORCHED_BONE_PLATE",
                "ASH_GUARD_POWDER",
                "EMBER_EDGE_RING",
                "CHARRED_BONE_ARMGUARD",
                "ASH_HEART_CINDER",
                "VAULT_STILLNESS_PILL",
                "ASH_RESONANCE_BELL",
                "CORE_SEED_PILL",
                "CORE_LIGHT_FRAGMENT",
                "CORE_LIGHT_CHARM",
                "CORE_PRESSURE_PILL",
                "CORE_LIGHT_SWORD",
                "MINE_SWORD_BLANK_EDGE",
                "MINE_SWORD_DOSSIER_SIGIL",
                "MINE_SWORD_SIGIL_ANCHOR",
                "CORE_PATTERN_TALISMAN",
                "CORE_PATTERN_SETTLED_CHARM"
        );
        assertThat(itemCodes).hasSizeGreaterThanOrEqualTo(40);
        assertThat(secretRealmCodes).contains("HERB_GARDEN_REALM", "RUIN_SWORD_REALM", "MINE_HEART_REALM", "QINGXI_WATER_REALM", "FLAME_BONE_CRYPT", "ASH_REFINING_VAULT", "CORE_LIGHT_DAIS");
        assertThat(secretRealmCodes).hasSizeGreaterThanOrEqualTo(7);
        assertThat(eventChainCodes).contains("HERB_FIELD_CLUE", "MINE_VEIN_DISPUTE", "SUPPLY_LEDGER_ROUTE", "ASH_VAULT_CLUE", "CORE_LIGHT_CLUE", "CORE_PATTERN_CORRIDOR", "MARKET_PATTERN_LEDGER", "MINE_SWORD_TRIAL_DOSSIER");
        assertThat(eventChainCodes).hasSizeGreaterThanOrEqualTo(9);
        assertThat(npcCodes).contains("TIDE_BOAT_RAIDER", "VEIN_STONE_STALKER", "ASH_BONE_HUNTER", "SCORCHED_BONE_SENTINEL", "CORE_LIGHT_SHADE", "CORE_PATTERN_WARDEN", "MINE_SWORD_TRIAL_SHADE");
        assertThat(npcCodes).hasSizeGreaterThanOrEqualTo(15);
        assertThat(explorationEventCodes).hasSizeGreaterThanOrEqualTo(52);
        assertThat(explorationEventCodes).contains("FERRY_SHELL_TIDE", "FERRY_TIDEWARD_STOCK", "MINE_SURFACE_ORE", "WASTE_FIRE_BONE", "FERRY_WET_DECK", "FIELD_DEW_POUCH", "MINE_GAS_SEEP", "MINE_OLD_INK_MARK", "MINE_BRACER_CACHE", "MINE_SWORD_BLANK_SLOT", "MINE_SWORD_SIGIL_RETURN_SLOT", "WASTE_EMBER_RIDGE", "WASTE_BONE_CACHE", "WASTE_RESCUE_TORCH", "WASTE_SENTINEL_SHADOW", "RUINS_CORE_LIGHT_FILAMENT", "RUINS_CORE_PRESSURE_TRACE", "RUINS_DAIS_SWORD_MARK", "RUINS_PATTERN_INK_POOL", "RUINS_SETTLED_CHARM_RUBBING", "MARKET_PATTERN_INK_QUOTE", "MARKET_PATTERN_LEDGER_REVIEW");
        assertThat(dailyTaskCodes).contains("DAILY_EXPLORE_1", "DAILY_PROFESSION_1", "DAILY_SECRET_REALM_1", "DAILY_CRAFT_SUPPLY_2", "DAILY_FERRY_MINE_BATTLE", "DAILY_CORE_LIGHT_PRACTICE", "DAILY_CORE_LIGHT_CLUE", "DAILY_RUINS_CORE_LIGHT_FILAMENT", "DAILY_RUINS_DAIS_SWORD_MARK", "DAILY_CORE_PATTERN_TRACING", "DAILY_CORE_PATTERN_WARDING", "DAILY_CORE_PATTERN_CORRIDOR", "DAILY_CORE_PATTERN_TUNING", "DAILY_CORE_PATTERN_SETTLED_CHARM", "DAILY_CORE_PATTERN_CHARM_TEMPERING", "DAILY_CORE_PATTERN_CHARM_PATROL", "DAILY_CORE_LIGHT_TEMPERING", "DAILY_CORE_LIGHT_EDGE_TUNING", "DAILY_MARKET_PATTERN_LEDGER", "DAILY_MARKET_PATTERN_LEDGER_REVIEW", "DAILY_FERRY_TIDEWARD_STOCK", "DAILY_MINE_BRACER_CACHE", "DAILY_MINE_SWORD_BLANK", "DAILY_SECT_MINE_SWORD_BLANK", "DAILY_MINE_SWORD_BLANK_TEMPERING", "DAILY_MINE_SWORD_BLANK_EDGE", "DAILY_MINE_SWORD_DOSSIER_SIGIL", "DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW", "DAILY_MINE_SWORD_SIGIL_RETURN_SLOT", "DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE", "DAILY_MINE_SWORD_SIGIL_ANCHOR", "DAILY_MINE_SWORD_TRIAL_SHADE", "DAILY_MINE_SWORD_TRIAL_REFORGE", "DAILY_SECT_MINE_SWORD_TRIAL_REVIEW", "DAILY_MINE_SWORD_TRIAL_DOSSIER", "DAILY_SECT_MINE_SWORD_DOSSIER_COPY", "DAILY_MINE_SWORD_DOSSIER_PROOFING", "DAILY_WASTE_BONE_CACHE", "DAILY_ASH_BELL_TUNING", "DAILY_ASH_HEARTH_STILLNESS", "DAILY_CORE_SEED_PILL", "DAILY_CORE_PRESSURE_PILL", "DAILY_CORE_LIGHT_SWORD", "DAILY_CORE_PATTERN_TALISMAN");
        assertThat(recipeCodes).contains("LOW_HEAL_PILL_RECIPE", "LOW_QI_PILL_RECIPE", "BONE_TEMPERING_POWDER_RECIPE", "SHADOW_RETREAT_TALISMAN_RECIPE", "WATER_SHELL_MERIDIAN_RECIPE", "BLACK_IRON_AXE_RECIPE", "FLAME_BONE_ARMOR_RECIPE", "WARM_JADE_DEW_RECIPE", "VEIN_STABILIZING_PILL_RECIPE", "STREAM_JADE_CHARM_RECIPE", "FIRE_CALM_POWDER_RECIPE", "STONE_VEIN_SAND_RECIPE", "BRINE_SPIRIT_INK_RECIPE", "TIDEWARD_PILL_RECIPE", "VEIN_GUARD_BRACER_RECIPE", "ASH_GUARD_POWDER_RECIPE", "EMBER_EDGE_RING_RECIPE", "CHARRED_BONE_ARMGUARD_RECIPE", "VAULT_STILLNESS_PILL_RECIPE", "ASH_RESONANCE_BELL_RECIPE", "MINE_SWORD_BLANK_EDGE_RECIPE", "MINE_SWORD_DOSSIER_SIGIL_RECIPE", "MINE_SWORD_SIGIL_ANCHOR_RECIPE", "CORE_SEED_PILL_RECIPE", "CORE_PRESSURE_PILL_RECIPE", "CORE_LIGHT_SWORD_RECIPE", "CORE_PATTERN_TALISMAN_RECIPE", "CORE_PATTERN_SETTLED_CHARM_RECIPE");
        assertThat(recipeCodes).hasSizeGreaterThanOrEqualTo(25);
        assertThat(sectTaskCodes).contains("SECT_FIELD_DUTY", "SECT_FIELD_DEW_POUCH", "SECT_PATROL_MIST", "SECT_DONATE_STONES", "SECT_FERRY_LEDGER", "SECT_MINE_SAMPLE", "SECT_MINE_SWORD_BLANK", "SECT_MINE_SWORD_TRIAL_REVIEW", "SECT_MINE_SWORD_DOSSIER_COPY", "SECT_MINE_SWORD_SIGIL_FIELD_NOTE", "SECT_WASTE_PATROL", "SECT_SUPPLY_LEDGER", "SECT_VEIN_SAND_SAMPLE", "SECT_TIDE_INK", "SECT_VEIN_CORE", "SECT_ASH_DUST", "SECT_SCORCHED_PLATE", "SECT_CORE_LIGHT_NOTES", "SECT_CORE_PATTERN_COPY", "SECT_CORE_PATTERN_TIDE_LOG", "SECT_CORE_DAIS_PATROL");
        assertThat(titleCodes).contains("FIELD_WALKER", "DEMON_HUNTER_INITIATE", "FERRY_TIDE_LISTENER", "MINE_MARKER_KEEPER", "FLAME_WASTE_TRIALIST", "SECRET_REALM_INITIATE", "WATER_REALM_KEEPER", "FLAME_CRYPT_BREAKER", "SUPPLY_ALCHEMIST", "VEIN_STEADY_HAND", "LEDGER_KEEPER", "TIDE_SHAPER", "VEIN_MARKER", "TIDE_BLADE_CHECKER", "ASH_WASTE_SCOUT", "EMBER_EDGE_DISCIPLE", "CHARRED_BONE_WARDEN", "ASH_VAULT_BREAKER", "ASH_HEARTH_KEEPER", "CORE_SEED_GUIDE", "CORE_LIGHT_WITNESS", "CORE_PRESSURE_STEADY", "CORE_LIGHT_DUELIST", "CORE_LIGHT_SMITH", "CORE_LIGHT_EDGE_KEEPER", "CORE_LIGHT_PATHFINDER", "CORE_LIGHT_CLUE_KEEPER", "CORE_LIGHT_CHARM_WEARER", "CORE_LIGHT_SWORD_WIELDER", "CORE_LIGHT_SWORD_FORGED_HAND", "CORE_PATTERN_INSCRIBER", "CORE_PATTERN_TRACER", "CORE_PATTERN_GUARDIAN", "CORE_PATTERN_BREAKER", "CORE_PATTERN_WARDER", "CORE_PATTERN_CORRIDOR_KEEPER", "CORE_PATTERN_TUNER", "CORE_PATTERN_SETTLER", "CORE_PATTERN_CHARM_KEEPER", "CORE_PATTERN_CHARM_PATROLLER", "CORE_PATTERN_REFLOW_KEEPER", "PATTERN_INK_QUOTE_KEEPER", "PATTERN_LEDGER_KEEPER", "LEDGER_REVIEWER", "TIDEWARD_STOCKER", "BRACER_CACHE_KEEPER", "MINE_SWORD_BLANK_TRACER", "SECT_MINE_SWORD_BLANK_KEEPER", "MINE_SWORD_BLANK_TEMPERER", "MINE_SWORD_BLANK_EDGE_SMITH", "MINE_SWORD_BLANK_EDGE_WIELDER", "MINE_SWORD_BLANK_EDGE_FORGED_HAND", "MINE_SWORD_TRIAL_BREAKER", "MINE_SWORD_TRIAL_REFORGER", "SECT_MINE_SWORD_TRIAL_REVIEWER", "MINE_SWORD_TRIAL_DOSSIER_KEEPER", "MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST", "SECT_MINE_SWORD_DOSSIER_SCRIBE", "MINE_SWORD_DOSSIER_PROOFREADER", "MINE_SWORD_DOSSIER_SIGIL_SMITH", "MINE_SWORD_DOSSIER_SIGIL_WEARER", "MINE_SWORD_DOSSIER_SIGIL_REVIEWER", "MINE_SWORD_SIGIL_RETURN_TRACER", "SECT_MINE_SWORD_SIGIL_FIELD_CLERK", "MINE_SWORD_SIGIL_ANCHOR_KEEPER", "MINE_SWORD_SIGIL_ANCHOR_WEARER", "BONE_CACHE_BREAKER", "FIELD_DEW_KEEPER", "TIDEWARD_BREWER", "STREAM_JADE_CHARMER", "VEIN_GUARD_BRACER_SMITH", "ASH_GUARD_APOTHECARY", "ASH_BELL_FORGER", "ASH_BELL_KEEPER", "ASH_HEARTH_STEWARD", "DAIS_SWORD_TRACER", "CORE_PRESSURE_TRIALIST", "PATTERN_INK_POOL_KEEPER", "SETTLED_CHARM_RUBBING_KEEPER", "CORE_DAIS_PATROL_KEEPER", "SECT_PATTERN_TALISMAN_BUYER", "SECT_SHOP_BUYER", "CORE_PATTERN_TALISMAN_WEARER", "CORE_PATTERN_SETTLED_CHARM_WEARER");
        assertThat(achievementCodes).contains("SECRET_REALM_STEPS_3", "QINGXI_WATER_REALM_CLEAR", "FLAME_BONE_CRYPT_CLEAR", "ASH_REFINING_VAULT_CLEAR", "PROFESSION_SUPPLY_2", "VEIN_STEADY_CRAFT", "SUPPLY_LEDGER_CHAIN", "FERRY_SUPPLY_ROUTE", "MINE_SUPPLY_ROUTE", "WATER_NEEDLE_MASTERED", "ASH_WASTE_ROUTE", "EMBER_BLADE_MASTERED", "CHARRED_BONE_CRAFT", "ASH_HEARTH_CRAFT", "CORE_SEED_CRAFT", "CORE_LIGHT_REALM_CLEAR", "CORE_PRESSURE_PILL_CRAFT", "CORE_LIGHT_SHADE_WIN", "CORE_LIGHT_SWORD_CRAFT", "CORE_LIGHT_EDGE_TUNED", "CORE_LIGHT_RUINS_ROUTE", "CORE_LIGHT_CLUE_CHAIN", "CORE_LIGHT_CHARM_EQUIPPED", "CORE_LIGHT_SWORD_EQUIPPED", "CORE_LIGHT_SWORD_UPGRADED", "CORE_PATTERN_TALISMAN_CRAFT", "CORE_PATTERN_TRACING_DONE", "CORE_PATTERN_GUARD_LEARNED", "CORE_PATTERN_WARDEN_WIN", "CORE_PATTERN_WARDING_DONE", "CORE_PATTERN_CORRIDOR_CHAIN", "CORE_PATTERN_CORRIDOR_TUNED", "CORE_PATTERN_SETTLED_CHARM_CRAFT", "CORE_PATTERN_CHARM_TEMPERED", "CORE_PATTERN_CHARM_PATROLLED", "CORE_PATTERN_REFLOW_LEARNED", "MARKET_PATTERN_INK_TRADED", "MARKET_PATTERN_LEDGER_DONE", "MARKET_PATTERN_LEDGER_REVIEWED", "FERRY_TIDEWARD_STOCKED", "MINE_BRACER_CACHE_OPENED", "MINE_SWORD_BLANK_FRAGMENT_PRIED", "WASTE_BONE_CACHE_OPENED", "FIELD_DEW_POUCH_STABILIZED", "TIDEWARD_PILL_CRAFTED", "STREAM_JADE_CHARM_CRAFTED", "VEIN_GUARD_BRACER_CRAFTED", "ASH_GUARD_POWDER_CRAFTED", "ASH_RESONANCE_BELL_CRAFTED", "ASH_BELL_TUNED", "ASH_HEARTH_STILLED", "RUINS_DAIS_SWORD_MARK_TRACED", "RUINS_CORE_PRESSURE_TRACE_WITHSTOOD", "RUINS_PATTERN_INK_POOL_SKIMMED", "RUINS_SETTLED_CHARM_RUBBING_COPIED", "SECT_CORE_DAIS_PATROL_DONE", "SECT_CORE_PATTERN_TALISMAN_BOUGHT", "FIRST_SECT_SHOP_PURCHASE", "SECT_MINE_SWORD_BLANK_DONE", "SECT_MINE_SWORD_TRIAL_REVIEW_DONE", "MINE_SWORD_TRIAL_DOSSIER_FILED", "MINE_SWORD_TRIAL_DOSSIER_ARCHIVED", "SECT_MINE_SWORD_DOSSIER_COPIED", "MINE_SWORD_DOSSIER_PROOFED", "MINE_SWORD_DOSSIER_SIGIL_CRAFTED", "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED", "MINE_SWORD_DOSSIER_SIGIL_REVIEWED", "MINE_SWORD_SIGIL_RETURN_SLOT_SETTLED", "SECT_MINE_SWORD_SIGIL_FIELD_NOTE_DONE", "MINE_SWORD_SIGIL_ANCHOR_DONE", "MINE_SWORD_SIGIL_ANCHOR_EQUIPPED", "MINE_SWORD_BLANK_TEMPERED", "MINE_SWORD_BLANK_EDGE_CRAFTED", "MINE_SWORD_BLANK_EDGE_EQUIPPED", "MINE_SWORD_BLANK_EDGE_UPGRADED", "MINE_SWORD_TRIAL_SHADE_WIN", "MINE_SWORD_TRIAL_REFORGED", "CORE_PATTERN_TALISMAN_EQUIPPED", "CORE_PATTERN_SETTLED_CHARM_EQUIPPED");
        assertThat(mapNodeCodes).contains("QINGYUN_MARKET", "QINGXI_FERRY_NODE", "BLACKSTONE_MINE_NODE", "FLAME_WASTE_EDGE_NODE", "ANCIENT_RUINS_NODE", "CORE_LIGHT_DAIS_NODE");
        assertThat(longTaskCodes).contains("ASH_HEARTH_STILLNESS_180M", "ASH_BELL_TUNING_180M", "MINE_SWORD_BLANK_TEMPERING_150M", "MINE_SWORD_TRIAL_REFORGE_120M", "MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M", "MINE_SWORD_SIGIL_ANCHOR_240M", "CORE_LIGHT_TEMPERING_240M", "CORE_LIGHT_EDGE_TUNING_240M", "CORE_PATTERN_TRACING_210M", "CORE_PATTERN_WARDING_240M", "CORE_PATTERN_CORRIDOR_TUNING_240M", "CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M", "CORE_PATTERN_SETTLED_CHARM_PATROL_360M");
        assertThat(shopItemCodes).contains("WARM_JADE_DEW", "STREAM_JADE_CHARM", "BRINE_SPIRIT_INK", "IRON_VEIN_CORE", "TIDEWARD_PILL", "VEIN_GUARD_BRACER", "ASH_BONE_DUST", "SCORCHED_BONE_PLATE", "ASH_GUARD_POWDER", "EMBER_EDGE_RING", "CHARRED_BONE_ARMGUARD", "CORE_PRESSURE_PILL", "CORE_LIGHT_FRAGMENT", "CORE_PATTERN_TALISMAN");
        assertThat(worldStateCodes).contains("AURA_TIDE", "SECRET_REALM_GLOW", "ALCHEMY_WARMTH", "VEIN_RESONANCE", "CORE_LIGHT_RIPPLE", "CORE_PATTERN_TIDE", "MINE_TRIAL_LEDGER_WIND");
        assertThat(insertBlock(sql, "map_node")).contains("'QINGYUN_MARKET', 2001, 9301, '青云坊', 'MARKET'");
        assertThat(insertBlock(sql, "world_tile")).contains("(9301, 0, 0, 2001, 'town', 48, 1, 'TOWN', 'QINGYUN_MARKET'");
        assertThat(insertBlock(sql, "map_node")).contains("'QINGXI_FERRY_NODE', 2006, NULL, '清溪渡口', 'FERRY'");
        assertThat(insertBlock(sql, "map_node")).contains("'CORE_LIGHT_DAIS_NODE', 2005, NULL, '金丹照影台', 'RUINS', 'ANCIENT_RUINS_NODE'");
        assertThat(schemaSql).contains("realm_required VARCHAR(32) NOT NULL DEFAULT 'QI_REFINING'");
        assertThat(schemaSql).contains("condition_json JSON NULL");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_LIGHT_PRACTICE', '完成两次金丹照影修行', 'EXPLORE', 2, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_LIGHT_CLUE', '完成一次丹光照影线索', 'EXPLORE', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_RUINS_CORE_LIGHT_FILAMENT', '完成一次丹光细缕收拢', 'EXPLORE', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_RUINS_DAIS_SWORD_MARK', '完成一次台边剑痕引光', 'EXPLORE', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PATTERN_TRACING', '完成一次丹纹复描', 'LONG_TASK', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PATTERN_WARDING', '完成一次守影定纹', 'LONG_TASK', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PATTERN_CORRIDOR', '追踪一次丹纹回廊', 'EXPLORE', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PATTERN_TUNING', '完成一次回廊调纹', 'LONG_TASK', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PATTERN_SETTLED_CHARM', '重调一次丹纹定佩', 'PROFESSION_CRAFT', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PATTERN_CHARM_TEMPERING', '完成一次定佩温养', 'LONG_TASK', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PATTERN_CHARM_PATROL', '完成一次定佩巡纹', 'LONG_TASK', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_LIGHT_TEMPERING', '完成一次金丹照影温养', 'LONG_TASK', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_LIGHT_EDGE_TUNING', '完成一次丹光试锋', 'LONG_TASK', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MARKET_PATTERN_LEDGER', '完成一次青云墨账', 'EXPLORE', 1, 'QI_REFINING'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MARKET_PATTERN_LEDGER_REVIEW', '完成一次墨账复核', 'EXPLORE', 1, 'QI_REFINING'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_FERRY_TIDEWARD_STOCK', '完成一次避潮备药', 'EXPLORE', 1, 'QI_REFINING'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_BRACER_CACHE', '完成一次护脉残匣', 'EXPLORE', 1, 'QI_REFINING'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_BLANK', '完成一次剑坯矿槽引锋', 'EXPLORE', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_SECT_MINE_SWORD_BLANK', '完成一次矿槽剑坯宗门校验', 'SECT_CONTRIBUTION', 54, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_BLANK_TEMPERING', '完成一次剑坯温养', 'LONG_TASK', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_BLANK_EDGE', '完成一次矿槽温锋剑锻造', 'PROFESSION_CRAFT', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_TRIAL_SHADE', '击破一次矿槽试剑影', 'BATTLE', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_TRIAL_REFORGE', '完成一次试剑回炉', 'LONG_TASK', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_SECT_MINE_SWORD_TRIAL_REVIEW', '完成一次矿槽试剑宗门复核', 'SECT_CONTRIBUTION', 58, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_TRIAL_DOSSIER', '完成一次矿槽试剑卷宗', 'EXPLORE', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_SECT_MINE_SWORD_DOSSIER_COPY', '完成一次试剑卷宗抄录', 'SECT_CONTRIBUTION', 60, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_DOSSIER_PROOFING', '完成一次试剑卷宗校样', 'LONG_TASK', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_DOSSIER_SIGIL', '完成一次试剑校样剑印锻造', 'PROFESSION_CRAFT', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW', '完成一次试剑剑印复校', 'LONG_TASK', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_ASH_BELL_TUNING', '完成一次灰响调炉', 'LONG_TASK', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_ASH_HEARTH_STILLNESS', '完成一次熔窟定息', 'LONG_TASK', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_SEED_PILL', '完成一次凝丹引炼制', 'PROFESSION_CRAFT', 1, 'FOUNDATION'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PRESSURE_PILL', '完成一次丹压丸炼制', 'PROFESSION_CRAFT', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_LIGHT_SWORD', '完成一次丹光小剑锻造', 'PROFESSION_CRAFT', 1, 'GOLDEN_CORE'");
        assertThat(insertBlock(sql, "daily_task_template")).contains("'DAILY_CORE_PATTERN_TALISMAN', '完成一次丹纹护符绘制', 'PROFESSION_CRAFT', 1, 'GOLDEN_CORE'");
        assertNpcNarrativeFields(sql);
        assertMigrationContentMerged(sql);
        assertMapNodeRouteIntegrity(sql);

        assertReferencedCodesExist("NPC skills", directJsonArrayCodes(sql), skillCodes);
        assertReferencedCodesExist("NPC decision actions", quotedValues(insertBlock(sql, "npc_template"), "'action', '([^']+)'"), skillCodes);
        assertReferencedCodesExist("reward items", quotedValues(sql, "'code', '([^']+)', 'quantity'"), itemCodes);
        assertReferencedCodesExist("recipe items", quotedValues(insertBlock(sql, "recipe_template"), "'code', '([^']+)', 'quantity'"), itemCodes);
        assertReferencedCodesExist("schema recipe items", quotedValues(insertBlock(schemaSql, "recipe_template"), "'code', '([^']+)', 'quantity'"), itemCodes);
        assertReferencedCodesExist("secret realm reward items", quotedValues(insertBlock(sql, "secret_realm_template"), "'code', '([^']+)', 'quantity'"), itemCodes);
        assertReferencedCodesExist("event chain reward items", quotedValues(insertBlock(schemaSql, "event_step_template"), "'code', '([^']+)', 'quantity'"), itemCodes);
        assertReferencedCodesExist("achievement title rewards", quotedValues(insertBlock(sql, "achievement_template"), "'([A-Z_]+)'\\s*,\\s*1\\)"), titleCodes);
        assertReferencedCodesExist("daily task condition long task codes", taskCodeReferencesByType(insertBlock(sql, "daily_task_template"), "LONG_TASK", 3), longTaskCodes);
        assertReferencedCodesExist("daily task condition sect task codes", taskCodeReferencesByType(insertBlock(sql, "daily_task_template"), "SECT_CONTRIBUTION", 3), sectTaskCodes);
        assertReferencedCodesExist("achievement condition long task codes", taskCodeReferencesByType(insertBlock(sql, "achievement_template"), "LONG_TASK", 3), longTaskCodes);
        assertReferencedCodesExist("achievement condition sect task codes", taskCodeReferencesByType(insertBlock(sql, "achievement_template"), "SECT_CONTRIBUTION", 3), sectTaskCodes);
        assertReferencedCodesExist("daily task condition recipe codes", quotedValues(insertBlock(sql, "daily_task_template"), "'recipeCode', '([^']+)'"), recipeCodes);
        assertReferencedCodesExist("achievement condition recipe codes", quotedValues(insertBlock(sql, "achievement_template"), "'recipeCode', '([^']+)'"), recipeCodes);
        assertDailyTaskCodeConditionsUseKnownType(insertBlock(sql, "daily_task_template"), "daily task taskCode conditions", 3);
        assertAchievementTaskCodeConditionsUseKnownType(insertBlock(sql, "achievement_template"), "achievement taskCode conditions", 3);
        assertEventStepIntegrity(schemaSql, eventChainCodes);
        assertSectShopItemsExist(sql);
        assertFacilityTaskIntegrity(sql, longTaskCodes);
        assertLongTaskEquipmentRewardIntegrity(sql, itemCodes);

        Set<String> dropItems = quotedValues(sql, "'item', '([^']+)'");
        Set<String> unknownDrops = new HashSet<>();
        for (String item : dropItems) {
            if (!DROP_ALIASES.contains(item) && !itemCodes.contains(item.toUpperCase())) {
                unknownDrops.add(item);
            }
        }
        assertThat(unknownDrops).as("unknown drop aliases or item codes").isEmpty();

        Set<String> effectTypes = quotedValues(insertBlock(sql, "item_template"), "'type', '([^']+)'");
        assertThat(effectTypes).as("configured item effect types").isSubsetOf(ALLOWED_EFFECT_TYPES);

        Set<String> equipmentSlots = quotedValues(sql, "'slot', '([^']+)'");
        assertThat(equipmentSlots).as("configured equipment slots").isSubsetOf(ALLOWED_EQUIPMENT_SLOTS);

        Set<String> titleAttrs = titleAttrKeys(sql);
        assertThat(titleAttrs).as("configured title attrs").isSubsetOf(ALLOWED_TITLE_ATTRS);

        Set<String> worldModifiers = jsonObjectKeys(insertBlock(sql, "world_state_template"));
        assertThat(worldModifiers).as("configured world state modifier fields").containsAll(REQUIRED_WORLD_MODIFIERS);
        assertThat(worldModifiers).as("configured world state modifier fields").isSubsetOf(REQUIRED_WORLD_MODIFIERS);
    }

    private Set<String> codesFromInsertBlock(String sql, String table) {
        String block = insertBlock(sql, table);
        Matcher matcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*'([^']+)'").matcher(block);
        Set<String> codes = new HashSet<>();
        while (matcher.find()) {
            codes.add(matcher.group(1));
        }
        return codes;
    }

    private void assertMapNodeRouteIntegrity(String sql) {
        Set<String> regionIds = idsFromInsertBlock(sql, "map_region");
        Set<String> nodeIds = idsFromInsertBlock(sql, "map_node");
        assertThat(nodeIds).hasSizeGreaterThanOrEqualTo(10);

        Matcher nodeRegionMatcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*'[^']+'\\s*,\\s*(\\d+)").matcher(insertBlock(sql, "map_node"));
        Set<String> unknownRegionIds = new HashSet<>();
        while (nodeRegionMatcher.find()) {
            String regionId = nodeRegionMatcher.group(1);
            if (!regionIds.contains(regionId)) {
                unknownRegionIds.add(regionId);
            }
        }
        assertThat(unknownRegionIds).as("map node region ids").isEmpty();

        Matcher routeMatcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,").matcher(insertBlock(sql, "map_route"));
        Set<String> unknownNodeIds = new HashSet<>();
        while (routeMatcher.find()) {
            for (int group = 1; group <= 2; group++) {
                String nodeId = routeMatcher.group(group);
                if (!nodeIds.contains(nodeId)) {
                    unknownNodeIds.add(nodeId);
                }
            }
        }
        assertThat(unknownNodeIds).as("map route node ids").isEmpty();
        assertThat(insertBlock(sql, "map_route")).contains(
                "(15125, 15005, 15010, 'FLYING', 35, 12, 'GOLDEN_CORE'",
                "(15126, 15010, 15005, 'FLYING', 35, 12, 'GOLDEN_CORE'"
        );
    }

    private Set<String> idsFromInsertBlock(String sql, String table) {
        String block = insertBlock(sql, table);
        Matcher matcher = Pattern.compile("\\(\\s*(\\d+)\\s*,").matcher(block);
        Set<String> ids = new HashSet<>();
        while (matcher.find()) {
            ids.add(matcher.group(1));
        }
        return ids;
    }

    private void assertEventStepIntegrity(String schemaSql, Set<String> eventChainCodes) {
        Matcher matcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*'([^']+)'\\s*,\\s*(\\d+)").matcher(insertBlock(schemaSql, "event_step_template"));
        Set<String> unknownChains = new HashSet<>();
        Set<String> supplySteps = new HashSet<>();
        Set<String> ashVaultSteps = new HashSet<>();
        Set<String> coreLightSteps = new HashSet<>();
        Set<String> corePatternSteps = new HashSet<>();
        Set<String> marketPatternSteps = new HashSet<>();
        Set<String> mineSwordDossierSteps = new HashSet<>();
        while (matcher.find()) {
            String chainCode = matcher.group(1);
            if (!eventChainCodes.contains(chainCode)) {
                unknownChains.add(chainCode);
            }
            if ("SUPPLY_LEDGER_ROUTE".equals(chainCode)) {
                supplySteps.add(matcher.group(2));
            }
            if ("ASH_VAULT_CLUE".equals(chainCode)) {
                ashVaultSteps.add(matcher.group(2));
            }
            if ("CORE_LIGHT_CLUE".equals(chainCode)) {
                coreLightSteps.add(matcher.group(2));
            }
            if ("CORE_PATTERN_CORRIDOR".equals(chainCode)) {
                corePatternSteps.add(matcher.group(2));
            }
            if ("MARKET_PATTERN_LEDGER".equals(chainCode)) {
                marketPatternSteps.add(matcher.group(2));
            }
            if ("MINE_SWORD_TRIAL_DOSSIER".equals(chainCode)) {
                mineSwordDossierSteps.add(matcher.group(2));
            }
        }
        assertThat(unknownChains).as("event step chain codes").isEmpty();
        assertThat(supplySteps).as("supply ledger route steps").containsExactlyInAnyOrder("1", "2", "3");
        assertThat(ashVaultSteps).as("ash vault clue steps").containsExactlyInAnyOrder("1", "2", "3");
        assertThat(coreLightSteps).as("core light clue steps").containsExactlyInAnyOrder("1", "2", "3");
        assertThat(corePatternSteps).as("core pattern corridor steps").containsExactlyInAnyOrder("1", "2", "3");
        assertThat(marketPatternSteps).as("market pattern ledger steps").containsExactlyInAnyOrder("1", "2", "3");
        assertThat(mineSwordDossierSteps).as("mine sword trial dossier steps").containsExactlyInAnyOrder("1", "2");
    }

    private void assertFacilityTaskIntegrity(String sql, Set<String> longTaskCodes) {
        Set<String> facilityCodes = codesFromInsertBlock(sql, "facility_template");
        String block = insertBlock(sql, "facility_task");
        Matcher matcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*'([^']+)'\\s*,\\s*'([^']+)'\\s*,\\s*(\\d+)").matcher(block);
        Set<String> unknownFacilities = new HashSet<>();
        Set<String> unknownTasks = new HashSet<>();
        Set<String> coreTaskLevels = new HashSet<>();
        while (matcher.find()) {
            String facilityCode = matcher.group(1);
            String taskCode = matcher.group(2);
            if (!facilityCodes.contains(facilityCode)) {
                unknownFacilities.add(facilityCode);
            }
            if (!longTaskCodes.contains(taskCode)) {
                unknownTasks.add(taskCode);
            }
            if ("CORE_LIGHT_TEMPERING_240M".equals(taskCode)) {
                coreTaskLevels.add(matcher.group(3));
            }
        }
        assertThat(unknownFacilities).as("facility task facility codes").isEmpty();
        assertThat(unknownTasks).as("facility task long task codes").isEmpty();
        assertThat(coreTaskLevels).as("golden core cave task required levels").containsExactly("5");
    }

    private void assertLongTaskEquipmentRewardIntegrity(String sql, Set<String> itemCodes) {
        Set<String> equipmentCodes = equipmentItemCodes(sql);
        Matcher matcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*'([^']+)'[^\\n]*?JSON_OBJECT\\('exp'[^\\n]*?\\)").matcher(insertBlock(sql, "long_task_template"));
        Set<String> directEquipmentRewards = new HashSet<>();
        while (matcher.find()) {
            String taskCode = matcher.group(1);
            String row = matcher.group();
            for (String itemCode : quotedValues(row, "'code', '([^']+)', 'quantity'")) {
                if (itemCodes.contains(itemCode) && equipmentCodes.contains(itemCode)) {
                    directEquipmentRewards.add(taskCode + ":" + itemCode);
                }
            }
        }
        assertThat(directEquipmentRewards)
                .as("long task direct equipment rewards should stay explicitly reviewed")
                .isSubsetOf(ALLOWED_LONG_TASK_EQUIPMENT_REWARDS);
    }

    private Set<String> equipmentItemCodes(String sql) {
        Matcher matcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*'([^']+)'\\s*,\\s*'[^']+'\\s*,\\s*'EQUIPMENT'").matcher(insertBlock(sql, "item_template"));
        Set<String> codes = new HashSet<>();
        while (matcher.find()) {
            codes.add(matcher.group(1));
        }
        return codes;
    }

    private Set<String> idsToTemplateCodes(String sql) {
        String block = insertBlock(sql, "sect_shop_item");
        Matcher matcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*\\d+\\s*,\\s*(\\d+)\\s*,").matcher(block);
        Set<String> templateIds = new HashSet<>();
        while (matcher.find()) {
            templateIds.add(matcher.group(1));
        }
        String itemBlock = insertBlock(sql, "item_template");
        Set<String> codes = new HashSet<>();
        Matcher itemMatcher = Pattern.compile("\\(\\s*(\\d+)\\s*,\\s*'([^']+)'").matcher(itemBlock);
        while (itemMatcher.find()) {
            if (templateIds.contains(itemMatcher.group(1))) {
                codes.add(itemMatcher.group(2));
            }
        }
        return codes;
    }

    private void assertSectShopItemsExist(String sql) {
        String block = insertBlock(sql, "sect_shop_item");
        Matcher matcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*\\d+\\s*,\\s*(\\d+)\\s*,").matcher(block);
        Set<String> itemIds = new HashSet<>();
        while (matcher.find()) {
            itemIds.add(matcher.group(1));
        }
        String itemBlock = insertBlock(sql, "item_template");
        for (String itemId : itemIds) {
            assertThat(itemBlock).as("sect shop item template " + itemId).contains("(" + itemId + ",");
        }
    }

    private void assertNpcNarrativeFields(String sql) {
        String block = insertBlock(sql, "npc_template");
        assertThat(block).contains("profile_text", "opening_line", "defeat_line", "victory_line");
        for (String phrase : Set.of("灰鬃狼妖伏低身形", "守药灵傀抬起木剑", "散修劫客掂了掂符箓", "石皮山豕踏碎土埂", "遗迹剑影从碑痕中浮现", "礁壳水魅攀上湿滑木桩", "黑石矿卫拖着矿镐", "炎骨兽从热浪后方现身", "潮舟劫修踏着湿木板", "脉石潜伏者从矿壁里剥落出来", "灰骨猎修从热砂后抬起头", "焦骨巡卫从断旗阴影里站起", "丹光照影在断碑前凝成半身金影")) {
            assertThat(block).contains(phrase);
        }
    }

    private void assertMigrationContentMerged(String sql) throws Exception {
        String schemaSql = Files.readString(Path.of("src/main/resources/db/schema.sql"));
        String migrationSql = Files.readString(Path.of("src/main/resources/db/migration/V34__ferry_mine_midgame_expansion.sql"));
        for (String code : Set.of(
                "WATER_NEEDLE",
                "CRACK_STONE_STRIKE",
                "TIDE_BOAT_RAIDER",
                "VEIN_STONE_STALKER",
                "BRINE_SPIRIT_INK",
                "IRON_VEIN_CORE",
                "TIDEWARD_PILL",
                "VEIN_GUARD_BRACER",
                "BRINE_SPIRIT_INK_RECIPE",
                "TIDEWARD_PILL_RECIPE",
                "VEIN_GUARD_BRACER_RECIPE",
                "FERRY_WET_DECK",
                "MINE_GAS_SEEP",
                "MINE_OLD_INK_MARK",
                "FERRY_SUPPLY_ROUTE",
                "MINE_SUPPLY_ROUTE",
                "SECT_TIDE_INK",
                "SECT_VEIN_CORE",
                "TIDE_INK_MIX_60M",
                "VEIN_CORE_FORGE_90M"
        )) {
            assertThat(migrationSql).as("migration V34 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String flameWasteMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V35__flame_waste_foundation_bridge.sql"));
        for (String code : Set.of(
                "EMBER_BLADE",
                "ASH_BODY_GUARD",
                "ASH_BONE_HUNTER",
                "SCORCHED_BONE_SENTINEL",
                "ASH_BONE_DUST",
                "SCORCHED_BONE_PLATE",
                "ASH_GUARD_POWDER",
                "EMBER_EDGE_RING",
                "CHARRED_BONE_ARMGUARD",
                "ASH_GUARD_POWDER_RECIPE",
                "EMBER_EDGE_RING_RECIPE",
                "CHARRED_BONE_ARMGUARD_RECIPE",
                "WASTE_EMBER_RIDGE",
                "WASTE_BONE_CACHE",
                "WASTE_RESCUE_TORCH",
                "WASTE_SENTINEL_SHADOW",
                "ASH_WASTE_ROUTE",
                "EMBER_BLADE_MASTERED",
                "CHARRED_BONE_CRAFT",
                "SECT_ASH_DUST",
                "SECT_SCORCHED_PLATE",
                "ASH_BONE_SORT_120M",
                "SCORCHED_PLATE_QUENCH_150M"
        )) {
            assertThat(flameWasteMigrationSql).as("migration V35 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ashVaultMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V36__ash_refining_vault_secret_realm.sql"));
        assertThat(ashVaultMigrationSql).contains("ASH_REFINING_VAULT", "ASH_VAULT_BREAKER", "ASH_REFINING_VAULT_CLEAR");
        assertThat(sql).contains("ASH_REFINING_VAULT", "ASH_VAULT_BREAKER", "ASH_REFINING_VAULT_CLEAR");

        String ashVaultAftermathMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V38__ash_vault_aftermath_crafting.sql"));
        for (String code : Set.of(
                "ASH_HEART_CINDER",
                "VAULT_STILLNESS_PILL",
                "ASH_RESONANCE_BELL",
                "VAULT_STILLNESS_PILL_RECIPE",
                "ASH_RESONANCE_BELL_RECIPE",
                "ASH_HEARTH_STILLNESS_180M",
                "ASH_BELL_TUNING_180M",
                "ASH_HEARTH_KEEPER",
                "ASH_HEARTH_CRAFT"
        )) {
            assertThat(ashVaultAftermathMigrationSql).as("migration V38 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String foundationToCoreMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V39__foundation_to_core_preparation.sql"));
        for (String code : Set.of(
                "CORE_SEED_PILL",
                "CORE_SEED_PILL_RECIPE",
                "CORE_SEED_GUIDE",
                "CORE_SEED_CRAFT"
        )) {
            assertThat(foundationToCoreMigrationSql).as("migration V39 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreLightMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V40__golden_core_light_dais.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_DAIS",
                "CORE_LIGHT_FRAGMENT",
                "CORE_LIGHT_CHARM",
                "CORE_LIGHT_WITNESS",
                "CORE_LIGHT_REALM_CLEAR"
        )) {
            assertThat(goldenCoreLightMigrationSql).as("migration V40 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePressureMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V41__golden_core_pressure_pill.sql"));
        for (String code : Set.of(
                "CORE_PRESSURE_PILL",
                "CORE_PRESSURE_PILL_RECIPE",
                "CORE_PRESSURE_STEADY",
                "CORE_PRESSURE_PILL_CRAFT"
        )) {
            assertThat(goldenCorePressureMigrationSql).as("migration V41 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreCaveMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V42__golden_core_cave_tempering_task.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_TEMPERING_240M",
                "CAVE_DWELLING",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCoreCaveMigrationSql).as("migration V42 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreSectTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V43__golden_core_sect_task.sql"));
        for (String code : Set.of(
                "SECT_CORE_LIGHT_NOTES",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCoreSectTaskMigrationSql).as("migration V43 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreSectShopMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V44__golden_core_sect_shop.sql"));
        assertThat(goldenCoreSectShopMigrationSql).contains("6029", "260");
        assertThat(insertBlock(sql, "sect_shop_item")).contains("(9119, 4, 6029, 260, 1, 1)");

        String goldenCoreLightFragmentSectShopMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V67__golden_core_light_fragment_sect_shop.sql"));
        assertThat(goldenCoreLightFragmentSectShopMigrationSql).contains("6028", "220", "2");
        assertThat(insertBlock(sql, "sect_shop_item")).contains("(9120, 4, 6028, 220, 2, 1)");

        String goldenCoreCombatMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V45__golden_core_ruin_combat.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_SHADE",
                "GOLDEN_CORE_PRESSURE",
                "CORE_LIGHT_FRAGMENT",
                "CORE_PRESSURE_PILL"
        )) {
            assertThat(goldenCoreCombatMigrationSql).as("migration V45 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
        assertThat(insertBlock(sql, "npc_spawn")).contains("(4014, 3013, 2005, 1, 2100)");

        String goldenCoreShadeAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V46__golden_core_shade_achievement.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_SHADE_WIN",
                "CORE_LIGHT_DUELIST",
                "CORE_LIGHT_SHADE",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCoreShadeAchievementMigrationSql).as("migration V46 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternWardenMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V60__golden_core_pattern_warden.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_WARDEN",
                "CORE_PATTERN_GUARD",
                "CORE_PATTERN_WARDEN_WIN",
                "CORE_PATTERN_BREAKER",
                "CORE_PATTERN_TALISMAN"
        )) {
            assertThat(goldenCorePatternWardenMigrationSql).as("migration V60 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
        assertThat(insertBlock(sql, "npc_spawn")).contains("(4015, 3014, 2005, 1, 2400)");

        String goldenCorePatternWardingMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V61__golden_core_pattern_warding_task.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_WARDING_240M",
                "CORE_PATTERN_WARDING_DONE",
                "CORE_PATTERN_WARDER",
                "DAILY_CORE_PATTERN_WARDING",
                "CORE_PATTERN_TALISMAN"
        )) {
            assertThat(goldenCorePatternWardingMigrationSql).as("migration V61 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreLightSwordMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V47__golden_core_light_sword.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_SWORD",
                "CORE_LIGHT_SWORD_RECIPE",
                "CORE_LIGHT_SWORD_CRAFT",
                "CORE_LIGHT_SMITH",
                "CORE_LIGHT_FRAGMENT",
                "RUIN_SWORD_FRAGMENT",
                "ASH_HEART_CINDER"
        )) {
            assertThat(goldenCoreLightSwordMigrationSql).as("migration V47 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreForgingTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V48__golden_core_forging_task.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_EDGE_TUNING_240M",
                "FORGING_BENCH",
                "CORE_LIGHT_FRAGMENT",
                "RUIN_SWORD_FRAGMENT"
        )) {
            assertThat(goldenCoreForgingTaskMigrationSql).as("migration V48 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
        assertThat(insertBlock(sql, "facility_task")).contains("(11116, 'FORGING_BENCH', 'CORE_LIGHT_EDGE_TUNING_240M', 5, 1)");

        String mineSwordBlankLongTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V129__mine_sword_blank_long_task.sql"));
        for (String code : Set.of(
                "MINE_SWORD_BLANK_TEMPERING_150M",
                "剑坯温养",
                "FORGING_BENCH",
                "RUIN_SWORD_FRAGMENT",
                "ARTIFACT"
        )) {
            assertThat(mineSwordBlankLongTaskMigrationSql).as("migration V129 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
        assertThat(insertBlock(sql, "facility_task")).contains("(11122, 'FORGING_BENCH', 'MINE_SWORD_BLANK_TEMPERING_150M', 3, 1)");

        String mineSwordBlankTemperingDailyAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V130__mine_sword_blank_tempering_daily_achievement.sql"));
        for (String code : Set.of(
                "DAILY_MINE_SWORD_BLANK_TEMPERING",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_TEMPERER",
                "MINE_SWORD_BLANK_TEMPERING_150M",
                "BLACK_IRON_ORE",
                "RUIN_SWORD_FRAGMENT",
                "FOUNDATION"
        )) {
            assertThat(mineSwordBlankTemperingDailyAchievementMigrationSql).as("migration V130 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordTrialReforgeMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V135__mine_sword_trial_reforge_task.sql"));
        for (String code : Set.of(
                "MINE_SWORD_TRIAL_REFORGE_120M",
                "DAILY_MINE_SWORD_TRIAL_REFORGE",
                "MINE_SWORD_TRIAL_REFORGED",
                "MINE_SWORD_TRIAL_REFORGER",
                "FORGING_BENCH",
                "RUIN_SWORD_FRAGMENT",
                "BLACK_IRON_ORE",
                "FOUNDATION"
        )) {
            assertThat(mineSwordTrialReforgeMigrationSql).as("migration V135 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
        assertThat(insertBlock(sql, "facility_task")).contains("(11123, 'FORGING_BENCH', 'MINE_SWORD_TRIAL_REFORGE_120M', 3, 1)");

        String mineSwordBlankEdgeCraftingMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V131__mine_sword_blank_edge_crafting.sql"));
        for (String code : Set.of(
                "MINE_SWORD_BLANK_EDGE",
                "MINE_SWORD_BLANK_EDGE_RECIPE",
                "DAILY_MINE_SWORD_BLANK_EDGE",
                "MINE_SWORD_BLANK_EDGE_CRAFTED",
                "MINE_SWORD_BLANK_EDGE_SMITH",
                "RUIN_SWORD_FRAGMENT",
                "BLACK_IRON_ORE",
                "IRON_VEIN_CORE",
                "FOUNDATION"
        )) {
            assertThat(mineSwordBlankEdgeCraftingMigrationSql).as("migration V131 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordDossierSigilCraftingMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V147__mine_sword_dossier_sigil_crafting.sql"));
        for (String code : Set.of(
                "MINE_SWORD_DOSSIER_SIGIL",
                "MINE_SWORD_DOSSIER_SIGIL_RECIPE",
                "DAILY_MINE_SWORD_DOSSIER_SIGIL",
                "MINE_SWORD_DOSSIER_SIGIL_CRAFTED",
                "MINE_SWORD_DOSSIER_SIGIL_SMITH",
                "BLACK_IRON_ORE",
                "RUIN_SWORD_FRAGMENT",
                "BRINE_SPIRIT_INK",
                "FOUNDATION"
        )) {
            assertThat(mineSwordDossierSigilCraftingMigrationSql).as("migration V147 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordDossierSigilEquipAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V148__mine_sword_dossier_sigil_equip_achievement.sql"));
        for (String code : Set.of(
                "MINE_SWORD_DOSSIER_SIGIL_WEARER",
                "佩印稳卷",
                "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED",
                "EQUIP_ITEM",
                "MINE_SWORD_DOSSIER_SIGIL"
        )) {
            assertThat(mineSwordDossierSigilEquipAchievementMigrationSql).as("migration V148 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreLongTaskAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V49__golden_core_long_task_achievement.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_EDGE_TUNED",
                "CORE_LIGHT_EDGE_KEEPER",
                "CORE_LIGHT_EDGE_TUNING_240M",
                "RUIN_SWORD_FRAGMENT"
        )) {
            assertThat(goldenCoreLongTaskAchievementMigrationSql).as("migration V49 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreMapNodeMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V50__golden_core_map_node.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_DAIS_NODE",
                "ANCIENT_RUINS_NODE",
                "GOLDEN_CORE",
                "15125",
                "15126"
        )) {
            assertThat(goldenCoreMapNodeMigrationSql).as("migration V50 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreRuinExplorationMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V51__golden_core_ruin_exploration.sql"));
        for (String code : Set.of(
                "RUINS_CORE_LIGHT_FILAMENT",
                "RUINS_CORE_PRESSURE_TRACE",
                "RUINS_DAIS_SWORD_MARK",
                "CORE_LIGHT_RUINS_ROUTE",
                "CORE_LIGHT_PATHFINDER",
                "CORE_LIGHT_FRAGMENT",
                "CORE_PRESSURE_PILL"
        )) {
            assertThat(goldenCoreRuinExplorationMigrationSql).as("migration V51 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternRuinExplorationMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V68__golden_core_pattern_ruin_exploration.sql"));
        for (String code : Set.of(
                "RUINS_PATTERN_INK_POOL",
                "RUINS_SETTLED_CHARM_RUBBING",
                "SKIM_PATTERN_INK",
                "RUB_SETTLED_CHARM_TRACE",
                "BRINE_SPIRIT_INK",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCorePatternRuinExplorationMigrationSql).as("migration V68 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String marketPatternInkQuoteMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V73__market_pattern_ink_quote_exploration.sql"));
        for (String code : Set.of(
                "MARKET_PATTERN_INK_QUOTE",
                "CHECK_PATTERN_INK_QUOTE",
                "TRADE_FOR_PATTERN_INK",
                "BRINE_SPIRIT_INK",
                "青云坊墨价",
                "32"
        )) {
            assertThat(marketPatternInkQuoteMigrationSql).as("migration V73 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String marketPatternInkQuoteAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V74__market_pattern_ink_quote_achievement.sql"));
        for (String code : Set.of(
                "MARKET_PATTERN_INK_TRADED",
                "PATTERN_INK_QUOTE_KEEPER",
                "MARKET_PATTERN_INK_QUOTE",
                "TRADE_FOR_PATTERN_INK",
                "BRINE_SPIRIT_INK",
                "rewardItem"
        )) {
            assertThat(marketPatternInkQuoteAchievementMigrationSql).as("migration V74 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String marketPatternLedgerMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V75__market_pattern_ledger_event_chain.sql"));
        for (String code : Set.of(
                "MARKET_PATTERN_LEDGER",
                "QINGYUN_MARKET",
                "丹纹墨价",
                "COPY_INK_PRICE",
                "VERIFY_RUBBING",
                "FILE_PATTERN_LEDGER",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(marketPatternLedgerMigrationSql).as("migration V75 contains " + code).contains(code);
            assertThat(schemaSql + sql).as("seed files contain " + code).contains(code);
        }

        String marketPatternLedgerAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V76__market_pattern_ledger_achievement.sql"));
        for (String code : Set.of(
                "MARKET_PATTERN_LEDGER_DONE",
                "PATTERN_LEDGER_KEEPER",
                "MARKET_PATTERN_LEDGER",
                "COMPLETED",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(marketPatternLedgerAchievementMigrationSql).as("migration V76 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String marketPatternLedgerDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V77__market_pattern_ledger_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_MARKET_PATTERN_LEDGER",
                "MARKET_PATTERN_LEDGER",
                "COMPLETED",
                "BRINE_SPIRIT_INK",
                "QI_REFINING"
        )) {
            assertThat(marketPatternLedgerDailyTaskMigrationSql).as("migration V77 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String marketPatternLedgerReviewMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V78__market_pattern_ledger_review_exploration.sql"));
        for (String code : Set.of(
                "MARKET_PATTERN_LEDGER_REVIEW",
                "RECHECK_LEDGER_LINES",
                "BUY_LEDGER_INK_SAMPLE",
                "BRINE_SPIRIT_INK",
                "青云墨账复核",
                "38"
        )) {
            assertThat(marketPatternLedgerReviewMigrationSql).as("migration V78 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String marketPatternLedgerReviewAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V79__market_pattern_ledger_review_achievement.sql"));
        for (String code : Set.of(
                "MARKET_PATTERN_LEDGER_REVIEWED",
                "LEDGER_REVIEWER",
                "MARKET_PATTERN_LEDGER_REVIEW",
                "BUY_LEDGER_INK_SAMPLE",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(marketPatternLedgerReviewAchievementMigrationSql).as("migration V79 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String marketPatternLedgerReviewDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V80__market_pattern_ledger_review_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_MARKET_PATTERN_LEDGER_REVIEW",
                "MARKET_PATTERN_LEDGER_REVIEW",
                "BUY_LEDGER_INK_SAMPLE",
                "BRINE_SPIRIT_INK",
                "QI_REFINING"
        )) {
            assertThat(marketPatternLedgerReviewDailyTaskMigrationSql).as("migration V80 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineBracerCacheMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V81__mine_bracer_cache_exploration.sql"));
        for (String code : Set.of(
                "MINE_BRACER_CACHE",
                "REFIT_BRACER_LINING",
                "PRY_VEIN_CORE",
                "STONE_VEIN_SAND",
                "IRON_VEIN_CORE",
                "护脉残匣"
        )) {
            assertThat(mineBracerCacheMigrationSql).as("migration V81 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ferryTidewardStockMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V82__ferry_tideward_stock_exploration.sql"));
        for (String code : Set.of(
                "FERRY_TIDEWARD_STOCK",
                "CHECK_TIDEWARD_STOCK",
                "BUY_TIDEWARD_PILL",
                "TIDEWARD_PILL",
                "FERRY_TIDEWARD_STOCKED",
                "TIDEWARD_STOCKER"
        )) {
            assertThat(ferryTidewardStockMigrationSql).as("migration V82 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ferryTidewardStockDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V83__ferry_tideward_stock_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_FERRY_TIDEWARD_STOCK",
                "FERRY_TIDEWARD_STOCK",
                "BUY_TIDEWARD_PILL",
                "TIDEWARD_PILL",
                "WATER_SPIRIT_SHELL",
                "QI_REFINING"
        )) {
            assertThat(ferryTidewardStockDailyTaskMigrationSql).as("migration V83 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineBracerCacheDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V84__mine_bracer_cache_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_MINE_BRACER_CACHE",
                "MINE_BRACER_CACHE",
                "PRY_VEIN_CORE",
                "IRON_VEIN_CORE",
                "STONE_VEIN_SAND",
                "QI_REFINING"
        )) {
            assertThat(mineBracerCacheDailyTaskMigrationSql).as("migration V84 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineBracerCacheAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V85__mine_bracer_cache_achievement.sql"));
        for (String code : Set.of(
                "MINE_BRACER_CACHE_OPENED",
                "BRACER_CACHE_KEEPER",
                "MINE_BRACER_CACHE",
                "PRY_VEIN_CORE",
                "IRON_VEIN_CORE",
                "STONE_VEIN_SAND"
        )) {
            assertThat(mineBracerCacheAchievementMigrationSql).as("migration V85 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String wasteBoneCacheDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V86__waste_bone_cache_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_WASTE_BONE_CACHE",
                "WASTE_BONE_CACHE",
                "OPEN_CACHE",
                "SCORCHED_BONE_PLATE",
                "ASH_BONE_DUST",
                "FOUNDATION"
        )) {
            assertThat(wasteBoneCacheDailyTaskMigrationSql).as("migration V86 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String wasteBoneCacheAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V87__waste_bone_cache_achievement.sql"));
        for (String code : Set.of(
                "WASTE_BONE_CACHE_OPENED",
                "BONE_CACHE_BREAKER",
                "WASTE_BONE_CACHE",
                "OPEN_CACHE",
                "SCORCHED_BONE_PLATE",
                "ASH_BONE_DUST"
        )) {
            assertThat(wasteBoneCacheAchievementMigrationSql).as("migration V87 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String fieldDewPouchMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V88__field_dew_pouch_exploration.sql"));
        for (String code : Set.of(
                "FIELD_DEW_POUCH",
                "FILTER_WARM_DEW",
                "STABILIZE_CLEAR_PILL",
                "WARM_JADE_DEW",
                "CLEAR_TOXIN_PILL",
                "清露药囊"
        )) {
            assertThat(fieldDewPouchMigrationSql).as("migration V88 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String fieldDewPouchSectTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V89__field_dew_pouch_sect_task.sql"));
        for (String code : Set.of(
                "SECT_FIELD_DEW_POUCH",
                "整理清露药囊",
                "CLEAR_TOXIN_PILL",
                "SUPPORT",
                "26"
        )) {
            assertThat(fieldDewPouchSectTaskMigrationSql).as("migration V89 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String fieldDewPouchAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V90__field_dew_pouch_achievement.sql"));
        for (String code : Set.of(
                "FIELD_DEW_POUCH_STABILIZED",
                "FIELD_DEW_KEEPER",
                "清露成丹",
                "FIELD_DEW_POUCH",
                "STABILIZE_CLEAR_PILL",
                "CLEAR_TOXIN_PILL",
                "WARM_JADE_DEW"
        )) {
            assertThat(fieldDewPouchAchievementMigrationSql).as("migration V90 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String tidewardPillCraftAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V91__tideward_pill_craft_achievement.sql"));
        for (String code : Set.of(
                "TIDEWARD_PILL_CRAFTED",
                "TIDEWARD_BREWER",
                "潮丹入炉",
                "TIDEWARD_PILL_RECIPE",
                "PROFESSION_CRAFT",
                "WATER_SPIRIT_SHELL"
        )) {
            assertThat(tidewardPillCraftAchievementMigrationSql).as("migration V91 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String streamJadeCharmCraftAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V92__stream_jade_charm_craft_achievement.sql"));
        for (String code : Set.of(
                "STREAM_JADE_CHARM_CRAFTED",
                "STREAM_JADE_CHARMER",
                "溪玉成坠",
                "STREAM_JADE_CHARM_RECIPE",
                "PROFESSION_CRAFT",
                "STONE_VEIN_SAND"
        )) {
            assertThat(streamJadeCharmCraftAchievementMigrationSql).as("migration V92 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String veinGuardBracerCraftAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V93__vein_guard_bracer_craft_achievement.sql"));
        for (String code : Set.of(
                "VEIN_GUARD_BRACER_CRAFTED",
                "VEIN_GUARD_BRACER_SMITH",
                "护脉成甲",
                "VEIN_GUARD_BRACER_RECIPE",
                "PROFESSION_CRAFT",
                "IRON_VEIN_CORE"
        )) {
            assertThat(veinGuardBracerCraftAchievementMigrationSql).as("migration V93 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ashGuardPowderCraftAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V94__ash_guard_powder_craft_achievement.sql"));
        for (String code : Set.of(
                "ASH_GUARD_POWDER_CRAFTED",
                "ASH_GUARD_APOTHECARY",
                "灰散护脉",
                "ASH_GUARD_POWDER_RECIPE",
                "PROFESSION_CRAFT",
                "ASH_BONE_DUST"
        )) {
            assertThat(ashGuardPowderCraftAchievementMigrationSql).as("migration V94 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ashResonanceBellCraftAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V95__ash_resonance_bell_craft_achievement.sql"));
        for (String code : Set.of(
                "ASH_RESONANCE_BELL_CRAFTED",
                "ASH_BELL_FORGER",
                "灰铃定响",
                "ASH_RESONANCE_BELL_RECIPE",
                "PROFESSION_CRAFT",
                "SCORCHED_BONE_PLATE"
        )) {
            assertThat(ashResonanceBellCraftAchievementMigrationSql).as("migration V95 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ashBellTuningDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V96__ash_bell_tuning_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_ASH_BELL_TUNING",
                "完成一次灰响调炉",
                "LONG_TASK",
                "FOUNDATION",
                "ASH_BELL_TUNING_180M",
                "SCORCHED_BONE_PLATE"
        )) {
            assertThat(ashBellTuningDailyTaskMigrationSql).as("migration V96 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ashBellTuningAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V97__ash_bell_tuning_achievement.sql"));
        for (String code : Set.of(
                "ASH_BELL_TUNED",
                "ASH_BELL_KEEPER",
                "灰响入炉",
                "ASH_BELL_TUNING_180M",
                "LONG_TASK",
                "ASH_HEART_CINDER"
        )) {
            assertThat(ashBellTuningAchievementMigrationSql).as("migration V97 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ashHearthStillnessDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V98__ash_hearth_stillness_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_ASH_HEARTH_STILLNESS",
                "完成一次熔窟定息",
                "LONG_TASK",
                "FOUNDATION",
                "ASH_HEARTH_STILLNESS_180M",
                "ASH_GUARD_POWDER"
        )) {
            assertThat(ashHearthStillnessDailyTaskMigrationSql).as("migration V98 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ashHearthStillnessAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V99__ash_hearth_stillness_achievement.sql"));
        for (String code : Set.of(
                "ASH_HEARTH_STILLED",
                "ASH_HEARTH_STEWARD",
                "熔息入定",
                "ASH_HEARTH_STILLNESS_180M",
                "LONG_TASK",
                "ASH_GUARD_POWDER"
        )) {
            assertThat(ashHearthStillnessAchievementMigrationSql).as("migration V99 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreSeedPillDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V100__core_seed_pill_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_CORE_SEED_PILL",
                "完成一次凝丹引炼制",
                "PROFESSION_CRAFT",
                "FOUNDATION",
                "CORE_SEED_PILL_RECIPE",
                "VAULT_STILLNESS_PILL"
        )) {
            assertThat(coreSeedPillDailyTaskMigrationSql).as("migration V100 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String corePressurePillDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V101__core_pressure_pill_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_CORE_PRESSURE_PILL",
                "完成一次丹压丸炼制",
                "PROFESSION_CRAFT",
                "GOLDEN_CORE",
                "CORE_PRESSURE_PILL_RECIPE",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(corePressurePillDailyTaskMigrationSql).as("migration V101 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreLightSwordDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V102__core_light_sword_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_CORE_LIGHT_SWORD",
                "完成一次丹光小剑锻造",
                "PROFESSION_CRAFT",
                "GOLDEN_CORE",
                "CORE_LIGHT_SWORD_RECIPE",
                "RUIN_SWORD_FRAGMENT"
        )) {
            assertThat(coreLightSwordDailyTaskMigrationSql).as("migration V102 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String corePatternTalismanDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V103__core_pattern_talisman_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_CORE_PATTERN_TALISMAN",
                "完成一次丹纹护符绘制",
                "PROFESSION_CRAFT",
                "GOLDEN_CORE",
                "CORE_PATTERN_TALISMAN_RECIPE",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(corePatternTalismanDailyTaskMigrationSql).as("migration V103 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreLightEdgeTuningDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V104__core_light_edge_tuning_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_CORE_LIGHT_EDGE_TUNING",
                "完成一次丹光试锋",
                "LONG_TASK",
                "GOLDEN_CORE",
                "CORE_LIGHT_EDGE_TUNING_240M",
                "RUIN_SWORD_FRAGMENT"
        )) {
            assertThat(coreLightEdgeTuningDailyTaskMigrationSql).as("migration V104 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreLightTemperingDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V105__core_light_tempering_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_CORE_LIGHT_TEMPERING",
                "完成一次金丹照影温养",
                "LONG_TASK",
                "GOLDEN_CORE",
                "CORE_LIGHT_TEMPERING_240M",
                "VAULT_STILLNESS_PILL"
        )) {
            assertThat(coreLightTemperingDailyTaskMigrationSql).as("migration V105 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreLightClueDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V106__core_light_clue_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_CORE_LIGHT_CLUE",
                "完成一次丹光照影线索",
                "EXPLORE",
                "GOLDEN_CORE",
                "CORE_LIGHT_CLUE",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(coreLightClueDailyTaskMigrationSql).as("migration V106 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreLightFilamentDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V107__core_light_filament_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_RUINS_CORE_LIGHT_FILAMENT",
                "完成一次丹光细缕收拢",
                "EXPLORE",
                "GOLDEN_CORE",
                "RUINS_CORE_LIGHT_FILAMENT",
                "COLLECT_FILAMENT",
                "CORE_LIGHT_FRAGMENT",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(coreLightFilamentDailyTaskMigrationSql).as("migration V107 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String daisSwordMarkDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V108__ruins_dais_sword_mark_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_RUINS_DAIS_SWORD_MARK",
                "完成一次台边剑痕引光",
                "EXPLORE",
                "GOLDEN_CORE",
                "RUINS_DAIS_SWORD_MARK",
                "TRACE_SWORD_MARK",
                "RUIN_SWORD_FRAGMENT",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(daisSwordMarkDailyTaskMigrationSql).as("migration V108 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String daisSwordMarkAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V109__ruins_dais_sword_mark_achievement.sql"));
        for (String code : Set.of(
                "DAIS_SWORD_TRACER",
                "台痕引剑",
                "RUINS_DAIS_SWORD_MARK_TRACED",
                "台痕引锋",
                "EXPLORE",
                "RUINS_DAIS_SWORD_MARK",
                "TRACE_SWORD_MARK",
                "RUIN_SWORD_FRAGMENT",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(daisSwordMarkAchievementMigrationSql).as("migration V109 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String corePressureTraceAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V110__ruins_core_pressure_trace_achievement.sql"));
        for (String code : Set.of(
                "CORE_PRESSURE_TRIALIST",
                "金痕试压",
                "RUINS_CORE_PRESSURE_TRACE_WITHSTOOD",
                "金痕稳压",
                "EXPLORE",
                "RUINS_CORE_PRESSURE_TRACE",
                "WITHSTAND_TRACE",
                "CORE_PRESSURE_PILL",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(corePressureTraceAchievementMigrationSql).as("migration V110 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ruinsPatternInkPoolAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V111__ruins_pattern_ink_pool_achievement.sql"));
        for (String code : Set.of(
                "PATTERN_INK_POOL_KEEPER",
                "浅池撇墨",
                "RUINS_PATTERN_INK_POOL_SKIMMED",
                "浅池入墨",
                "EXPLORE",
                "RUINS_PATTERN_INK_POOL",
                "SKIM_PATTERN_INK",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(ruinsPatternInkPoolAchievementMigrationSql).as("migration V111 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ruinsSettledCharmRubbingAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V112__ruins_settled_charm_rubbing_achievement.sql"));
        for (String code : Set.of(
                "SETTLED_CHARM_RUBBING_KEEPER",
                "定佩拓痕",
                "RUINS_SETTLED_CHARM_RUBBING_COPIED",
                "定佩留痕",
                "EXPLORE",
                "RUINS_SETTLED_CHARM_RUBBING",
                "RUB_SETTLED_CHARM_TRACE",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(ruinsSettledCharmRubbingAchievementMigrationSql).as("migration V112 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V52__golden_core_daily_task.sql"));
        for (String code : Set.of(
                "realm_required",
                "DAILY_CORE_LIGHT_PRACTICE",
                "GOLDEN_CORE",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCoreDailyTaskMigrationSql).as("migration V52 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String dailyTaskDetailConditionMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V58__daily_task_detail_conditions.sql"));
        for (String code : Set.of(
                "condition_json",
                "DAILY_CORE_PATTERN_TRACING",
                "CORE_PATTERN_TRACING_210M",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(dailyTaskDetailConditionMigrationSql).as("migration V58 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCoreWorldStateMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V53__golden_core_world_state.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_RIPPLE",
                "丹光回澜",
                "explorationRewardMultiplier",
                "rareDropChanceMultiplier"
        )) {
            assertThat(goldenCoreWorldStateMigrationSql).as("migration V53 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternWorldStateMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V71__golden_core_pattern_world_state.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_TIDE",
                "丹纹回潮",
                "explorationRewardMultiplier",
                "explorationRiskMultiplier",
                "rareDropChanceMultiplier"
        )) {
            assertThat(goldenCorePatternWorldStateMigrationSql).as("migration V71 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineTrialLedgerWorldStateMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V140__mine_trial_ledger_world_state.sql"));
        for (String code : Set.of(
                "MINE_TRIAL_LEDGER_WIND",
                "试剑账风",
                "explorationRewardMultiplier",
                "explorationRiskMultiplier",
                "rareDropChanceMultiplier"
        )) {
            assertThat(mineTrialLedgerWorldStateMigrationSql).as("migration V140 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String ashVaultChainMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V37__ash_vault_event_chain.sql"));
        for (String code : Set.of(
                "ASH_VAULT_CLUE",
                "READ_ASH_GRAIN",
                "PRY_BONE_PLATE",
                "ENTER_ASH_VAULT",
                "ASH_BONE_DUST",
                "SCORCHED_BONE_PLATE",
                "ASH_GUARD_POWDER"
        )) {
            assertThat(ashVaultChainMigrationSql).as("migration V37 contains " + code).contains(code);
            assertThat(schemaSql).as("schema.sql contains " + code).contains(code);
        }

        String goldenCoreEventChainMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V54__golden_core_event_chain.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_CLUE",
                "READ_CORE_PATTERN",
                "STEADY_CORE_LIGHT",
                "ENTER_CORE_LIGHT_DAIS",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCoreEventChainMigrationSql).as("migration V54 contains " + code).contains(code);
            assertThat(schemaSql).as("schema.sql contains " + code).contains(code);
        }
        for (String code : Set.of(
                "CORE_LIGHT_CLUE_CHAIN",
                "CORE_LIGHT_CLUE_KEEPER"
        )) {
            assertThat(goldenCoreEventChainMigrationSql).as("migration V54 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternCorridorMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V62__golden_core_pattern_corridor.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_CORRIDOR",
                "ALIGN_TALISMAN_PATTERN",
                "MARK_WARDING_ROUTE",
                "丹纹余痕"
        )) {
            assertThat(goldenCorePatternCorridorMigrationSql).as("migration V62 contains " + code).contains(code);
            assertThat(schemaSql).as("schema.sql contains " + code).contains(code);
        }
        for (String code : Set.of(
                "CORE_PATTERN_CORRIDOR",
                "CORE_PATTERN_CORRIDOR_CHAIN",
                "CORE_PATTERN_CORRIDOR_KEEPER",
                "DAILY_CORE_PATTERN_CORRIDOR",
                "丹纹余痕"
        )) {
            assertThat(goldenCorePatternCorridorMigrationSql).as("migration V62 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternCorridorTuningMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V63__golden_core_pattern_corridor_tuning_task.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_CORRIDOR_TUNING_240M",
                "CORE_PATTERN_CORRIDOR_TUNED",
                "CORE_PATTERN_TUNER",
                "DAILY_CORE_PATTERN_TUNING",
                "FORGING_BENCH",
                "BRINE_SPIRIT_INK",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCorePatternCorridorTuningMigrationSql).as("migration V63 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternSettledCharmMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V64__golden_core_pattern_settled_charm.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_SETTLED_CHARM",
                "CORE_PATTERN_SETTLED_CHARM_RECIPE",
                "CORE_PATTERN_SETTLED_CHARM_CRAFT",
                "CORE_PATTERN_SETTLER",
                "CORE_PATTERN_TALISMAN",
                "CORE_LIGHT_FRAGMENT",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(goldenCorePatternSettledCharmMigrationSql).as("migration V64 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
        assertThat(schemaSql).contains("CORE_PATTERN_SETTLED_CHARM_RECIPE", "CORE_PATTERN_SETTLED_CHARM");

        String goldenCorePatternSettledCharmDailyMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V65__golden_core_pattern_settled_charm_daily.sql"));
        for (String code : Set.of(
                "DAILY_CORE_PATTERN_SETTLED_CHARM",
                "CORE_PATTERN_SETTLED_CHARM_RECIPE",
                "PROFESSION_CRAFT",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(goldenCorePatternSettledCharmDailyMigrationSql).as("migration V65 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternCharmTemperingMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V66__golden_core_settled_charm_tempering_task.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M",
                "CORE_PATTERN_CHARM_TEMPERED",
                "CORE_PATTERN_CHARM_KEEPER",
                "DAILY_CORE_PATTERN_CHARM_TEMPERING",
                "FORGING_BENCH",
                "CORE_PATTERN_SETTLED_CHARM",
                "BRINE_SPIRIT_INK",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCorePatternCharmTemperingMigrationSql).as("migration V66 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternCharmPatrolMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V69__golden_core_settled_charm_patrol_task.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_SETTLED_CHARM_PATROL_360M",
                "CORE_PATTERN_CHARM_PATROLLED",
                "CORE_PATTERN_CHARM_PATROLLER",
                "DAILY_CORE_PATTERN_CHARM_PATROL",
                "FORGING_BENCH",
                "BRINE_SPIRIT_INK",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCorePatternCharmPatrolMigrationSql).as("migration V69 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternTalismanMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V55__golden_core_pattern_talisman.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_TALISMAN",
                "CORE_PATTERN_TALISMAN_RECIPE",
                "CORE_PATTERN_TALISMAN_CRAFT",
                "CORE_PATTERN_INSCRIBER",
                "CORE_LIGHT_FRAGMENT",
                "BRINE_SPIRIT_INK",
                "ASH_RESONANCE_BELL"
        )) {
            assertThat(goldenCorePatternTalismanMigrationSql).as("migration V55 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
        assertThat(schemaSql).contains("CORE_PATTERN_TALISMAN_RECIPE", "CORE_PATTERN_TALISMAN");

        String goldenCorePatternSectTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V56__golden_core_pattern_sect_task.sql"));
        for (String code : Set.of(
                "SECT_CORE_PATTERN_COPY",
                "BRINE_SPIRIT_INK",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCorePatternSectTaskMigrationSql).as("migration V56 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternTideSectTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V72__golden_core_pattern_tide_sect_task.sql"));
        for (String code : Set.of(
                "SECT_CORE_PATTERN_TIDE_LOG",
                "BRINE_SPIRIT_INK",
                "spiritStone",
                "68"
        )) {
            assertThat(goldenCorePatternTideSectTaskMigrationSql).as("migration V72 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreDaisPatrolSectTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V113__core_dais_patrol_sect_task.sql"));
        for (String code : Set.of(
                "SECT_CORE_DAIS_PATROL",
                "巡照台边痕路",
                "SUPPORT",
                "BRINE_SPIRIT_INK",
                "spiritStone",
                "70"
        )) {
            assertThat(coreDaisPatrolSectTaskMigrationSql).as("migration V113 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordBlankSectTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V126__mine_sword_blank_sect_task.sql"));
        for (String code : Set.of(
                "SECT_MINE_SWORD_BLANK",
                "校验矿槽剑坯",
                "SUPPORT",
                "RUIN_SWORD_FRAGMENT",
                "spiritStone",
                "54"
        )) {
            assertThat(mineSwordBlankSectTaskMigrationSql).as("migration V126 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordTrialSectReviewMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V136__mine_sword_trial_sect_review.sql"));
        for (String code : Set.of(
                "SECT_MINE_SWORD_TRIAL_REVIEW",
                "复核矿槽试剑",
                "DAILY_SECT_MINE_SWORD_TRIAL_REVIEW",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_TRIAL_REVIEWER",
                "BLACK_IRON_ORE",
                "RUIN_SWORD_FRAGMENT",
                "58"
        )) {
            assertThat(mineSwordTrialSectReviewMigrationSql).as("migration V136 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordDossierSectTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V141__mine_sword_dossier_sect_task.sql"));
        for (String code : Set.of(
                "SECT_MINE_SWORD_DOSSIER_COPY",
                "抄录试剑卷宗",
                "BLACK_IRON_ORE",
                "RUIN_SWORD_FRAGMENT",
                "60"
        )) {
            assertThat(mineSwordDossierSectTaskMigrationSql).as("migration V141 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordDossierSectDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V142__mine_sword_dossier_sect_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_SECT_MINE_SWORD_DOSSIER_COPY",
                "SECT_MINE_SWORD_DOSSIER_COPY",
                "RUIN_SWORD_FRAGMENT",
                "FOUNDATION",
                "60"
        )) {
            assertThat(mineSwordDossierSectDailyTaskMigrationSql).as("migration V142 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordDossierSectAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V143__mine_sword_dossier_sect_achievement.sql"));
        for (String code : Set.of(
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "SECT_MINE_SWORD_DOSSIER_SCRIBE",
                "SECT_MINE_SWORD_DOSSIER_COPY",
                "RUIN_SWORD_FRAGMENT",
                "60"
        )) {
            assertThat(mineSwordDossierSectAchievementMigrationSql).as("migration V143 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordDossierProofingTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V144__mine_sword_dossier_proofing_task.sql"));
        for (String code : Set.of(
                "MINE_SWORD_DOSSIER_PROOFING_180M",
                "试剑卷宗校样",
                "FORGING_BENCH",
                "BLACK_IRON_ORE",
                "RUIN_SWORD_FRAGMENT",
                "52"
        )) {
            assertThat(mineSwordDossierProofingTaskMigrationSql).as("migration V144 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordDossierProofingDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V145__mine_sword_dossier_proofing_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_MINE_SWORD_DOSSIER_PROOFING",
                "MINE_SWORD_DOSSIER_PROOFING_180M",
                "BLACK_IRON_ORE",
                "FOUNDATION"
        )) {
            assertThat(mineSwordDossierProofingDailyTaskMigrationSql).as("migration V145 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordDossierProofingAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V146__mine_sword_dossier_proofing_achievement.sql"));
        for (String code : Set.of(
                "MINE_SWORD_DOSSIER_PROOFED",
                "MINE_SWORD_DOSSIER_PROOFREADER",
                "MINE_SWORD_DOSSIER_PROOFING_180M",
                "RUIN_SWORD_FRAGMENT",
                "LONG_TASK"
        )) {
            assertThat(mineSwordDossierProofingAchievementMigrationSql).as("migration V146 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordTrialDossierMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V137__mine_sword_trial_dossier_chain.sql"));
        for (String code : Set.of(
                "MINE_SWORD_TRIAL_DOSSIER",
                "矿槽试剑卷宗",
                "FILE_TRIAL_DOSSIER",
                "MINE_SWORD_TRIAL_DOSSIER_FILED",
                "MINE_SWORD_TRIAL_DOSSIER_KEEPER",
                "BLACK_IRON_ORE",
                "RUIN_SWORD_FRAGMENT"
        )) {
            assertThat(mineSwordTrialDossierMigrationSql).as("migration V137 contains " + code).contains(code);
            assertThat(schemaSql + sql).as("seed files contain " + code).contains(code);
        }

        String mineSwordTrialDossierDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V138__mine_sword_trial_dossier_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_MINE_SWORD_TRIAL_DOSSIER",
                "MINE_SWORD_TRIAL_DOSSIER",
                "COMPLETED",
                "BLACK_IRON_ORE",
                "FOUNDATION"
        )) {
            assertThat(mineSwordTrialDossierDailyTaskMigrationSql).as("migration V138 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordTrialDossierSectBranchMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V139__mine_sword_trial_dossier_sect_branch_achievement.sql"));
        for (String code : Set.of(
                "MINE_SWORD_TRIAL_DOSSIER_ARCHIVED",
                "MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST",
                "SEND_COPY_TO_SECT",
                "BLACK_IRON_ORE",
                "SECT"
        )) {
            assertThat(mineSwordTrialDossierSectBranchMigrationSql).as("migration V139 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreDaisPatrolSectAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V114__core_dais_patrol_sect_achievement.sql"));
        for (String code : Set.of(
                "CORE_DAIS_PATROL_KEEPER",
                "台痕巡记",
                "SECT_CORE_DAIS_PATROL_DONE",
                "台痕归宗",
                "SECT_CONTRIBUTION",
                "SECT_CORE_DAIS_PATROL",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(coreDaisPatrolSectAchievementMigrationSql).as("migration V114 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordBlankSectAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V127__mine_sword_blank_sect_achievement.sql"));
        for (String code : Set.of(
                "SECT_MINE_SWORD_BLANK_KEEPER",
                "矿槽归宗",
                "SECT_MINE_SWORD_BLANK_DONE",
                "SECT_MINE_SWORD_BLANK",
                "RUIN_SWORD_FRAGMENT",
                "SECT_CONTRIBUTION"
        )) {
            assertThat(mineSwordBlankSectAchievementMigrationSql).as("migration V127 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordBlankSectDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V128__mine_sword_blank_sect_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_SECT_MINE_SWORD_BLANK",
                "SECT_CONTRIBUTION",
                "SECT_MINE_SWORD_BLANK",
                "BLACK_IRON_ORE",
                "FOUNDATION",
                "54"
        )) {
            assertThat(mineSwordBlankSectDailyTaskMigrationSql).as("migration V128 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String corePatternTalismanSectShopMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V115__core_pattern_talisman_sect_shop.sql"));
        for (String code : Set.of(
                "sect_shop_item",
                "9121",
                "6116",
                "240",
                "CORE_PATTERN_TALISMAN"
        )) {
            assertThat(corePatternTalismanSectShopMigrationSql).as("migration V115 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
        assertThat(insertBlock(sql, "sect_shop_item")).contains("(9121, 4, 6116, 240, 1, 1)");

        String corePatternTalismanShopAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V116__core_pattern_talisman_shop_achievement.sql"));
        for (String code : Set.of(
                "SECT_PATTERN_TALISMAN_BUYER",
                "宗坊护符",
                "SECT_CORE_PATTERN_TALISMAN_BOUGHT",
                "宗坊入符",
                "SECT_SHOP_PURCHASE",
                "CORE_PATTERN_TALISMAN",
                "BRINE_SPIRIT_INK"
        )) {
            assertThat(corePatternTalismanShopAchievementMigrationSql).as("migration V116 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String firstSectShopPurchaseAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V117__first_sect_shop_purchase_achievement.sql"));
        for (String code : Set.of(
                "SECT_SHOP_BUYER",
                "宗坊采办",
                "FIRST_SECT_SHOP_PURCHASE",
                "宗坊初兑",
                "SECT_SHOP_PURCHASE",
                "SPIRIT_HERB"
        )) {
            assertThat(firstSectShopPurchaseAchievementMigrationSql).as("migration V117 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String corePatternTalismanEquipAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V118__core_pattern_talisman_equip_achievement.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_TALISMAN_WEARER",
                "佩纹稳息",
                "CORE_PATTERN_TALISMAN_EQUIPPED",
                "EQUIP_ITEM",
                "CORE_PATTERN_TALISMAN"
        )) {
            assertThat(corePatternTalismanEquipAchievementMigrationSql).as("migration V118 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String corePatternSettledCharmEquipAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V119__core_pattern_settled_charm_equip_achievement.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_SETTLED_CHARM_WEARER",
                "定佩合息",
                "CORE_PATTERN_SETTLED_CHARM_EQUIPPED",
                "EQUIP_ITEM",
                "CORE_PATTERN_SETTLED_CHARM"
        )) {
            assertThat(corePatternSettledCharmEquipAchievementMigrationSql).as("migration V119 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreLightCharmEquipAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V120__core_light_charm_equip_achievement.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_CHARM_WEARER",
                "丹光护坠",
                "CORE_LIGHT_CHARM_EQUIPPED",
                "EQUIP_ITEM",
                "CORE_LIGHT_CHARM"
        )) {
            assertThat(coreLightCharmEquipAchievementMigrationSql).as("migration V120 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreLightSwordEquipAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V121__core_light_sword_equip_achievement.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_SWORD_WIELDER",
                "丹光执锋",
                "CORE_LIGHT_SWORD_EQUIPPED",
                "EQUIP_ITEM",
                "CORE_LIGHT_SWORD"
        )) {
            assertThat(coreLightSwordEquipAchievementMigrationSql).as("migration V121 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordBlankEdgeEquipAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V132__mine_sword_blank_edge_equip_achievement.sql"));
        for (String code : Set.of(
                "MINE_SWORD_BLANK_EDGE_WIELDER",
                "温锋执剑",
                "MINE_SWORD_BLANK_EDGE_EQUIPPED",
                "EQUIP_ITEM",
                "MINE_SWORD_BLANK_EDGE"
        )) {
            assertThat(mineSwordBlankEdgeEquipAchievementMigrationSql).as("migration V132 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String coreLightSwordUpgradeAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V122__core_light_sword_upgrade_achievement.sql"));
        for (String code : Set.of(
                "CORE_LIGHT_SWORD_FORGED_HAND",
                "丹光淬锋",
                "CORE_LIGHT_SWORD_UPGRADED",
                "UPGRADE_EQUIPMENT",
                "CORE_LIGHT_SWORD"
        )) {
            assertThat(coreLightSwordUpgradeAchievementMigrationSql).as("migration V122 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordBlankEdgeUpgradeAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V133__mine_sword_blank_edge_upgrade_achievement.sql"));
        for (String code : Set.of(
                "MINE_SWORD_BLANK_EDGE_FORGED_HAND",
                "温锋初淬",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "UPGRADE_EQUIPMENT",
                "MINE_SWORD_BLANK_EDGE"
        )) {
            assertThat(mineSwordBlankEdgeUpgradeAchievementMigrationSql).as("migration V133 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordBlankExplorationMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V123__mine_sword_blank_exploration.sql"));
        for (String code : Set.of(
                "MINE_SWORD_BLANK_SLOT",
                "剑坯矿槽",
                "SORT_SWORD_BLANKS",
                "PRY_SHARP_FRAGMENT",
                "BLACK_IRON_ORE",
                "RUIN_SWORD_FRAGMENT"
        )) {
            assertThat(mineSwordBlankExplorationMigrationSql).as("migration V123 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordBlankAchievementMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V124__mine_sword_blank_achievement.sql"));
        for (String code : Set.of(
                "MINE_SWORD_BLANK_TRACER",
                "矿槽引锋",
                "MINE_SWORD_BLANK_FRAGMENT_PRIED",
                "MINE_SWORD_BLANK_SLOT",
                "PRY_SHARP_FRAGMENT",
                "RUIN_SWORD_FRAGMENT"
        )) {
            assertThat(mineSwordBlankAchievementMigrationSql).as("migration V124 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String mineSwordBlankDailyTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V125__mine_sword_blank_daily_task.sql"));
        for (String code : Set.of(
                "DAILY_MINE_SWORD_BLANK",
                "MINE_SWORD_BLANK_SLOT",
                "PRY_SHARP_FRAGMENT",
                "RUIN_SWORD_FRAGMENT",
                "BLACK_IRON_ORE",
                "FOUNDATION"
        )) {
            assertThat(mineSwordBlankDailyTaskMigrationSql).as("migration V125 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternLongTaskMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V57__golden_core_pattern_long_task.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_TRACING_210M",
                "CORE_PATTERN_TRACING_DONE",
                "CORE_PATTERN_TRACER",
                "FORGING_BENCH",
                "BRINE_SPIRIT_INK",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCorePatternLongTaskMigrationSql).as("migration V57 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternSkillMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V59__golden_core_pattern_skill.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_GUARD",
                "CORE_PATTERN_GUARD_LEARNED",
                "CORE_PATTERN_GUARDIAN",
                "LEARN_SKILL",
                "CORE_LIGHT_FRAGMENT"
        )) {
            assertThat(goldenCorePatternSkillMigrationSql).as("migration V59 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }

        String goldenCorePatternReflowSkillMigrationSql = Files.readString(Path.of("src/main/resources/db/migration/V70__golden_core_pattern_reflow_skill.sql"));
        for (String code : Set.of(
                "CORE_PATTERN_REFLOW",
                "CORE_PATTERN_REFLOW_LEARNED",
                "CORE_PATTERN_REFLOW_KEEPER",
                "LEARN_SKILL",
                "BRINE_SPIRIT_INK",
                "exploreRiskReduction"
        )) {
            assertThat(goldenCorePatternReflowSkillMigrationSql).as("migration V70 contains " + code).contains(code);
            assertThat(sql).as("data.sql contains " + code).contains(code);
        }
    }

    private String insertBlock(String sql, String table) {
        Pattern pattern = Pattern.compile("INSERT INTO " + table + ".*?ON DUPLICATE KEY UPDATE", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(sql);
        assertThat(matcher.find()).as("insert block for " + table).isTrue();
        return matcher.group();
    }

    private Set<String> directJsonArrayCodes(String sql) {
        Matcher matcher = Pattern.compile("JSON_ARRAY\\(([^()]*)\\)").matcher(insertBlock(sql, "npc_template"));
        Set<String> codes = new HashSet<>();
        while (matcher.find()) {
            Matcher codeMatcher = Pattern.compile("'([^']+)'").matcher(matcher.group(1));
            while (codeMatcher.find()) {
                codes.add(codeMatcher.group(1));
            }
        }
        return codes;
    }

    private Set<String> titleAttrKeys(String sql) {
        return jsonObjectKeys(insertBlock(sql, "title_template"));
    }

    private Set<String> jsonObjectKeys(String sqlBlock) {
        Matcher matcher = Pattern.compile("JSON_OBJECT\\(([^)]*)\\)").matcher(sqlBlock);
        Set<String> keys = new HashSet<>();
        while (matcher.find()) {
            Matcher keyMatcher = Pattern.compile("'([^']+)'\\s*,").matcher(matcher.group(1));
            while (keyMatcher.find()) {
                keys.add(keyMatcher.group(1));
            }
        }
        return keys;
    }

    private Set<String> quotedValues(String sql, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(sql);
        Set<String> values = new HashSet<>();
        while (matcher.find()) {
            values.add(matcher.group(1));
        }
        return values;
    }

    private void assertReferencedCodesExist(String label, Set<String> references, Set<String> knownCodes) {
        Set<String> unknown = new HashSet<>(references);
        unknown.removeAll(knownCodes);
        assertThat(unknown).as(label).isEmpty();
    }

    private void assertDailyTaskCodeConditionsUseKnownType(String insertBlock, String label, int typeColumnIndex) {
        Matcher matcher = Pattern.compile("(?m)^\\s*\\((\\d+\\s*,\\s*'[^']+'\\s*,[^\\n]*'taskCode'[^\\n]*)").matcher(insertBlock);
        Set<String> wrongTypes = new HashSet<>();
        while (matcher.find()) {
            String row = matcher.group(1);
            String[] parts = row.split(",", typeColumnIndex + 2);
            if (parts.length <= typeColumnIndex) {
                wrongTypes.add(row);
                continue;
            }
            String type = parts[typeColumnIndex].trim();
            if (!"'LONG_TASK'".equals(type) && !"'SECT_CONTRIBUTION'".equals(type)) {
                wrongTypes.add(row);
            }
        }
        assertThat(wrongTypes).as(label).isEmpty();
    }

    private Set<String> taskCodeReferencesByType(String insertBlock, String expectedType, int typeColumnIndex) {
        Matcher matcher = Pattern.compile("(?m)^\\s*\\((\\d+\\s*,\\s*'[^']+'\\s*,[^\\n]*'taskCode'[^\\n]*)").matcher(insertBlock);
        Set<String> values = new HashSet<>();
        while (matcher.find()) {
            String row = matcher.group(1);
            String[] parts = row.split(",", typeColumnIndex + 2);
            if (parts.length <= typeColumnIndex || !("'" + expectedType + "'").equals(parts[typeColumnIndex].trim())) {
                continue;
            }
            values.addAll(quotedValues(row, "'taskCode', '([^']+)'"));
        }
        return values;
    }

    private void assertAchievementTaskCodeConditionsUseKnownType(String insertBlock, String label, int typeColumnIndex) {
        Matcher matcher = Pattern.compile("(?m)^\\s*\\((\\d+\\s*,\\s*'[^']+'\\s*,[^\\n]*'taskCode'[^\\n]*)").matcher(insertBlock);
        Set<String> wrongTypes = new HashSet<>();
        while (matcher.find()) {
            String row = matcher.group(1);
            String[] parts = row.split(",", typeColumnIndex + 2);
            if (parts.length <= typeColumnIndex) {
                wrongTypes.add(row);
                continue;
            }
            String type = parts[typeColumnIndex].trim();
            if (!"'LONG_TASK'".equals(type) && !"'SECT_CONTRIBUTION'".equals(type)) {
                wrongTypes.add(row);
            }
        }
        assertThat(wrongTypes).as(label).isEmpty();
    }
}
