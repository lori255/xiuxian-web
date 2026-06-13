package com.xiuxian.game.npc.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class NpcBasicStrikeMigrationTest {

    private static final Path MIGRATION = Path.of("src/main/resources/db/migration/V106__npc_basic_strike.sql");

    @Test
    void migrationSeedsBasicStrikeSkillAndBackfillsNpcSkillBindings() throws IOException {
        String sql = Files.readString(MIGRATION);

        assertThat(sql).contains("ALTER TABLE skill");
        assertThat(sql).contains("ADD COLUMN availability_scope");
        assertThat(sql).contains("INSERT INTO skill");
        assertThat(sql).contains("'BASIC_STRIKE'");
        assertThat(sql).contains("'普通攻击'");
        assertThat(sql).contains("'NPC_SHARED'");
        assertThat(sql).contains("'ATTACK'");
        assertThat(sql).contains("'QI_REFINING'");
        assertThat(sql).contains("damage = VALUES(damage)");
        assertThat(sql).contains("mp_cost = VALUES(mp_cost)");
        assertThat(sql).contains("cooldown = VALUES(cooldown)");
        assertThat(sql).doesNotContain("INSERT INTO npc_skill");
    }
}
