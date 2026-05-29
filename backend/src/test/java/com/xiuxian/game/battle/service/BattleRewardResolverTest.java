package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.world.dto.WorldStateResponse;
import com.xiuxian.game.world.service.WorldService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BattleRewardResolverTest {

    private static final long PLAYER_ID = 1L;

    private DropTableParser dropTableParser;
    private RewardService rewardService;
    private ObjectMapper objectMapper;
    private WorldService worldService;
    private BattleRewardResolver resolver;

    @BeforeEach
    void setUp() {
        dropTableParser = mock(DropTableParser.class);
        rewardService = mock(RewardService.class);
        objectMapper = new ObjectMapper();
        worldService = mock(WorldService.class);
        when(worldService.today()).thenReturn(new WorldStateResponse(
                LocalDate.now(),
                "BEAST_RESTLESS",
                "妖兽躁动",
                "战斗收益提升。",
                BigDecimal.ONE,
                BigDecimal.valueOf(1.12),
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.valueOf(1.25),
                LocalDateTime.now()
        ));
        resolver = new BattleRewardResolver(dropTableParser, rewardService, objectMapper, worldService);
    }

    @Test
    void grantWinnerBuildsRewardDslAndDelegatesToRewardService() throws Exception {
        NpcTemplate npc = npc();
        when(dropTableParser.parse(npc.getDropTableJson())).thenReturn(List.of(
                new DropSpec("SPIRIT_STONE", 1.0D, 5, 5, 0),
                new DropSpec("WOLF_FANG", 1.0D, 0, 0, 2),
                new DropSpec("LOW_QI_PILL", 0.0D, 0, 0, 1)
        ));
        RewardSummary summary = new RewardSummary(240, 45, List.of("狼妖獠牙 x2"), List.of("获得修为 240"));
        when(rewardService.grant(
                eq(PLAYER_ID),
                org.mockito.ArgumentMatchers.any(String.class),
                eq("BATTLE"),
                eq("WILD_WOLF_DEMON"),
                eq(BigDecimal.valueOf(1.12))
        ))
                .thenReturn(summary);

        RewardSummary response = resolver.grantWinner(PLAYER_ID, npc);

        assertThat(response).isSameAs(summary);
        ArgumentCaptor<String> rewardJson = ArgumentCaptor.forClass(String.class);
        verify(rewardService).grant(eq(PLAYER_ID), rewardJson.capture(), eq("BATTLE"), eq("WILD_WOLF_DEMON"), eq(BigDecimal.valueOf(1.12)));
        JsonNode reward = objectMapper.readTree(rewardJson.getValue());
        assertThat(reward.path("exp").asLong()).isEqualTo(240);
        assertThat(reward.path("spiritStone").asLong()).isEqualTo(45);
        assertThat(reward.path("items")).hasSize(1);
        assertThat(reward.path("items").get(0).path("code").asText()).isEqualTo("WOLF_FANG");
        assertThat(reward.path("items").get(0).path("quantity").asInt()).isEqualTo(2);
    }

    @Test
    void buildRewardJsonUsesBaseRewardWhenDropTableIsEmpty() throws Exception {
        NpcTemplate npc = npc();
        npc.setRealmLevel(0);
        when(dropTableParser.parse(npc.getDropTableJson())).thenReturn(List.of());

        JsonNode reward = objectMapper.readTree(resolver.buildRewardJson(npc));

        assertThat(reward.path("exp").asLong()).isEqualTo(120);
        assertThat(reward.path("spiritStone").asLong()).isEqualTo(20);
        assertThat(reward.path("items")).isEmpty();
    }

    private NpcTemplate npc() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(3001L);
        npc.setCode("WILD_WOLF_DEMON");
        npc.setRealmLevel(2);
        npc.setDropTableJson("[{\"item\":\"spirit_stone\",\"min\":5,\"max\":5}]");
        return npc;
    }
}
