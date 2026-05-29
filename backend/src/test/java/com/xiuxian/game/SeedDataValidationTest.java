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

    @Test
    void seedDataReferencesKnownSkillsItemsAndEffects() throws Exception {
        String sql = Files.readString(Path.of("src/main/resources/db/data.sql"));
        Set<String> skillCodes = codesFromInsertBlock(sql, "skill");
        Set<String> itemCodes = codesFromInsertBlock(sql, "item_template");
        Set<String> npcCodes = codesFromInsertBlock(sql, "npc_template");
        Set<String> explorationEventCodes = codesFromInsertBlock(sql, "exploration_event_template");
        Set<String> sectTaskCodes = codesFromInsertBlock(sql, "sect_task_template");
        Set<String> titleCodes = codesFromInsertBlock(sql, "title_template");

        assertThat(skillCodes).contains("BASIC_SWORD_QI", "BASIC_CLAW");
        assertThat(itemCodes).contains("LOW_HEAL_PILL", "LOW_QI_PILL", "CLEAR_TOXIN_PILL");
        assertThat(itemCodes).hasSizeGreaterThanOrEqualTo(10);
        assertThat(npcCodes).hasSizeGreaterThanOrEqualTo(5);
        assertThat(explorationEventCodes).hasSizeGreaterThanOrEqualTo(20);
        assertThat(sectTaskCodes).contains("SECT_FIELD_DUTY", "SECT_PATROL_MIST", "SECT_DONATE_STONES");
        assertThat(titleCodes).contains("FIELD_WALKER", "DEMON_HUNTER_INITIATE");
        assertNpcNarrativeFields(sql);

        assertReferencedCodesExist("NPC skills", directJsonArrayCodes(sql), skillCodes);
        assertReferencedCodesExist("NPC decision actions", quotedValues(sql, "'action', '([^']+)'"), skillCodes);
        assertReferencedCodesExist("reward items", quotedValues(sql, "'code', '([^']+)', 'quantity'"), itemCodes);
        assertReferencedCodesExist("achievement title rewards", quotedValues(insertBlock(sql, "achievement_template"), "'([A-Z_]+)'\\s*,\\s*1\\)"), titleCodes);
        assertSectShopItemsExist(sql);

        Set<String> dropItems = quotedValues(sql, "'item', '([^']+)'");
        Set<String> unknownDrops = new HashSet<>();
        for (String item : dropItems) {
            if (!DROP_ALIASES.contains(item) && !itemCodes.contains(item.toUpperCase())) {
                unknownDrops.add(item);
            }
        }
        assertThat(unknownDrops).as("unknown drop aliases or item codes").isEmpty();

        Set<String> effectTypes = quotedValues(sql, "'type', '([^']+)'");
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
        for (String phrase : Set.of("灰鬃狼妖伏低身形", "守药灵傀抬起木剑", "散修劫客掂了掂符箓", "石皮山豕踏碎土埂", "遗迹剑影从碑痕中浮现")) {
            assertThat(block).contains(phrase);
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
}
