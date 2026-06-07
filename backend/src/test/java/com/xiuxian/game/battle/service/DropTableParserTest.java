package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemAliasService;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DropTableParserTest {

    private DropTableParser parser;
    private ItemTemplateMapper itemTemplateMapper;
    private ItemAliasService itemAliasService;

    @BeforeEach
    void setUp() {
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        itemAliasService = mock(ItemAliasService.class);
        when(itemTemplateMapper.selectOne(any())).thenReturn(item("DUMMY"));
        when(itemAliasService.canonicalCode(any())).thenAnswer(invocation -> switch ((String) invocation.getArgument(0)) {
            case "spirit_stone" -> "SPIRIT_STONE";
            case "wolf_fang" -> "WOLF_FANG";
            default -> ((String) invocation.getArgument(0)).toUpperCase();
        });
        parser = new DropTableParser(new ObjectMapper(), itemTemplateMapper, itemAliasService);
    }

    @Test
    void parsesValidDropTable() {
        assertThat(parser.parse("""
                [
                  {"item":"spirit_stone","min":5,"max":15},
                  {"item":"wolf_fang","chance":0.25,"quantity":2},
                  {"item":"LOW_QI_PILL","chance":1}
                ]
                """))
                .containsExactly(
                        new DropSpec("SPIRIT_STONE", 1.0D, 5, 15, 0),
                        new DropSpec("WOLF_FANG", 0.25D, 0, 0, 2),
                        new DropSpec("LOW_QI_PILL", 1.0D, 0, 0, 1)
                );
    }

    @ParameterizedTest
    @MethodSource("invalidDrops")
    void rejectsInvalidDropTable(String dropTableJson, String message) {
        assertThatThrownBy(() -> parser.parse(dropTableJson))
                .isInstanceOf(BusinessException.class)
                .hasMessage(message);
    }

    @Test
    void rejectsUnknownDropItemBeforeChanceRoll() {
        when(itemTemplateMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> parser.parse("[{\"item\":\"NO_SUCH_ITEM\",\"chance\":0.01}]"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("掉落物品不存在：NO_SUCH_ITEM");
    }

    private static Stream<Arguments> invalidDrops() {
        return Stream.of(
                Arguments.of("", "掉落表不能为空"),
                Arguments.of("{}", "掉落表必须是数组"),
                Arguments.of("[\"spirit_stone\"]", "掉落项必须是对象"),
                Arguments.of("[{\"item\":\"spirit_stone\",\"min\":1,\"max\":2,\"note\":\"x\"}]", "未知掉落字段：note"),
                Arguments.of("[{\"item\":12,\"min\":1,\"max\":2}]", "掉落 item 必须是文本"),
                Arguments.of("[{\"item\":\"\",\"min\":1,\"max\":2}]", "掉落 item 不能为空"),
                Arguments.of("[{\"item\":\"spirit_stone\",\"min\":\"1\",\"max\":2}]", "掉落 min 必须是整数"),
                Arguments.of("[{\"item\":\"spirit_stone\",\"min\":1,\"max\":0}]", "掉落 max 必须大于 0"),
                Arguments.of("[{\"item\":\"spirit_stone\",\"min\":3,\"max\":2}]", "掉落灵石 max 不能小于 min"),
                Arguments.of("[{\"item\":\"wolf_fang\",\"chance\":\"0.25\"}]", "掉落 chance 必须是数字"),
                Arguments.of("[{\"item\":\"wolf_fang\",\"chance\":1.5}]", "掉落 chance 必须在 0 到 1 之间"),
                Arguments.of("[{\"item\":\"wolf_fang\",\"quantity\":\"2\"}]", "掉落 quantity 必须是整数"),
                Arguments.of("[{\"item\":\"wolf_fang\",\"quantity\":0}]", "掉落 quantity 必须大于 0")
        );
    }

    private ItemTemplate item(String code) {
        ItemTemplate item = new ItemTemplate();
        item.setId(1L);
        item.setCode(code);
        item.setEnabled(1);
        return item;
    }
}
