package com.xiuxian.game.world;

import static org.assertj.core.api.Assertions.assertThat;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.world.entity.DelveEventTemplate;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.mapper.DelveEventTemplateMapper;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DelveEventCoverageTest {

    @Autowired private MapNodeMapper mapNodeMapper;
    @Autowired private DelveEventTemplateMapper delveEventTemplateMapper;
    @Autowired private ItemTemplateMapper itemTemplateMapper;
    @Autowired private ObjectMapper objectMapper;

    /** 每个可探幽节点（archetype_code 非空且 enabled）必须至少有一条 enabled 复杂事件。 */
    @Test
    void everyDelveNodeHasAtLeastOneEnabledEvent() {
        List<MapNode> delveNodes = mapNodeMapper.selectList(new LambdaQueryWrapper<MapNode>()
                .eq(MapNode::getEnabled, 1)
                .isNotNull(MapNode::getArchetypeCode)
                .ne(MapNode::getArchetypeCode, ""));

        List<Long> uncovered = new ArrayList<>();
        for (MapNode node : delveNodes) {
            Long count = delveEventTemplateMapper.selectCount(new LambdaQueryWrapper<DelveEventTemplate>()
                    .eq(DelveEventTemplate::getNodeId, node.getId())
                    .eq(DelveEventTemplate::getEnabled, 1));
            if (count == null || count == 0) {
                uncovered.add(node.getId());
            }
        }
        assertThat(uncovered)
                .as("这些探幽节点没有任何复杂事件，探幽永远不会触发事件：%s", uncovered)
                .isEmpty();
    }

    /** 所有 enabled 事件的 choices_json 必须可解析，且引用的 item code 都存在于 item_template。 */
    @Test
    void everyEventChoicesReferenceRealEnabledItems() throws Exception {
        List<DelveEventTemplate> events = delveEventTemplateMapper.selectList(new LambdaQueryWrapper<DelveEventTemplate>()
                .eq(DelveEventTemplate::getEnabled, 1));

        List<String> problems = new ArrayList<>();
        for (DelveEventTemplate event : events) {
            JsonNode root;
            try {
                root = objectMapper.readTree(event.getChoicesJson());
            } catch (Exception ex) {
                problems.add(event.getCode() + ": choices_json 解析失败");
                continue;
            }
            if (!root.isArray() || root.size() == 0) {
                problems.add(event.getCode() + ": choices_json 不是非空数组");
                continue;
            }
            for (JsonNode choice : root) {
                JsonNode items = choice.path("reward").path("items");
                if (!items.isArray()) {
                    continue;
                }
                for (JsonNode item : items) {
                    String code = item.path("code").asText("");
                    if (code.isBlank()) {
                        continue;
                    }
                    ItemTemplate tpl = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                            .eq(ItemTemplate::getCode, code)
                            .eq(ItemTemplate::getEnabled, 1)
                            .last("LIMIT 1"));
                    if (tpl == null) {
                        problems.add(event.getCode() + " 引用了不存在/未启用物品 " + code);
                    }
                }
            }
        }
        assertThat(problems).as("事件奖励引用了无效物品：%s", problems).isEmpty();
    }
}
