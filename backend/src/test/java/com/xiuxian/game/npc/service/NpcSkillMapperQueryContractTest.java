package com.xiuxian.game.npc.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class NpcSkillMapperQueryContractTest {

    private static final Path SOURCE = Path.of("src/main/java/com/xiuxian/game/npc/mapper/NpcSkillMapper.java");

    @Test
    void selectSkillsByNpcIncludesNpcAndGlobalSharedSkills() throws IOException {
        String source = Files.readString(SOURCE);

        assertThat(source).contains("availability_scope");
        assertThat(source).contains("NPC_SHARED");
        assertThat(source).contains("GLOBAL_SHARED");
        assertThat(source).contains("LEFT JOIN npc_skill ns");
        assertThat(source).contains("ns.npc_template_id = #{npcTemplateId}");
        assertThat(source).contains("ORDER BY");
    }
}
