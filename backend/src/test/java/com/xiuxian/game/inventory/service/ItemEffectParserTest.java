package com.xiuxian.game.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ItemEffectParserTest {

    private ItemEffectParser parser;

    @BeforeEach
    void setUp() {
        parser = new ItemEffectParser(new ObjectMapper());
    }

    @Test
    void parsesValidEffectSpec() {
        assertThat(parser.parse("""
                {"effects":[{"type":"RESTORE_MP","value":35},{"type":"ADD_EXP","value":40}]}
                """))
                .containsExactly(
                        new ItemEffectSpec(ItemEffectType.RESTORE_MP, 35),
                        new ItemEffectSpec(ItemEffectType.ADD_EXP, 40)
                );
    }

    @Test
    void parsesEmptyEffects() {
        assertThat(parser.parse("{\"effects\":[]}")).isEmpty();
    }

    @Test
    void parsesSkillManualEffectWithoutValue() {
        assertThat(parser.parse("""
                {"effects":[{"type":"UNLOCK_SKILL"}]}
                """))
                .containsExactly(new ItemEffectSpec(ItemEffectType.UNLOCK_SKILL, 0));
    }

    @ParameterizedTest
    @MethodSource("invalidEffects")
    void rejectsInvalidEffectSpec(String effectJson, String message) {
        assertThatThrownBy(() -> parser.parse(effectJson))
                .isInstanceOf(BusinessException.class)
                .hasMessage(message);
    }

    private static Stream<Arguments> invalidEffects() {
        return Stream.of(
                Arguments.of("", "物品效果配置不能为空"),
                Arguments.of("[]", "物品效果配置必须是对象"),
                Arguments.of("{\"effects\":[],\"cooldown\":1}", "未知物品效果字段：cooldown"),
                Arguments.of("{\"effects\":{}}", "物品效果 effects 必须是数组"),
                Arguments.of("{\"effects\":[\"HEAL_HP\"]}", "物品效果项必须是对象"),
                Arguments.of("{\"effects\":[{\"type\":12,\"value\":1}]}", "物品效果 type 必须是文本"),
                Arguments.of("{\"effects\":[{\"type\":\"UNKNOWN\",\"value\":1}]}", "未知物品效果类型：UNKNOWN"),
                Arguments.of("{\"effects\":[{\"type\":\"HEAL_HP\",\"value\":\"45\"}]}", "物品效果 value 必须是整数"),
                Arguments.of("{\"effects\":[{\"type\":\"HEAL_HP\",\"value\":1.5}]}", "物品效果 value 必须是整数"),
                Arguments.of("{\"effects\":[{\"type\":\"HEAL_HP\",\"value\":0}]}", "物品效果 value 必须大于 0"),
                Arguments.of("{\"effects\":[{\"type\":\"HEAL_HP\",\"value\":45,\"duration\":1}]}", "未知物品效果项字段：duration"),
                Arguments.of("{\"effects\":[{\"type\":\"UNLOCK_SKILL\",\"value\":1}]}", "未知物品效果项字段：value")
        );
    }
}
