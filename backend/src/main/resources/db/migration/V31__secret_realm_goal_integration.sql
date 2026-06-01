INSERT INTO daily_task_template (id, code, name, task_type, target_count, reward_json, enabled)
VALUES
    (5007, 'DAILY_SECRET_REALM_1', '推进一次秘境', 'SECRET_REALM', 1, JSON_OBJECT('exp', 140, 'spiritStone', 32, 'items', JSON_ARRAY(JSON_OBJECT('code', 'LOW_QI_PILL', 'quantity', 1))), 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    task_type = VALUES(task_type),
    target_count = VALUES(target_count),
    reward_json = VALUES(reward_json),
    enabled = VALUES(enabled);

INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8015, 'SECRET_REALM_INITIATE', '入境探幽', 'UNCOMMON', JSON_OBJECT('mp', 10, 'hp', 6), '完成三次秘境推进', 1),
    (8016, 'WATER_REALM_KEEPER', '水府听澜', 'RARE', JSON_OBJECT('mp', 14, 'defense', 2), '结算清溪水府', 1),
    (8017, 'FLAME_CRYPT_BREAKER', '炎窟破骨', 'EPIC', JSON_OBJECT('attack', 3, 'hp', 18), '结算炎骨窟', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8115, 'SECRET_REALM_STEPS_3', '入境三探', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 3, 'detail', JSON_OBJECT('action', 'ADVANCE')), JSON_OBJECT('exp', 160, 'spiritStone', 38, 'items', JSON_ARRAY(JSON_OBJECT('code', 'MINOR_MERIDIAN_PILL', 'quantity', 1))), 'SECRET_REALM_INITIATE', 1),
    (8116, 'QINGXI_WATER_REALM_CLEAR', '水府归澜', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 1, 'detail', JSON_OBJECT('realmCode', 'QINGXI_WATER_REALM', 'action', 'CLAIM')), JSON_OBJECT('exp', 180, 'spiritStone', 45, 'items', JSON_ARRAY(JSON_OBJECT('code', 'WATER_SPIRIT_SHELL', 'quantity', 2))), 'WATER_REALM_KEEPER', 1),
    (8117, 'FLAME_BONE_CRYPT_CLEAR', '炎窟破骨', 'SECRET_REALM', JSON_OBJECT('actionType', 'SECRET_REALM', 'targetCount', 1, 'detail', JSON_OBJECT('realmCode', 'FLAME_BONE_CRYPT', 'action', 'CLAIM')), JSON_OBJECT('exp', 260, 'spiritStone', 70, 'items', JSON_ARRAY(JSON_OBJECT('code', 'FIRE_BONE_CHIP', 'quantity', 1))), 'FLAME_CRYPT_BREAKER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
