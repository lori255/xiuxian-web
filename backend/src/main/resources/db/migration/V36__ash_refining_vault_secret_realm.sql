INSERT INTO secret_realm_template (id, code, name, min_realm, entrance_tile_rule_json, entry_cost_json, step_count, drop_table_json, first_clear_reward_json, enabled)
VALUES
    (9306, 'ASH_REFINING_VAULT', '灰烬熔窟', 'FOUNDATION', JSON_OBJECT('specialLocation', 'SECRET_REALM', 'terrain', 'wasteland'), JSON_OBJECT('spiritStone', 42), 4, JSON_ARRAY(
        JSON_OBJECT('step', 1, 'type', 'GATHER', 'title', '拾灰辨脉', 'reward', JSON_OBJECT('exp', 95, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_BONE_DUST', 'quantity', 1)))),
        JSON_OBJECT('step', 2, 'type', 'EVENT', 'title', '避开熔岩余脉', 'reward', JSON_OBJECT('exp', 110, 'spiritStone', 24)),
        JSON_OBJECT('step', 3, 'type', 'BATTLE', 'title', '灰火巡脉', 'reward', JSON_OBJECT('exp', 145, 'items', JSON_ARRAY(JSON_OBJECT('code', 'SCORCHED_BONE_PLATE', 'quantity', 1)))),
        JSON_OBJECT('step', 4, 'type', 'BOSS', 'title', '熔窟炉心', 'reward', JSON_OBJECT('exp', 190, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))))
    ), JSON_OBJECT('exp', 280, 'items', JSON_ARRAY(JSON_OBJECT('code', 'EMBER_EDGE_RING', 'quantity', 1), JSON_OBJECT('code', 'CHARRED_BONE_ARMGUARD', 'quantity', 1))), 1)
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
    (8027, 'ASH_VAULT_BREAKER', '熔窟破灰', 'EPIC', JSON_OBJECT('attack', 3, 'defense', 2, 'hp', 12), '结算灰烬熔窟', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8127, 'ASH_REFINING_VAULT_CLEAR', '熔窟归灰', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 1, 'detail', JSON_OBJECT('realmCode', 'ASH_REFINING_VAULT', 'action', 'CLAIM')), JSON_OBJECT('exp', 320, 'spiritStone', 86, 'items', JSON_ARRAY(JSON_OBJECT('code', 'ASH_GUARD_POWDER', 'quantity', 1))), 'ASH_VAULT_BREAKER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
