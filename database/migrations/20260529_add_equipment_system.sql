CREATE TABLE IF NOT EXISTS player_equipment (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    slot VARCHAR(32) NOT NULL,
    item_template_id BIGINT NOT NULL,
    equipped_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_player_equipment_slot (player_id, slot),
    INDEX idx_player_equipment_template (item_template_id),
    CONSTRAINT fk_player_equipment_player FOREIGN KEY (player_id) REFERENCES player(id),
    CONSTRAINT fk_player_equipment_template FOREIGN KEY (item_template_id) REFERENCES item_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6101, 'IRONWOOD_SWORD', '铁木剑', 'EQUIPMENT', 'COMMON', 'QI_REFINING', JSON_OBJECT('slot', 'WEAPON', 'attack', 6), '灰鬃狼妖、灵田任务', '以铁木炼成的低阶法器，能稳定导出剑气。', 1),
    (6102, 'SPIRIT_VINE_ROBE', '青藤法袍', 'EQUIPMENT', 'UNCOMMON', 'QI_REFINING', JSON_OBJECT('slot', 'ARMOR', 'hp', 24, 'defense', 4), '守药灵傀、迷雾林', '藤纹中藏着温和灵力，能护住经脉与要害。', 1),
    (6103, 'MIST_JADE_CHARM', '雾玉护符', 'EQUIPMENT', 'RARE', 'FOUNDATION', JSON_OBJECT('slot', 'TALISMAN', 'mp', 30, 'defense', 3), '上古遗迹、散修劫客', '雾玉内含微弱神识回响，适合筑基后温养。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
    enabled = VALUES(enabled);

UPDATE daily_task_template
SET reward_json = JSON_OBJECT(
        'exp', 120,
        'spiritStone', 30,
        'items', JSON_ARRAY(
            JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1),
            JSON_OBJECT('code', 'IRONWOOD_SWORD', 'quantity', 1)
        )
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'DAILY_BATTLE_1';

UPDATE npc_template
SET drop_table_json = JSON_ARRAY(
        JSON_OBJECT('item', 'spirit_stone', 'min', 5, 'max', 15),
        JSON_OBJECT('item', 'wolf_fang', 'chance', 0.25),
        JSON_OBJECT('item', 'IRONWOOD_SWORD', 'chance', 0.12)
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'WILD_WOLF_DEMON';

UPDATE npc_template
SET drop_table_json = JSON_ARRAY(
        JSON_OBJECT('item', 'spirit_herb', 'chance', 0.45),
        JSON_OBJECT('item', 'SPIRIT_VINE_ROBE', 'chance', 0.16),
        JSON_OBJECT('item', 'spirit_stone', 'min', 18, 'max', 36)
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'HERB_GUARDIAN';

UPDATE npc_template
SET drop_table_json = JSON_ARRAY(
        JSON_OBJECT('item', 'foundation_manual_page', 'chance', 0.18),
        JSON_OBJECT('item', 'MIST_JADE_CHARM', 'chance', 0.12),
        JSON_OBJECT('item', 'spirit_stone', 'min', 60, 'max', 120)
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'ROGUE_CULTIVATOR';
