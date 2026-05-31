package com.xiuxian.game.common.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.dto.ResolveExploreRequest;
import com.xiuxian.game.world.entity.MapRegion;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import static org.assertj.core.api.Assertions.assertThat;

class JacksonConfigTest {

    @Test
    void serializesOnlyLongIdFieldsAsStringsAndAcceptsStringLongRequests() throws Exception {
        Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
        new JacksonConfig().idFieldsAsStringCustomizer().customize(builder);
        ObjectMapper objectMapper = builder.build();

        long sessionId = 2_060_718_339_599_089_700L;

        String json = objectMapper.writeValueAsString(new IdPayload(sessionId, 939L, 6920L));
        assertThat(json)
                .contains("\"sessionId\":\"2060718339599089700\"")
                .contains("\"spiritStone\":939")
                .contains("\"exp\":6920");
        assertThat(objectMapper.readValue("""
                {"sessionId":"2060718339599089700","choiceCode":"PICK_CAREFULLY"}
                """, ResolveExploreRequest.class).sessionId()).isEqualTo(String.valueOf(sessionId));

        MapRegion region = new MapRegion();
        region.setId(2001L);
        region.setParentId(1001L);
        region.setName("青云平原");
        region.setCultivationRate(BigDecimal.ONE);
        region.setCreatedAt(LocalDateTime.of(2026, 5, 30, 16, 20));
        String regionJson = objectMapper.writeValueAsString(region);
        assertThat(regionJson)
                .contains("\"id\":\"2001\"")
                .contains("\"parentId\":\"1001\"")
                .contains("\"cultivationRate\":1")
                .contains("\"createdAt\":");
    }

    private record IdPayload(Long sessionId, Long spiritStone, Long exp) {
    }
}
