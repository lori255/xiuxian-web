INSERT INTO long_task_template (id, code, name, task_type, duration_minutes, cost_json, reward_json, slot_type, enabled)
VALUES
    (10020, 'CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M', '定佩温养', 'TALISMAN', 300, JSON_OBJECT('spiritStone', 116), JSON_OBJECT('exp', 405, 'spiritStone', 54, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BRINE_SPIRIT_INK', 'quantity', 1), JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 2))), 'TALISMAN', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    duration_minutes = VALUES(duration_minutes),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    slot_type = VALUES(slot_type),
    enabled = VALUES(enabled);

INSERT INTO facility_task (id, facility_code, long_task_template_code, required_level, enabled)
VALUES
    (11120, 'FORGING_BENCH', 'CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M', 5, 1)
ON DUPLICATE KEY UPDATE
    required_level = VALUES(required_level),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8045, 'CORE_PATTERN_CHARM_KEEPER', '定佩温养', 'EPIC', JSON_OBJECT('defense', 4, 'mp', 24, 'attack', 1), '完成定佩温养长期派遣', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8145, 'CORE_PATTERN_CHARM_TEMPERED', '定佩温养', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M')), JSON_OBJECT('exp', 450, 'spiritStone', 126, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 'CORE_PATTERN_CHARM_KEEPER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5016, 'DAILY_CORE_PATTERN_CHARM_TEMPERING', '完成一次定佩温养', 'LONG_TASK', 1, 'GOLDEN_CORE', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M')), JSON_OBJECT('exp', 280, 'spiritStone', 76, 'items', JSON_ARRAY(JSON_OBJECT('code', 'CORE_LIGHT_FRAGMENT', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);
