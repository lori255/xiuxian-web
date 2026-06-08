package com.xiuxian.game.world.service;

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

class DelveChoiceParserTest {

    private DelveChoiceParser parser;

    @BeforeEach
    void setUp() {
        parser = new DelveChoiceParser(new ObjectMapper());
    }

    @Test
    void parsesValidChoices() {
        assertThat(parser.parse("""
                [
                  {"code":"PICK","label":"采摘","risk":5,"reward":{"exp":45}},
                  {"code":"BUY","label":"购买","risk":0,"costSpiritStone":25,"reward":{"items":[]}},
                  {"code":"WAIT","label":"观望","risk":0}
                ]
                """))
                .containsExactly(
                        new DelveChoiceSpec("PICK", "采摘", 5, null, true, "{\"exp\":45}"),
                        new DelveChoiceSpec("BUY", "购买", 0, 25L, true, "{\"items\":[]}"),
                        new DelveChoiceSpec("WAIT", "观望", 0, null, false, "{}")
                );
    }

    @Test
    void findsChoiceByCode() {
        DelveChoiceSpec choice = parser.find("""
                [{"code":"ASK","label":"打听","risk":0,"reward":{"spiritStone":5}}]
                """, "ASK");

        assertThat(choice.label()).isEqualTo("打听");
        assertThat(choice.rewardJson()).isEqualTo("{\"spiritStone\":5}");
    }

    @ParameterizedTest
    @MethodSource("invalidChoices")
    void rejectsInvalidChoices(String choicesJson, String message) {
        assertThatThrownBy(() -> parser.parse(choicesJson))
                .isInstanceOf(BusinessException.class)
                .hasMessage(message);
    }

    @ParameterizedTest
    @MethodSource("invalidFinds")
    void rejectsInvalidFind(String choiceCode, String message) {
        assertThatThrownBy(() -> parser.find("[{\"code\":\"A\",\"label\":\"甲\",\"risk\":0}]", choiceCode))
                .isInstanceOf(BusinessException.class)
                .hasMessage(message);
    }

    private static Stream<Arguments> invalidChoices() {
        return Stream.of(
                Arguments.of("", "探幽事件选项配置不能为空"),
                Arguments.of("{}", "探幽事件选项配置必须是数组"),
                Arguments.of("[]", "探幽事件选项不能为空"),
                Arguments.of("[\"PICK\"]", "探幽事件选项必须是对象"),
                Arguments.of("[{\"code\":\"PICK\",\"label\":\"采摘\",\"risk\":5,\"note\":\"x\"}]", "未知探幽事件选项字段：note"),
                Arguments.of("[{\"code\":12,\"label\":\"采摘\",\"risk\":5}]", "探幽事件选项 code 必须是文本"),
                Arguments.of("[{\"code\":\"\",\"label\":\"采摘\",\"risk\":5}]", "探幽事件选项 code 不能为空"),
                Arguments.of("[{\"code\":\"PICK\",\"label\":12,\"risk\":5}]", "探幽事件选项 label 必须是文本"),
                Arguments.of("[{\"code\":\"PICK\",\"label\":\"\",\"risk\":5}]", "探幽事件选项 label 不能为空"),
                Arguments.of("[{\"code\":\"PICK\",\"label\":\"采摘\",\"risk\":\"5\"}]", "探幽事件选项 risk 必须是整数"),
                Arguments.of("[{\"code\":\"PICK\",\"label\":\"采摘\",\"risk\":101}]", "探幽事件选项 risk 必须在 0 到 100 之间"),
                Arguments.of("[{\"code\":\"PICK\",\"label\":\"采摘\",\"risk\":5,\"costSpiritStone\":\"25\"}]", "探幽事件选项 costSpiritStone 必须是整数"),
                Arguments.of("[{\"code\":\"PICK\",\"label\":\"采摘\",\"risk\":5,\"costSpiritStone\":-1}]", "探幽事件选项 costSpiritStone 不能为负数"),
                Arguments.of("[{\"code\":\"PICK\",\"label\":\"采摘\",\"risk\":5,\"reward\":[] }]", "探幽事件奖励 reward 必须是对象")
        );
    }

    private static Stream<Arguments> invalidFinds() {
        return Stream.of(
                Arguments.of("", "探幽事件选项不存在"),
                Arguments.of("NOPE", "探幽事件选项不存在")
        );
    }
}
