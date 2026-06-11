#!/bin/bash
set -e
echo "=== V84 验证流程 ==="
echo "1. 检查数据库版本"
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 2>/dev/null -e "
SELECT version, description, success FROM flyway_schema_history WHERE version >= '84' ORDER BY installed_rank DESC LIMIT 3;
"
echo "2. 验证 effect_json 列已删除"
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 2>/dev/null -e "
SHOW COLUMNS FROM item_template LIKE 'effect_json';
" | grep -q "effect_json" && echo "❌ effect_json 列仍存在" || echo "✓ effect_json 列已删除"

echo "3. 统计 effect_rule 覆盖率"
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 2>/dev/null -e "
SELECT 
  effect_scope,
  COUNT(*) AS rule_count
FROM effect_rule
WHERE enabled = 1
GROUP BY effect_scope;
SELECT COUNT(*) AS total_enabled_items FROM item_template WHERE enabled = 1;
"

echo "4. 抽样验证：功法书 effect_rule"
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 2>/dev/null -e "
SELECT er.owner_code, er.effect_scope, eri.effect_type, eri.value_type
FROM effect_rule er
LEFT JOIN effect_rule_item eri ON eri.effect_rule_id = er.id
WHERE er.effect_scope = 'SKILL_MANUAL' AND er.enabled = 1
LIMIT 3;
"

echo "5. 抽样验证：装备 STAT_BONUS"
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 2>/dev/null -e "
SELECT er.owner_code, eri.effect_type, eri.stat_key, eri.value_amount
FROM effect_rule er
JOIN effect_rule_item eri ON eri.effect_rule_id = er.id
WHERE er.effect_scope = 'EQUIPMENT' AND eri.effect_type = 'STAT_BONUS' AND er.enabled = 1
LIMIT 5;
"

echo "6. battleSupply 规则验证"
docker exec -i xiuxian-mysql-test mysql -uroot -pxiuxian_it_root_password xiuxian_game_phase47j_v81 2>/dev/null -e "
SELECT er.owner_code, eri.effect_type, eri.target_code
FROM effect_rule er
LEFT JOIN effect_rule_item eri ON eri.effect_rule_id = er.id
WHERE er.effect_scope = 'BATTLE_SUPPLY' AND er.enabled = 1;
"
echo "=== V84 验证完成 ==="
