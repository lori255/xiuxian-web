package com.xiuxian.game.realm;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.service.RealmService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Phase 0 · 0c 可获取性校验：每个新境界可拥有物须有 ≥1 条获取入边，否则为孤儿。
 *
 * <p>父 spec §2.3：不允许"数据里有、游戏里永远拿不到"的孤儿内容。占位内容（突破占位丹）输出 WARNING 不 FAIL；
 * 1–4 境界存量先跑出基线孤儿清单（log，不阻断）；新境界（order≥4，加境界零改）非占位孤儿零容忍。
 * 入边来源：drop_rule_item / sect_shop_item / reward_rule_item / recipe_output / auction_pool_item / merchant_offer_template。
 */
@SpringBootTest
class ObtainabilityValidator {

    @Autowired private RealmService realmService;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void newRealmItemsHaveInboundEdgeOrArePlaceholder() {
        List<String> newRealmOrphans = new ArrayList<>();
        List<String> placeholders = new ArrayList<>();
        List<String> baselineOrphans = new ArrayList<>();

        List<Map<String, Object>> items = jdbc.queryForList(
                "SELECT id, code, realm_required FROM item_template WHERE enabled = 1");
        for (Map<String, Object> item : items) {
            long id = ((Number) item.get("id")).longValue();
            String code = (String) item.get("code");
            String realm = (String) item.get("realm_required");
            int order = realmService.getRealmOrder(realm);

            if (isPlaceholder(id, code)) {
                placeholders.add(realm + ":" + code);
                continue;
            }
            if (hasInboundEdge(id, code)) {
                continue;
            }
            if (order >= 4) {
                newRealmOrphans.add(realm + ":" + code);
            } else {
                baselineOrphans.add(realm + ":" + code);
            }
        }

        if (!placeholders.isEmpty()) {
            System.out.println("[OBTAIN][WARN] 占位待补(纵切补实): " + placeholders);
        }
        if (!baselineOrphans.isEmpty()) {
            System.out.println("[OBTAIN][BASELINE] 1-4境界已知孤儿(不阻断,共" + baselineOrphans.size() + "): " + baselineOrphans);
        }
        assertThat(newRealmOrphans)
                .as("新境界(order≥4)非占位孤儿必须为空——每样新增可拥有物须有获取闭环")
                .isEmpty();
    }

    /** 占位：突破占位丹 code 后缀，或被 PLACEHOLDER 突破料引用。 */
    private boolean isPlaceholder(long itemId, String code) {
        if (code != null && code.endsWith("_BREAKTHROUGH_PILL")) {
            return true;
        }
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM breakthrough_requirement WHERE item_template_id = ? AND status = 'PLACEHOLDER'",
                Integer.class, itemId);
        return n != null && n > 0;
    }

    /** ≥1 条获取入边。 */
    private boolean hasInboundEdge(long itemId, String code) {
        return count("SELECT COUNT(*) FROM drop_rule_item WHERE target_code = ? AND enabled = 1", code) > 0
                || count("SELECT COUNT(*) FROM reward_rule_item WHERE target_code = ? AND enabled = 1", code) > 0
                || countId("SELECT COUNT(*) FROM sect_shop_item WHERE item_template_id = ? AND enabled = 1", itemId) > 0
                || countId("SELECT COUNT(*) FROM recipe_output WHERE item_template_id = ?", itemId) > 0
                || countId("SELECT COUNT(*) FROM auction_pool_item WHERE item_template_id = ? AND enabled = 1", itemId) > 0
                || countId("SELECT COUNT(*) FROM merchant_offer_template WHERE item_template_id = ? AND enabled = 1", itemId) > 0;
    }

    private int count(String sql, String arg) {
        Integer n = jdbc.queryForObject(sql, Integer.class, arg);
        return n == null ? 0 : n;
    }

    private int countId(String sql, long id) {
        Integer n = jdbc.queryForObject(sql, Integer.class, id);
        return n == null ? 0 : n;
    }
}
