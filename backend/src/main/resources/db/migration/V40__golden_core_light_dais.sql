INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6028, 'CORE_LIGHT_FRAGMENT', '丹光碎片', 'MATERIAL', 'RARE', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '金丹照影台、遗迹金光', '金丹照影台中剥落的细碎丹光，可用于稳定初成金丹的灵压。', 1),
    (6114, 'CORE_LIGHT_CHARM', '丹光符坠', 'EQUIPMENT', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('slot', 'TALISMAN', 'mp', 28, 'attack', 4, 'defense', 2), '金丹照影台首通', '以丹光碎片封成的金丹初期符坠，能让新成金丹的灵压不至外泄。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
    enabled = VALUES(enabled);

INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_tile_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
VALUES
    (9307, 'CORE_LIGHT_DAIS', '金丹照影台', 'GOLDEN_CORE', JSON_OBJECT('specialLocation', 'RUINS', 'terrain', 'ruins'), JSON_OBJECT('spiritStone', 68), 4, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'EVENT', 'title', '照见丹影', 'reward', JSON_OBJECT('exp', 150, 'spiritStone', 28)),
        JSON_OBJECT('step', 2, 'type', 'GATHER', 'title', '收拢丹光', 'reward', JSON_OBJECT('exp', 170, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1)))),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '金影试压', 'reward', JSON_OBJECT('exp', 210, 'spiritStone', 42)),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '台心照神', 'reward', JSON_OBJECT('exp', 260, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))))
    ), JSON_OBJECT('exp', 360, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_CHARM', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    min_realm = VALUES(min_realm),
    entrance_tile_rule_json = VALUES(entrance_tile_rule_json),
    entry_cost_json = VALUES(entry_cost_json),
    step_count = VALUES(step_count),
    drop_table_json = VALUES(drop_table_json),
    first_clear_reward_json = VALUES(first_clear_reward_json),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8030, 'CORE_LIGHT_WITNESS', '照影见丹', 'EPIC', JSON_OBJECT('mp', 20, 'defense', 2), '结算金丹照影台', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8130, 'CORE_LIGHT_REALM_CLEAR', '照影初明', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 1, 'detail', JSON_OBJECT('realmCode', 'CORE_LIGHT_DAIS', 'action', 'CLAIM')), JSON_OBJECT('exp', 420, 'spiritStone', 120, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_LIGHT_WITNESS', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
