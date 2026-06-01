INSERT INTO sect_task_template (id, code, name, task_type, cost_json, reward_json, contribution, enabled)
VALUES
    (9019, 'SECT_MINE_SWORD_TRIAL_REVIEW', '复核矿槽试剑', 'SUPPORT', JSON_OBJECT('spiritStone', 30), JSON_OBJECT('exp', 185, 'spiritStone', 36, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 58, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    cost_json = VALUES(cost_json),
    reward_json = VALUES(reward_json),
    contribution = VALUES(contribution),
    enabled = VALUES(enabled);

INSERT INTO daily_task_template (id, code, name, task_type, target_count, realm_required, condition_json, reward_json, enabled)
VALUES
    (5040, 'DAILY_SECT_MINE_SWORD_TRIAL_REVIEW', '完成一次矿槽试剑宗门复核', 'SECT_CONTRIBUTION', 58, 'FOUNDATION', JSON_OBJECT('detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_TRIAL_REVIEW')), JSON_OBJECT('exp', 170, 'spiritStone', 44, 'items', JSON_ARRAY(JSON_OBJECT('code', 'RUIN_SWORD_FRAGMENT', 'quantity', 1))), 1)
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
    (8082, 'SECT_MINE_SWORD_TRIAL_REVIEWER', '试剑归宗', 'RARE', JSON_OBJECT('attack', 2, 'mp', 7), '完成宗门矿槽试剑复核并归档回炉记录', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8182, 'SECT_MINE_SWORD_TRIAL_REVIEW_DONE', '试剑归宗', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 58, 'detail', JSON_OBJECT('taskCode', 'SECT_MINE_SWORD_TRIAL_REVIEW')), JSON_OBJECT('exp', 220, 'spiritStone', 58, 'items', JSON_ARRAY(JSON_OBJECT('code', 'BLACK_IRON_ORE', 'quantity', 1))), 'SECT_MINE_SWORD_TRIAL_REVIEWER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
