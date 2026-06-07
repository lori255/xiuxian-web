package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.entity.PlayerIntel;
import com.xiuxian.game.exploration.mapper.PlayerIntelMapper;
import com.xiuxian.game.meta.service.DisplayNameService;
import com.xiuxian.game.support.GameConfigStub;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class PlayerIntelServiceTest {

    private PlayerIntelMapper playerIntelMapper;
    private PlayerIntelService service;

    @BeforeEach
    void setUp() {
        playerIntelMapper = mock(PlayerIntelMapper.class);
        DisplayNameService displayNameService = mock(DisplayNameService.class);
        when(displayNameService.sourceTypeLabel("WORLD_TILE")).thenReturn("世界地块");
        when(displayNameService.sourceLabel("WORLD_TILE", "100:SCOUT")).thenReturn("青木林");
        service = new PlayerIntelService(playerIntelMapper, displayNameService, new ObjectMapper(), GameConfigStub.create());
    }

    @Test
    void recordCreatesNewIntelWithChineseSummary() {
        when(playerIntelMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(playerIntelMapper.insert(any(PlayerIntel.class))).thenReturn(1);

        PlayerIntelResponse response = service.record(
                1L,
                "ENCOUNTER",
                "WORLD_TILE",
                "100:SCOUT",
                "发现敌踪：山林妖兽",
                Map.of("summary", "敌踪在青木林边缘出现"),
                "/battle?npc=3001",
                LocalDateTime.now().plusDays(1)
        );

        assertThat(response.title()).isEqualTo("发现敌踪：山林妖兽");
        assertThat(response.intelTypeName()).isEqualTo("敌踪情报");
        assertThat(response.summary()).isEqualTo("敌踪在青木林边缘出现");
        assertThat(response.routeTarget()).isEqualTo("/battle?npc=3001");
        verify(playerIntelMapper).insert(any(PlayerIntel.class));
    }

    @Test
    void recentFiltersExpiredAndMapsSummary() {
        PlayerIntel intel = new PlayerIntel();
        intel.setId(10L);
        intel.setPlayerId(1L);
        intel.setIntelType("RESOURCE");
        intel.setSourceType("WORLD_TILE");
        intel.setSourceId("100:GATHER");
        intel.setTitle("发现资源：灵草");
        intel.setContentJson("{\"summary\":\"灵草可用于炼丹\"}");
        intel.setVisibility("PRIVATE");
        intel.setRouteTarget("/world");
        intel.setCreatedAt(LocalDateTime.now());
        when(playerIntelMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(intel));

        List<PlayerIntelResponse> responses = service.recent(1L, 8);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).intelTypeName()).isEqualTo("资源情报");
        assertThat(responses.get(0).summary()).isEqualTo("灵草可用于炼丹");
    }
}
