package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.world.entity.MapNode;
import org.junit.jupiter.api.Test;

class SecretRealmEntranceMatcherTest {

    private final SecretRealmEntranceMatcher matcher = new SecretRealmEntranceMatcher(new ObjectMapper());

    private MapNode node(String nodeType, int capabilities) {
        MapNode node = new MapNode();
        node.setNodeType(nodeType);
        node.setCapabilities(capabilities);
        return node;
    }

    private SecretRealmTemplate template(String entranceRuleJson) {
        SecretRealmTemplate t = new SecretRealmTemplate();
        t.setEntranceRuleJson(entranceRuleJson);
        return t;
    }

    @Test
    void nonSecretNodeNeverMatches() {
        MapNode node = node("HERB_FIELD", 0);
        assertThat(matcher.matches(template("{\"specialLocation\":\"HERB_FIELD\"}"), node)).isFalse();
    }

    @Test
    void specialLocationMatchesSecretNode() {
        MapNode node = node("HERB_FIELD", 4);
        assertThat(matcher.matches(template("{\"specialLocation\":\"HERB_FIELD\"}"), node)).isTrue();
    }

    @Test
    void terrainMismatchFails() {
        MapNode node = node("MINE", 4);
        assertThat(matcher.matches(template("{\"terrain\":\"forest\"}"), node)).isFalse();
    }

    @Test
    void blankRuleMatchesAnySecretNode() {
        MapNode node = node("RUINS", 4);
        assertThat(matcher.matches(template("{}"), node)).isTrue();
    }

    @Test
    void malformedJsonReturnsFalse() {
        MapNode node = node("RUINS", 4);
        assertThat(matcher.matches(template("not-json"), node)).isFalse();
    }

    @Test
    void terrainMatchesSecretNode() {
        MapNode node = node("MINE", 4);
        assertThat(matcher.matches(template("{\"terrain\":\"mountain\"}"), node)).isTrue();
    }
}
