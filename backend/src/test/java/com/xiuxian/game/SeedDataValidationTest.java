package com.xiuxian.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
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
            "REDUCE_PILL_TOXIN",
            "UNLOCK_SKILL"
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

    private static final Set<String> ALLOWED_LONG_TASK_EQUIPMENT_REWARDS = Set.of(
            "CORE_PATTERN_WARDING_240M:CORE_PATTERN_TALISMAN",
            "MINE_SWORD_SIGIL_ANCHOR_240M:MINE_SWORD_SIGIL_ANCHOR"
    );

    @Test
    void controlSkillBalanceMigrationKeepsControlExpensiveAndTyped() throws Exception {
        String sql = Files.readString(Path.of("src/main/resources/db/migration/V91__skill_control_balance_and_effects.sql"));
        Map<String, ControlBalance> balances = controlBalances(sql);
        Map<String, Integer> minimumMp = Map.of(
                "QI_REFINING", 24,
                "FOUNDATION", 42,
                "GOLDEN_CORE", 70,
                "NASCHANT_SOUL", 108
        );
        Map<String, Integer> minimumCooldown = Map.of(
                "QI_REFINING", 3,
                "FOUNDATION", 3,
                "GOLDEN_CORE", 4,
                "NASCHANT_SOUL", 4
        );
        Map<String, String> realms = Map.ofEntries(
                Map.entry("QI_FIRE_SMOKE", "QI_REFINING"),
                Map.entry("QI_THUNDER_FLASH", "QI_REFINING"),
                Map.entry("QI_WIND_SNARE", "QI_REFINING"),
                Map.entry("FD_FIRE_BLIND", "FOUNDATION"),
                Map.entry("FD_THUNDER_STUN", "FOUNDATION"),
                Map.entry("FD_WIND_BIND", "FOUNDATION"),
                Map.entry("GC_FIRE_PRISON", "GOLDEN_CORE"),
                Map.entry("GC_THUNDER_CHAIN", "GOLDEN_CORE"),
                Map.entry("GC_WIND_CAGE", "GOLDEN_CORE"),
                Map.entry("NS_FIRE_SOUL_PRISON", "NASCHANT_SOUL"),
                Map.entry("NS_THUNDER_CAGE", "NASCHANT_SOUL"),
                Map.entry("NS_WIND_VOID_BIND", "NASCHANT_SOUL")
        );

        assertThat(balances.keySet()).containsExactlyInAnyOrderElementsOf(realms.keySet());
        assertThat(balances.values()).extracting(ControlBalance::controlKey).contains("STUN", "ROOT", "SILENCE");
        realms.forEach((code, realm) -> {
            ControlBalance balance = balances.get(code);
            assertThat(balance.mpCost()).as(code + " mp").isGreaterThanOrEqualTo(minimumMp.get(realm));
            assertThat(balance.cooldown()).as(code + " cooldown").isGreaterThanOrEqualTo(minimumCooldown.get(realm));
        });
    }

    @Test
    void goldenCoreNinthLayerBreakthroughUsesGoldenCorePill() throws Exception {
        String pillCoverage = Files.readString(Path.of("src/main/resources/db/migration/V28__pill_realm_coverage.sql"));
        String breakthroughFix = Files.readString(Path.of("src/main/resources/db/migration/V112__fix_golden_core_breakthrough_requirement.sql"));

        assertThat(pillCoverage).contains("'CORE_BREAKTHROUGH_PILL', '金丹破境丹'");
        assertThat(breakthroughFix).contains("CORE_BREAKTHROUGH_PILL");
        assertThat(breakthroughFix).contains("GOLDEN_CORE");
        assertThat(breakthroughFix).contains("MINOR_MERIDIAN_PILL");
    }

    @org.junit.jupiter.api.Disabled("种子数据已迁移到Flyway脚本，data.sql不再存在")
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
                "CORE_PATTERN_SETTLED_CHARM",
                "LIGHTNING_MARROW",
                "PURE_JADE_MARROW",
                "SPIRIT_SEAL_TALISMAN",
                "MYSTIC_ICE_CORE",
                "MERIDIAN_GUARD_PILL",
                "HEAVEN_MARROW_CRYSTAL",
                "CREATION_SPIRIT_DEW",
                "CHAOS_SOURCE_CORE",
                "FIVE_ELEMENT_ORIGIN"
        );
        assertThat(itemCodes).hasSizeGreaterThanOrEqualTo(40);
        assertThat(secretRealmCodes).contains("HERB_GARDEN_REALM", "RUIN_SWORD_REALM", "MINE_HEART_REALM", "QINGXI_WATER_REALM", "FLAME_BONE_CRYPT", "ASH_REFINING_VAULT", "CORE_LIGHT_DAIS");
        assertThat(secretRealmCodes).hasSizeGreaterThanOrEqualTo(7);
        assertThat(eventChainCodes).contains("HERB_FIELD_CLUE", "MINE_VEIN_DISPUTE", "SUPPLY_LEDGER_ROUTE", "ASH_VAULT_CLUE", "CORE_LIGHT_CLUE", "CORE_PATTERN_CORRIDOR", "MARKET_PATTERN_LEDGER", "MINE_SWORD_TRIAL_DOSSIER");
        assertThat(eventChainCodes).hasSizeGreaterThanOrEqualTo(9);
        assertThat(npcCodes).contains("TIDE_BOAT_RAIDER", "VEIN_STONE_STALKER", "ASH_BONE_HUNTER", "SCORCHED_BONE_SENTINEL", "CORE_LIGHT_SHADE", "CORE_PATTERN_WARDEN", "MINE_SWORD_TRIAL_SHADE");
        assertThat(npcCodes).hasSizeGreaterThanOrEqualTo(15);
        assertThat(explorationEventCodes).hasSizeGreaterThanOrEqualTo(57);
        assertThat(explorationEventCodes).contains("FERRY_SHELL_TIDE", "FERRY_TIDEWARD_STOCK", "MINE_SURFACE_ORE", "WASTE_FIRE_BONE", "FERRY_WET_DECK", "FIELD_DEW_POUCH", "MINE_GAS_SEEP", "MINE_OLD_INK_MARK", "MINE_BRACER_CACHE", "MINE_SWORD_BLANK_SLOT", "MINE_SWORD_SIGIL_RETURN_SLOT", "MINE_JADE_MARROW_SEAM", "WASTE_LIGHTNING_SCAR", "FERRY_ICE_CORE_COLD_POOL", "RUINS_CREATION_DEW_POOL", "RUINS_FIVE_ELEMENT_ORIGIN", "WASTE_EMBER_RIDGE", "WASTE_BONE_CACHE", "WASTE_RESCUE_TORCH", "WASTE_SENTINEL_SHADOW", "RUINS_CORE_LIGHT_FILAMENT", "RUINS_CORE_PRESSURE_TRACE", "RUINS_DAIS_SWORD_MARK", "RUINS_PATTERN_INK_POOL", "RUINS_SETTLED_CHARM_RUBBING", "MARKET_PATTERN_INK_QUOTE", "MARKET_PATTERN_LEDGER_REVIEW");
        assertThat(dailyTaskCodes).contains("DAILY_EXPLORE_1", "DAILY_PROFESSION_1", "DAILY_SECRET_REALM_1", "DAILY_CRAFT_SUPPLY_2", "DAILY_FERRY_MINE_BATTLE", "DAILY_CORE_LIGHT_PRACTICE", "DAILY_CORE_LIGHT_CLUE", "DAILY_RUINS_CORE_LIGHT_FILAMENT", "DAILY_RUINS_DAIS_SWORD_MARK", "DAILY_CORE_PATTERN_TRACING", "DAILY_CORE_PATTERN_WARDING", "DAILY_CORE_PATTERN_CORRIDOR", "DAILY_CORE_PATTERN_TUNING", "DAILY_CORE_PATTERN_SETTLED_CHARM", "DAILY_CORE_PATTERN_CHARM_TEMPERING", "DAILY_CORE_PATTERN_CHARM_PATROL", "DAILY_CORE_LIGHT_TEMPERING", "DAILY_CORE_LIGHT_EDGE_TUNING", "DAILY_MARKET_PATTERN_LEDGER", "DAILY_MARKET_PATTERN_LEDGER_REVIEW", "DAILY_FERRY_TIDEWARD_STOCK", "DAILY_MINE_BRACER_CACHE", "DAILY_MINE_SWORD_BLANK", "DAILY_SECT_MINE_SWORD_BLANK", "DAILY_MINE_SWORD_BLANK_TEMPERING", "DAILY_MINE_SWORD_BLANK_EDGE", "DAILY_MINE_SWORD_DOSSIER_SIGIL", "DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW", "DAILY_MINE_SWORD_SIGIL_RETURN_SLOT", "DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE", "DAILY_MINE_SWORD_SIGIL_ANCHOR", "DAILY_MINE_SWORD_TRIAL_SHADE", "DAILY_MINE_SWORD_TRIAL_REFORGE", "DAILY_SECT_MINE_SWORD_TRIAL_REVIEW", "DAILY_MINE_SWORD_TRIAL_DOSSIER", "DAILY_SECT_MINE_SWORD_DOSSIER_COPY", "DAILY_MINE_SWORD_DOSSIER_PROOFING", "DAILY_WASTE_BONE_CACHE", "DAILY_ASH_BELL_TUNING", "DAILY_ASH_HEARTH_STILLNESS", "DAILY_CORE_SEED_PILL", "DAILY_CORE_PRESSURE_PILL", "DAILY_CORE_LIGHT_SWORD", "DAILY_CORE_PATTERN_TALISMAN");
        assertThat(recipeCodes).contains("LOW_HEAL_PILL_RECIPE", "LOW_QI_PILL_RECIPE", "BONE_TEMPERING_POWDER_RECIPE", "SHADOW_RETREAT_TALISMAN_RECIPE", "WATER_SHELL_MERIDIAN_RECIPE", "BLACK_IRON_AXE_RECIPE", "FLAME_BONE_ARMOR_RECIPE", "WARM_JADE_DEW_RECIPE", "VEIN_STABILIZING_PILL_RECIPE", "STREAM_JADE_CHARM_RECIPE", "FIRE_CALM_POWDER_RECIPE", "STONE_VEIN_SAND_RECIPE", "BRINE_SPIRIT_INK_RECIPE", "TIDEWARD_PILL_RECIPE", "VEIN_GUARD_BRACER_RECIPE", "ASH_GUARD_POWDER_RECIPE", "EMBER_EDGE_RING_RECIPE", "CHARRED_BONE_ARMGUARD_RECIPE", "VAULT_STILLNESS_PILL_RECIPE", "ASH_RESONANCE_BELL_RECIPE", "MINE_SWORD_BLANK_EDGE_RECIPE", "MINE_SWORD_DOSSIER_SIGIL_RECIPE", "MINE_SWORD_SIGIL_ANCHOR_RECIPE", "SPIRIT_SEAL_TALISMAN_RECIPE", "MERIDIAN_GUARD_PILL_RECIPE", "CORE_SEED_PILL_RECIPE", "CORE_PRESSURE_PILL_RECIPE", "CORE_LIGHT_SWORD_RECIPE", "CORE_PATTERN_TALISMAN_RECIPE", "CORE_PATTERN_SETTLED_CHARM_RECIPE");
        assertThat(recipeCodes).hasSizeGreaterThanOrEqualTo(25);
        assertThat(sectTaskCodes).contains("SECT_FIELD_DUTY", "SECT_FIELD_DEW_POUCH", "SECT_PATROL_MIST", "SECT_DONATE_STONES", "SECT_FERRY_LEDGER", "SECT_MINE_SAMPLE", "SECT_MINE_SWORD_BLANK", "SECT_MINE_SWORD_TRIAL_REVIEW", "SECT_MINE_SWORD_DOSSIER_COPY", "SECT_MINE_SWORD_SIGIL_FIELD_NOTE", "SECT_WASTE_PATROL", "SECT_SUPPLY_LEDGER", "SECT_VEIN_SAND_SAMPLE", "SECT_TIDE_INK", "SECT_VEIN_CORE", "SECT_ASH_DUST", "SECT_SCORCHED_PLATE", "SECT_CORE_LIGHT_NOTES", "SECT_CORE_PATTERN_COPY", "SECT_CORE_PATTERN_TIDE_LOG", "SECT_CORE_DAIS_PATROL");
        assertThat(titleCodes).contains("FIELD_WALKER", "DEMON_HUNTER_INITIATE", "FERRY_TIDE_LISTENER", "MINE_MARKER_KEEPER", "FLAME_WASTE_TRIALIST", "SECRET_REALM_INITIATE", "WATER_REALM_KEEPER", "FLAME_CRYPT_BREAKER", "SUPPLY_ALCHEMIST", "VEIN_STEADY_HAND", "LEDGER_KEEPER", "TIDE_SHAPER", "VEIN_MARKER", "TIDE_BLADE_CHECKER", "ASH_WASTE_SCOUT", "EMBER_EDGE_DISCIPLE", "CHARRED_BONE_WARDEN", "ASH_VAULT_BREAKER", "ASH_HEARTH_KEEPER", "CORE_SEED_GUIDE", "CORE_LIGHT_WITNESS", "CORE_PRESSURE_STEADY", "CORE_LIGHT_DUELIST", "CORE_LIGHT_SMITH", "CORE_LIGHT_EDGE_KEEPER", "CORE_LIGHT_PATHFINDER", "CORE_LIGHT_CLUE_KEEPER", "CORE_LIGHT_CHARM_WEARER", "CORE_LIGHT_SWORD_WIELDER", "CORE_LIGHT_SWORD_FORGED_HAND", "CORE_PATTERN_INSCRIBER", "CORE_PATTERN_TRACER", "CORE_PATTERN_GUARDIAN", "CORE_PATTERN_BREAKER", "CORE_PATTERN_WARDER", "CORE_PATTERN_CORRIDOR_KEEPER", "CORE_PATTERN_TUNER", "CORE_PATTERN_SETTLER", "CORE_PATTERN_CHARM_KEEPER", "CORE_PATTERN_CHARM_PATROLLER", "CORE_PATTERN_REFLOW_KEEPER", "PATTERN_INK_QUOTE_KEEPER", "PATTERN_LEDGER_KEEPER", "LEDGER_REVIEWER", "TIDEWARD_STOCKER", "BRACER_CACHE_KEEPER", "MINE_SWORD_BLANK_TRACER", "SECT_MINE_SWORD_BLANK_KEEPER", "MINE_SWORD_BLANK_TEMPERER", "MINE_SWORD_BLANK_EDGE_SMITH", "MINE_SWORD_BLANK_EDGE_WIELDER", "MINE_SWORD_BLANK_EDGE_FORGED_HAND", "MINE_SWORD_TRIAL_BREAKER", "MINE_SWORD_TRIAL_REFORGER", "SECT_MINE_SWORD_TRIAL_REVIEWER", "MINE_SWORD_TRIAL_DOSSIER_KEEPER", "MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST", "SECT_MINE_SWORD_DOSSIER_SCRIBE", "MINE_SWORD_DOSSIER_PROOFREADER", "MINE_SWORD_DOSSIER_SIGIL_SMITH", "MINE_SWORD_DOSSIER_SIGIL_WEARER", "MINE_SWORD_DOSSIER_SIGIL_REVIEWER", "MINE_SWORD_SIGIL_RETURN_TRACER", "SECT_MINE_SWORD_SIGIL_FIELD_CLERK", "MINE_SWORD_SIGIL_ANCHOR_KEEPER", "MINE_SWORD_SIGIL_ANCHOR_WEARER", "BONE_CACHE_BREAKER", "FIELD_DEW_KEEPER", "TIDEWARD_BREWER", "STREAM_JADE_CHARMER", "VEIN_GUARD_BRACER_SMITH", "ASH_GUARD_APOTHECARY", "ASH_BELL_FORGER", "ASH_BELL_KEEPER", "ASH_HEARTH_STEWARD", "DAIS_SWORD_TRACER", "CORE_PRESSURE_TRIALIST", "PATTERN_INK_POOL_KEEPER", "SETTLED_CHARM_RUBBING_KEEPER", "CORE_DAIS_PATROL_KEEPER", "SECT_PATTERN_TALISMAN_BUYER", "SECT_SHOP_BUYER", "CORE_PATTERN_TALISMAN_WEARER", "CORE_PATTERN_SETTLED_CHARM_WEARER");
        assertThat(achievementCodes).contains("SECRET_REALM_STEPS_3", "QINGXI_WATER_REALM_CLEAR", "FLAME_BONE_CRYPT_CLEAR", "ASH_REFINING_VAULT_CLEAR", "PROFESSION_SUPPLY_2", "VEIN_STEADY_CRAFT", "SUPPLY_LEDGER_CHAIN", "FERRY_SUPPLY_ROUTE", "MINE_SUPPLY_ROUTE", "WATER_NEEDLE_MASTERED", "ASH_WASTE_ROUTE", "EMBER_BLADE_MASTERED", "CHARRED_BONE_CRAFT", "ASH_HEARTH_CRAFT", "CORE_SEED_CRAFT", "CORE_LIGHT_REALM_CLEAR", "CORE_PRESSURE_PILL_CRAFT", "CORE_LIGHT_SHADE_WIN", "CORE_LIGHT_SWORD_CRAFT", "CORE_LIGHT_EDGE_TUNED", "CORE_LIGHT_RUINS_ROUTE", "CORE_LIGHT_CLUE_CHAIN", "CORE_LIGHT_CHARM_EQUIPPED", "CORE_LIGHT_SWORD_EQUIPPED", "CORE_LIGHT_SWORD_UPGRADED", "CORE_PATTERN_TALISMAN_CRAFT", "CORE_PATTERN_TRACING_DONE", "CORE_PATTERN_GUARD_LEARNED", "CORE_PATTERN_WARDEN_WIN", "CORE_PATTERN_WARDING_DONE", "CORE_PATTERN_CORRIDOR_CHAIN", "CORE_PATTERN_CORRIDOR_TUNED", "CORE_PATTERN_SETTLED_CHARM_CRAFT", "CORE_PATTERN_CHARM_TEMPERED", "CORE_PATTERN_CHARM_PATROLLED", "CORE_PATTERN_REFLOW_LEARNED", "MARKET_PATTERN_INK_TRADED", "MARKET_PATTERN_LEDGER_DONE", "MARKET_PATTERN_LEDGER_REVIEWED", "FERRY_TIDEWARD_STOCKED", "MINE_BRACER_CACHE_OPENED", "MINE_SWORD_BLANK_FRAGMENT_PRIED", "WASTE_BONE_CACHE_OPENED", "FIELD_DEW_POUCH_STABILIZED", "TIDEWARD_PILL_CRAFTED", "STREAM_JADE_CHARM_CRAFTED", "VEIN_GUARD_BRACER_CRAFTED", "ASH_GUARD_POWDER_CRAFTED", "ASH_RESONANCE_BELL_CRAFTED", "ASH_BELL_TUNED", "ASH_HEARTH_STILLED", "RUINS_DAIS_SWORD_MARK_TRACED", "RUINS_CORE_PRESSURE_TRACE_WITHSTOOD", "RUINS_PATTERN_INK_POOL_SKIMMED", "RUINS_SETTLED_CHARM_RUBBING_COPIED", "SECT_CORE_DAIS_PATROL_DONE", "SECT_CORE_PATTERN_TALISMAN_BOUGHT", "FIRST_SECT_SHOP_PURCHASE", "SECT_MINE_SWORD_BLANK_DONE", "SECT_MINE_SWORD_TRIAL_REVIEW_DONE", "MINE_SWORD_TRIAL_DOSSIER_FILED", "MINE_SWORD_TRIAL_DOSSIER_ARCHIVED", "SECT_MINE_SWORD_DOSSIER_COPIED", "MINE_SWORD_DOSSIER_PROOFED", "MINE_SWORD_DOSSIER_SIGIL_CRAFTED", "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED", "MINE_SWORD_DOSSIER_SIGIL_REVIEWED", "MINE_SWORD_SIGIL_RETURN_SLOT_SETTLED", "SECT_MINE_SWORD_SIGIL_FIELD_NOTE_DONE", "MINE_SWORD_SIGIL_ANCHOR_DONE", "MINE_SWORD_SIGIL_ANCHOR_EQUIPPED", "MINE_SWORD_BLANK_TEMPERED", "MINE_SWORD_BLANK_EDGE_CRAFTED", "MINE_SWORD_BLANK_EDGE_EQUIPPED", "MINE_SWORD_BLANK_EDGE_UPGRADED", "MINE_SWORD_TRIAL_SHADE_WIN", "MINE_SWORD_TRIAL_REFORGED", "CORE_PATTERN_TALISMAN_EQUIPPED", "CORE_PATTERN_SETTLED_CHARM_EQUIPPED");
        assertThat(mapNodeCodes).contains("QINGYUN_MARKET", "QINGXI_FERRY_NODE", "BLACKSTONE_MINE_NODE", "FLAME_WASTE_EDGE_NODE", "ANCIENT_RUINS_NODE", "CORE_LIGHT_DAIS_NODE");
        assertThat(longTaskCodes).contains("ASH_HEARTH_STILLNESS_180M", "ASH_BELL_TUNING_180M", "MINE_SWORD_BLANK_TEMPERING_150M", "MINE_SWORD_TRIAL_REFORGE_120M", "MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M", "MINE_SWORD_SIGIL_ANCHOR_240M", "CORE_LIGHT_TEMPERING_240M", "CORE_LIGHT_EDGE_TUNING_240M", "CORE_PATTERN_TRACING_210M", "CORE_PATTERN_WARDING_240M", "CORE_PATTERN_CORRIDOR_TUNING_240M", "CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M", "CORE_PATTERN_SETTLED_CHARM_PATROL_360M");
        assertThat(shopItemCodes).contains("WARM_JADE_DEW", "STREAM_JADE_CHARM", "BRINE_SPIRIT_INK", "IRON_VEIN_CORE", "TIDEWARD_PILL", "VEIN_GUARD_BRACER", "ASH_BONE_DUST", "SCORCHED_BONE_PLATE", "ASH_GUARD_POWDER", "EMBER_EDGE_RING", "CHARRED_BONE_ARMGUARD", "CORE_PRESSURE_PILL", "CORE_LIGHT_FRAGMENT", "CORE_PATTERN_TALISMAN", "PURE_JADE_MARROW", "SPIRIT_SEAL_TALISMAN", "MERIDIAN_GUARD_PILL", "CREATION_SPIRIT_DEW", "FIVE_ELEMENT_ORIGIN");
        assertThat(worldStateCodes).contains("AURA_TIDE", "SECRET_REALM_GLOW", "ALCHEMY_WARMTH", "VEIN_RESONANCE", "CORE_LIGHT_RIPPLE", "CORE_PATTERN_TIDE", "MINE_TRIAL_LEDGER_WIND");
        assertThat(insertBlock(sql, "map_node")).contains("'QINGYUN_MARKET', 2001, '青云坊', 'MARKET'");
        assertThat(insertBlock(sql, "map_node")).contains("'QINGXI_FERRY_NODE', 2006, '清溪渡口', 'FERRY'");
        assertThat(insertBlock(sql, "map_node")).contains("'CORE_LIGHT_DAIS_NODE', 2005, '金丹照影台', 'RUINS', 'ANCIENT_RUINS_NODE'");
        assertThat(schemaSql).contains("CREATE TABLE IF NOT EXISTS map_node_item_drop");
        assertThat(schemaSql).contains("CONSTRAINT fk_map_node_item_drop_node FOREIGN KEY (map_node_id) REFERENCES map_node(id)");
        assertThat(schemaSql).doesNotContain("resource_drop_json JSON NULL");
        assertThat(sql).contains("INSERT INTO map_node_item_drop");
        assertThat(sql).contains("JOIN item_template item ON item.code = 'CORE_LIGHT_FRAGMENT'");
        assertThat(sql).contains("WHERE mn.code IN ('CORE_LIGHT_DAIS_NODE')");
        assertThat(schemaSql).doesNotContain("JSON_SEARCH(mn.resource_tags_json");
        assertThat(sql).doesNotContain("JSON_SEARCH(mn.resource_tags_json");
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
        assertSpiritRootMaterialSources(sql, shopItemCodes);
        assertFlywayMigrationVersionsUnique();
        assertMigrationExplicitIdAssignmentsConsistent();
        assertFacilityTaskIntegrity(sql, longTaskCodes);
        assertLongTaskEquipmentRewardIntegrity(sql, itemCodes);

        Map<String, String> itemAliases = itemAliases(sql);
        Set<String> invalidAliasTargets = new HashSet<>();
        for (String canonicalCode : itemAliases.values()) {
            if (!"SPIRIT_STONE".equals(canonicalCode) && !itemCodes.contains(canonicalCode)) {
                invalidAliasTargets.add(canonicalCode);
            }
        }
        assertThat(invalidAliasTargets).as("item alias canonical codes").isEmpty();

        Set<String> dropItems = quotedValues(sql, "'item', '([^']+)'");
        Set<String> unknownDrops = new HashSet<>();
        for (String item : dropItems) {
            if (!itemAliases.containsKey(item) && !itemCodes.contains(item.toUpperCase())) {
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
        String releaseBaselineSql = Files.readString(Path.of("src/main/resources/db/migration/V1__release_baseline.sql"));
        String spiritRootChangeSql = Files.readString(Path.of("src/main/resources/db/migration/V6__spirit_root_change.sql"));
        String spiritRootSourcesSql = Files.readString(Path.of("src/main/resources/db/migration/V7__spirit_root_material_sources.sql"));

        assertThat(releaseBaselineSql).contains(
                "Release baseline for an empty production database",
                "CREATE TABLE IF NOT EXISTS player",
                "CREATE TABLE IF NOT EXISTS map_route",
                "INSERT INTO skill",
                "INSERT INTO map_node",
                "INSERT INTO map_route",
                "CORE_PATTERN_SETTLED_CHARM_RECIPE",
                "MINE_SWORD_TRIAL_DOSSIER",
                "CANGLAN_SEA",
                "TIDE_SOUND_PORT_NODE"
        );
        assertThat(releaseBaselineSql).doesNotContain("spirit_root_change_record", "LIGHTNING_MARROW");
        assertThat(spiritRootChangeSql).contains(
                "CREATE TABLE IF NOT EXISTS spirit_root_change_record",
                "LIGHTNING_MARROW",
                "CHAOS_SOURCE_CORE"
        );
        assertThat(spiritRootSourcesSql).contains(
                "SPIRIT_SEAL_TALISMAN_RECIPE",
                "MINE_JADE_MARROW_SEAM",
                "HEAVEN_MARROW_CRYSTAL",
                "CHAOS_SOURCE_CORE"
        );
    }

    private void assertSpiritRootMaterialSources(String sql, Set<String> shopItemCodes) {
        String sourceBlocks = insertBlock(sql, "recipe_template")
                + insertBlock(sql, "exploration_event_template")
                + insertBlock(sql, "secret_realm_template")
                + shopItemCodes;
        for (String materialCode : Set.of(
                "LIGHTNING_MARROW",
                "PURE_JADE_MARROW",
                "SPIRIT_SEAL_TALISMAN",
                "MYSTIC_ICE_CORE",
                "MERIDIAN_GUARD_PILL",
                "HEAVEN_MARROW_CRYSTAL",
                "CREATION_SPIRIT_DEW",
                "CHAOS_SOURCE_CORE",
                "FIVE_ELEMENT_ORIGIN"
        )) {
            assertThat(sourceBlocks).as("spirit root material source for " + materialCode).contains(materialCode);
        }
    }

    private void assertFlywayMigrationVersionsUnique() throws Exception {
        Set<String> versions = new HashSet<>();
        Set<String> duplicates = new HashSet<>();
        try (var files = Files.list(Path.of("src/main/resources/db/migration"))) {
            files.map(path -> path.getFileName().toString())
                    .filter(name -> name.matches("V\\d+__.*\\.sql"))
                    .forEach(name -> {
                        String version = name.substring(1, name.indexOf("__"));
                        if (!versions.add(version)) {
                            duplicates.add(version);
                        }
                    });
        }
        assertThat(duplicates).as("duplicate Flyway migration versions").isEmpty();
        assertThat(versions).contains("1", "2", "3", "4", "5", "6", "7", "8", "9");
    }

    private void assertMigrationExplicitIdAssignmentsConsistent() throws Exception {
        Map<String, String> assignments = new java.util.HashMap<>();
        Map<String, String> sources = new java.util.HashMap<>();
        Set<String> conflicts = new HashSet<>();
        try (var files = Files.list(Path.of("src/main/resources/db/migration"))) {
            for (Path path : files.filter(p -> p.getFileName().toString().matches("V\\d+__.*\\.sql")).toList()) {
                String source = path.getFileName().toString();
                String migrationSql = Files.readString(path);
                recordCodeAssignments(migrationSql, source, "item_template", assignments, sources, conflicts);
                recordCodeAssignments(migrationSql, source, "recipe_template", assignments, sources, conflicts);
                recordSectShopAssignments(migrationSql, source, assignments, sources, conflicts);
            }
        }
        assertThat(conflicts).as("conflicting explicit migration id assignments").isEmpty();
    }

    private void recordCodeAssignments(
            String sql,
            String source,
            String table,
            Map<String, String> assignments,
            Map<String, String> sources,
            Set<String> conflicts
    ) {
        Matcher blockMatcher = Pattern.compile("INSERT INTO\\s+" + table + "\\s*\\([^;]+?VALUES\\s*(.*?)(?:ON DUPLICATE KEY UPDATE|;)", Pattern.DOTALL | Pattern.CASE_INSENSITIVE).matcher(sql);
        while (blockMatcher.find()) {
            Matcher rowMatcher = Pattern.compile("\\(\\s*(\\d+)\\s*,\\s*'([^']+)'").matcher(blockMatcher.group(1));
            while (rowMatcher.find()) {
                recordAssignment(table + ":" + rowMatcher.group(1), rowMatcher.group(2), source, assignments, sources, conflicts);
            }
        }
    }

    private void recordSectShopAssignments(
            String sql,
            String source,
            Map<String, String> assignments,
            Map<String, String> sources,
            Set<String> conflicts
    ) {
        Matcher blockMatcher = Pattern.compile("INSERT INTO\\s+sect_shop_item\\s*\\([^;]+?VALUES\\s*(.*?)(?:ON DUPLICATE KEY UPDATE|;)", Pattern.DOTALL | Pattern.CASE_INSENSITIVE).matcher(sql);
        while (blockMatcher.find()) {
            Matcher rowMatcher = Pattern.compile("\\(\\s*(\\d+)\\s*,\\s*\\d+\\s*,\\s*(\\d+)\\s*,").matcher(blockMatcher.group(1));
            while (rowMatcher.find()) {
                recordAssignment("sect_shop_item:" + rowMatcher.group(1), rowMatcher.group(2), source, assignments, sources, conflicts);
            }
        }
    }

    private void recordAssignment(
            String key,
            String value,
            String source,
            Map<String, String> assignments,
            Map<String, String> sources,
            Set<String> conflicts
    ) {
        String existing = assignments.putIfAbsent(key, value);
        if (existing == null) {
            sources.put(key, source);
        } else if (!existing.equals(value)) {
            conflicts.add(key + " => " + existing + " in " + sources.get(key) + ", " + value + " in " + source);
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

    private Map<String, String> itemAliases(String sql) {
        java.util.LinkedHashMap<String, String> aliases = new java.util.LinkedHashMap<>();
        Matcher matcher = Pattern.compile("\\('([^']+)'\\s*,\\s*'([^']+)'\\s*,").matcher(insertBlock(sql, "item_alias"));
        while (matcher.find()) {
            aliases.put(matcher.group(1), matcher.group(2));
        }
        return aliases;
    }

    private Map<String, ControlBalance> controlBalances(String sql) {
        java.util.LinkedHashMap<String, ControlBalance> balances = new java.util.LinkedHashMap<>();
        Matcher matcher = Pattern.compile("SELECT\\s+'([^']+)'\\s+AS\\s+code,\\s*(\\d+)\\s+AS\\s+mp_cost,\\s*(\\d+)\\s+AS\\s+cooldown,\\s*'([^']+)'\\s+AS\\s+control_key", Pattern.CASE_INSENSITIVE).matcher(sql);
        while (matcher.find()) {
            balances.put(matcher.group(1), new ControlBalance(
                    Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(3)),
                    matcher.group(4)
            ));
        }
        Matcher unionMatcher = Pattern.compile("UNION\\s+ALL\\s+SELECT\\s+'([^']+)',\\s*(\\d+),\\s*(\\d+),\\s*'([^']+)'", Pattern.CASE_INSENSITIVE).matcher(sql);
        while (unionMatcher.find()) {
            balances.put(unionMatcher.group(1), new ControlBalance(
                    Integer.parseInt(unionMatcher.group(2)),
                    Integer.parseInt(unionMatcher.group(3)),
                    unionMatcher.group(4)
            ));
        }
        return balances;
    }

    private record ControlBalance(int mpCost, int cooldown, String controlKey) {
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
