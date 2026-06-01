INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5036, 'DAILY_MINE_SWORD_BLANK_TEMPERING', '完成一次剑坯温养', 'LONG_TASK', 1, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'MINE_SWORD_BLANK_TEMPERING_150M')), JSON_OBJECT('exp', 165, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    realm_required = VALUES(realm_required),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8076, 'MINE_SWORD_BLANK_TEMPERER', '剑坯温炉', 'RARE', JSON_OBJECT('attack', 2, 'defense', 1, 'mp', 6), '完成剑坯温养长期派遣', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8176, 'MINE_SWORD_BLANK_TEMPERED', '剑坯温炉', 'LONG_TASK', JSON_OBJECT('actionType', 'LONG_TASK', 'targetCount', 1, 'detail', JSON_OBJECT('taskCode', 'MINE_SWORD_BLANK_TEMPERING_150M')), JSON_OBJECT('exp', 220, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 'MINE_SWORD_BLANK_TEMPERER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
