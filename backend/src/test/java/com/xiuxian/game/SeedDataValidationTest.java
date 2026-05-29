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

        assertThat(skillCodes).contains("BASIC_SWORD_QI", "BASIC_CLAW");
        assertThat(itemCodes).contains("LOW_HEAL_PILL", "LOW_QI_PILL", "CLEAR_TOXIN_PILL");

        assertReferencedCodesExist("NPC skills", directJsonArrayCodes(sql), skillCodes);
        assertReferencedCodesExist("NPC decision actions", quotedValues(sql, "'action', '([^']+)'"), skillCodes);
        assertReferencedCodesExist("reward items", quotedValues(sql, "'code', '([^']+)', 'quantity'"), itemCodes);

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
