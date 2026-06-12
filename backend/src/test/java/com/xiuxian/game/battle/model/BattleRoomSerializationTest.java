package com.xiuxian.game.battle.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * 验证一期多单位 BattleRoom 的 Jackson 往返（Redis 序列化面）：
 * 单单位房经 singleUnit 工厂构造后，player()/npc() 派生访问器序列化反序列化后仍一致；
 * 多单位房（2v2）units 列表完整往返。
 */
class BattleRoomSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private BattleFighter fighter(String id, String type, int hp) {
        return new BattleFighter(id, "单位" + id, type, 1L, "FIRE", "QI_REFINING", 1,
                hp, 100, 30, 50, 20, 8, List.of("SHIELD:2:15"));
    }

    @Test
    void singleUnitRoomRoundTripsAndDerivesPlayerNpc() throws Exception {
        BattleRoom room = BattleRoom.singleUnit(
                "room-1", 0, 1L, 3001L, null, false, false,
                null, "", null, "", "DIRECT", null, "主动挑战",
                "ACTIVE", 1, Instant.parse("2026-06-12T10:00:00Z"),
                fighter("p", "PLAYER", 80), fighter("n", "NPC", 60),
                List.of(), Map.of(), Map.of(), null, null, null, List.of("战斗开始"));

        String json = objectMapper.writeValueAsString(room);
        BattleRoom restored = objectMapper.readValue(json, BattleRoom.class);

        assertThat(restored.schemaVersion()).isEqualTo(BattleRoom.SCHEMA_VERSION);
        assertThat(restored.units()).hasSize(2);
        assertThat(restored.player()).isNotNull();
        assertThat(restored.player().hp()).isEqualTo(80);
        assertThat(restored.npc().hp()).isEqualTo(60);
        assertThat(restored.player().buffs()).containsExactly("SHIELD:2:15");
        assertThat(restored.firstAlly().controller()).isEqualTo(BattleUnit.CONTROLLER_PLAYER);
        assertThat(restored.firstEnemy().controller()).isEqualTo(BattleUnit.CONTROLLER_NPC);
        // 派生访问器不应被序列化为独立字段（避免 player/npc 重复键）
        assertThat(json).doesNotContain("\"player\":");
        assertThat(json).doesNotContain("\"npc\":");
    }

    @Test
    void multiUnitRoomRoundTripsAllUnits() throws Exception {
        List<BattleUnit> units = List.of(
                BattleUnit.ofPlayer("ALLY", 0, BattleUnit.CONTROLLER_PLAYER, 1L, fighter("a0", "PLAYER", 90)),
                BattleUnit.ofPlayer("ALLY", 1, BattleUnit.CONTROLLER_PUPPET, 2L, fighter("a1", "PLAYER", 70)),
                BattleUnit.ofNpc("ENEMY", 0, 3001L, fighter("e0", "NPC", 50)),
                BattleUnit.ofNpc("ENEMY", 1, 3002L, fighter("e1", "NPC", 40)));
        BattleRoom room = BattleRoom.singleUnit(
                "room-2v2", 0, 1L, 3001L, null, false, false,
                null, "", null, "", "HUNT", null, "结伴狩猎",
                "ACTIVE", 1, Instant.parse("2026-06-12T10:00:00Z"),
                fighter("p", "PLAYER", 90), fighter("n", "NPC", 50),
                List.of(), Map.of(), Map.of(), null, null, null, List.of("战斗开始")
        ).withUnits(units);

        String json = objectMapper.writeValueAsString(room);
        BattleRoom restored = objectMapper.readValue(json, BattleRoom.class);

        assertThat(restored.units()).hasSize(4);
        assertThat(restored.allies()).hasSize(2);
        assertThat(restored.enemies()).hasSize(2);
        assertThat(restored.allies().get(1).controller()).isEqualTo(BattleUnit.CONTROLLER_PUPPET);
        assertThat(restored.enemies().get(1).fighter().hp()).isEqualTo(40);
    }
}
