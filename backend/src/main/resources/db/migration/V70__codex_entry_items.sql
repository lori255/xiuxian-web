-- 阶段 4.4：物品图鉴新模型
--
-- 旧 /api/items/catalog、ItemCatalogResponse、ItemCatalogSourceResponse 继续保留迁移期使用。
-- 本阶段新增 codex_entry / player_codex_unlock，并初始化 ITEM 图鉴条目。

CREATE TABLE codex_entry (
    id BIGINT PRIMARY KEY,
    entry_type VARCHAR(32) NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id BIGINT NULL,
    target_code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(1024) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    visible TINYINT NOT NULL DEFAULT 1,
    unlock_rule_group_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_codex_entry_type_target (entry_type, target_type, target_code),
    KEY idx_codex_entry_type_visible_sort (entry_type, visible, sort_order),
    KEY idx_codex_entry_target (target_type, target_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE player_codex_unlock (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    codex_entry_id BIGINT NOT NULL,
    unlocked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    unlock_source_type VARCHAR(64) NULL,
    unlock_source_id VARCHAR(128) NULL,
    UNIQUE KEY uk_player_codex_unlock_player_entry (player_id, codex_entry_id),
    KEY idx_player_codex_unlock_player_time (player_id, unlocked_at),
    KEY idx_player_codex_unlock_entry (codex_entry_id),
    CONSTRAINT fk_player_codex_unlock_entry FOREIGN KEY (codex_entry_id) REFERENCES codex_entry(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO codex_entry (
    id,
    entry_type,
    target_type,
    target_id,
    target_code,
    name,
    description,
    sort_order,
    visible
)
SELECT
    7000000000000000000 + ROW_NUMBER() OVER (
        ORDER BY
            CASE item.item_type
                WHEN 'PILL' THEN 10
                WHEN 'MATERIAL' THEN 20
                WHEN 'SKILL_MANUAL' THEN 30
                WHEN 'EQUIPMENT' THEN 40
                WHEN 'TALISMAN' THEN 50
                ELSE 900
            END,
            CASE item.realm_required
                WHEN 'QI_REFINING' THEN 10
                WHEN 'FOUNDATION' THEN 20
                WHEN 'GOLDEN_CORE' THEN 30
                WHEN 'NASCHANT_SOUL' THEN 40
                ELSE 900
            END,
            CASE item.rarity
                WHEN 'COMMON' THEN 10
                WHEN 'UNCOMMON' THEN 20
                WHEN 'RARE' THEN 30
                WHEN 'EPIC' THEN 40
                WHEN 'LEGENDARY' THEN 50
                ELSE 900
            END,
            item.name,
            item.id
    ) AS id,
    'ITEM' AS entry_type,
    'ITEM' AS target_type,
    item.id AS target_id,
    item.code AS target_code,
    item.name AS name,
    item.description AS description,
    ROW_NUMBER() OVER (
        ORDER BY
            CASE item.item_type
                WHEN 'PILL' THEN 10
                WHEN 'MATERIAL' THEN 20
                WHEN 'SKILL_MANUAL' THEN 30
                WHEN 'EQUIPMENT' THEN 40
                WHEN 'TALISMAN' THEN 50
                ELSE 900
            END,
            CASE item.realm_required
                WHEN 'QI_REFINING' THEN 10
                WHEN 'FOUNDATION' THEN 20
                WHEN 'GOLDEN_CORE' THEN 30
                WHEN 'NASCHANT_SOUL' THEN 40
                ELSE 900
            END,
            CASE item.rarity
                WHEN 'COMMON' THEN 10
                WHEN 'UNCOMMON' THEN 20
                WHEN 'RARE' THEN 30
                WHEN 'EPIC' THEN 40
                WHEN 'LEGENDARY' THEN 50
                ELSE 900
            END,
            item.name,
            item.id
    ) AS sort_order,
    1 AS visible
FROM item_template item
WHERE item.enabled = 1
  AND NOT EXISTS (
      SELECT 1
      FROM codex_entry existing
      WHERE existing.entry_type = 'ITEM'
        AND existing.target_type = 'ITEM'
        AND existing.target_code = item.code
  );
