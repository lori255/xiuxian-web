-- 阶段 3.8：NPC 旧 drop_table_json 到 drop_rule/drop_rule_item 覆盖率校验
--
-- 目的：
-- 1. 找出仍只有旧 npc_template.drop_table_json、没有 enabled NPC drop_rule 的 NPC。
-- 2. 找出旧 JSON 中未被 drop_rule_item 覆盖的普通 ITEM。
-- 3. 找出旧 JSON 中无法匹配启用 item_template 的普通 ITEM。
-- 4. 找出旧 JSON 中 SPIRIT_STONE 未迁移为 CURRENCY 的 NPC。
-- 5. 找出新表中仍存在 target_type=ITEM 但 target_id 为空的遗留数据。
--
-- 说明：
-- - 本 SQL 只用于校验，不修改数据。
-- - MySQL 8 可执行，使用 JSON_TABLE。
-- - 对非法 JSON 使用 JSON_ARRAY() 兜底，避免校验脚本中断。

SELECT '1. NPC with legacy JSON but no enabled NPC drop_rule' AS check_name;

SELECT npc.id, npc.code, npc.name
FROM npc_template npc
WHERE npc.drop_table_json IS NOT NULL
  AND JSON_LENGTH(
      CASE
          WHEN JSON_VALID(npc.drop_table_json) THEN npc.drop_table_json
          ELSE JSON_ARRAY()
      END
  ) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM drop_rule dr
      WHERE dr.owner_type = 'NPC'
        AND dr.owner_id = npc.id
        AND dr.enabled = 1
  )
ORDER BY npc.id;

SELECT '2. Legacy ITEM drops not covered by drop_rule_item' AS check_name;

WITH legacy_items AS (
    SELECT
        npc.id AS npc_id,
        npc.code AS npc_code,
        UPPER(jt.raw_item) AS item_code
    FROM npc_template npc
    JOIN JSON_TABLE(
        CASE
            WHEN JSON_VALID(npc.drop_table_json) THEN npc.drop_table_json
            ELSE JSON_ARRAY()
        END,
        '$[*]' COLUMNS (
            raw_item VARCHAR(128) PATH '$.item'
        )
    ) AS jt
    WHERE jt.raw_item IS NOT NULL
      AND UPPER(jt.raw_item) <> 'SPIRIT_STONE'
)
SELECT
    legacy.npc_id,
    legacy.npc_code,
    legacy.item_code AS legacy_item_code
FROM legacy_items legacy
WHERE NOT EXISTS (
    SELECT 1
    FROM drop_rule dr
    JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
    WHERE dr.owner_type = 'NPC'
      AND dr.owner_id = legacy.npc_id
      AND dr.enabled = 1
      AND dri.enabled = 1
      AND dri.target_type = 'ITEM'
      AND dri.target_code = legacy.item_code
)
ORDER BY legacy.npc_id, legacy.item_code;

SELECT '3. Legacy ITEM drops not matched to enabled item_template' AS check_name;

WITH legacy_items AS (
    SELECT
        npc.id AS npc_id,
        npc.code AS npc_code,
        UPPER(jt.raw_item) AS item_code
    FROM npc_template npc
    JOIN JSON_TABLE(
        CASE
            WHEN JSON_VALID(npc.drop_table_json) THEN npc.drop_table_json
            ELSE JSON_ARRAY()
        END,
        '$[*]' COLUMNS (
            raw_item VARCHAR(128) PATH '$.item'
        )
    ) AS jt
    WHERE jt.raw_item IS NOT NULL
      AND UPPER(jt.raw_item) <> 'SPIRIT_STONE'
)
SELECT legacy.npc_id, legacy.npc_code, legacy.item_code
FROM legacy_items legacy
LEFT JOIN item_template item
  ON item.code = legacy.item_code
 AND item.enabled = 1
WHERE item.id IS NULL
ORDER BY legacy.npc_id, legacy.item_code;

SELECT '4. Legacy SPIRIT_STONE drops not covered as CURRENCY' AS check_name;

WITH legacy_currency AS (
    SELECT DISTINCT
        npc.id AS npc_id,
        npc.code AS npc_code
    FROM npc_template npc
    JOIN JSON_TABLE(
        CASE
            WHEN JSON_VALID(npc.drop_table_json) THEN npc.drop_table_json
            ELSE JSON_ARRAY()
        END,
        '$[*]' COLUMNS (
            raw_item VARCHAR(128) PATH '$.item'
        )
    ) AS jt
    WHERE UPPER(jt.raw_item) = 'SPIRIT_STONE'
)
SELECT legacy.npc_id, legacy.npc_code
FROM legacy_currency legacy
WHERE NOT EXISTS (
    SELECT 1
    FROM drop_rule dr
    JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
    WHERE dr.owner_type = 'NPC'
      AND dr.owner_id = legacy.npc_id
      AND dr.enabled = 1
      AND dri.enabled = 1
      AND dri.target_type = 'CURRENCY'
      AND dri.target_code = 'SPIRIT_STONE'
)
ORDER BY legacy.npc_id;

SELECT '5. Enabled NPC drop_rule ITEM rows with null target_id' AS check_name;

SELECT dr.owner_id, dr.owner_code, dri.target_code
FROM drop_rule dr
JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
WHERE dr.owner_type = 'NPC'
  AND dr.enabled = 1
  AND dri.enabled = 1
  AND dri.target_type = 'ITEM'
  AND dri.target_id IS NULL
ORDER BY dr.owner_id, dri.target_code;

SELECT '6. SPIRIT_STONE rows migrated as CURRENCY' AS check_name;

SELECT dr.owner_id, dr.owner_code, COUNT(*) AS spirit_stone_rows
FROM drop_rule dr
JOIN drop_rule_item dri ON dri.drop_rule_id = dr.id
WHERE dr.owner_type = 'NPC'
  AND dr.enabled = 1
  AND dri.enabled = 1
  AND dri.target_type = 'CURRENCY'
  AND dri.target_code = 'SPIRIT_STONE'
GROUP BY dr.owner_id, dr.owner_code
ORDER BY dr.owner_id;
