INSERT INTO title_template (id, code, name, rarity, attr_json, source_text, enabled)
VALUES
    (8005, 'MANTRA_SEEKER', '问诀人', 'UNCOMMON', JSON_OBJECT('mp', 10), '学习或升级一次功法', 1),
    (8006, 'GEAR_BEARER', '披甲修士', 'UNCOMMON', JSON_OBJECT('defense', 2, 'hp', 8), '首次穿戴装备', 1),
    (8007, 'FORGE_HAND', '淬器手', 'RARE', JSON_OBJECT('attack', 2, 'defense', 2), '首次强化已穿戴装备', 1),
    (8008, 'SECT_CONTRIBUTOR', '宗门执事', 'RARE', JSON_OBJECT('hp', 10, 'mp', 10), '累计获得 50 点宗门贡献', 1),
    (8009, 'HIDDEN_CHANCE_FINDER', '机缘窥见者', 'RARE', JSON_OBJECT('mp', 12, 'defense', 1), '完成一次隐藏奇遇探索', 1),
    (8010, 'RUINS_WALKER', '遗迹行者', 'RARE', JSON_OBJECT('hp', 12, 'attack', 1), '在上古遗迹完成三次探索', 1),
    (8011, 'RARE_TREASURE_HOLDER', '奇珍入匣', 'EPIC', JSON_OBJECT('attack', 3, 'mp', 12), '探索获得一件稀有装备奖励', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    rarity = VALUES(rarity),
    attr_json = VALUES(attr_json),
    source_text = VALUES(source_text),
    enabled = VALUES(enabled);

INSERT INTO achievement_template (id, code, name, achievement_type, condition_json, reward_json, title_code, enabled)
VALUES
    (8105, 'FIRST_SKILL_STUDY', '初窥功法', 'LEARN_SKILL', JSON_OBJECT('actionType', 'LEARN_SKILL', 'targetCount', 1), JSON_OBJECT('exp', 70, 'spiritStone', 15), 'MANTRA_SEEKER', 1),
    (8106, 'FIRST_EQUIP_ITEM', '披挂上阵', 'EQUIP_ITEM', JSON_OBJECT('actionType', 'EQUIP_ITEM', 'targetCount', 1), JSON_OBJECT('exp', 80, 'spiritStone', 18), 'GEAR_BEARER', 1),
    (8107, 'FIRST_EQUIPMENT_UPGRADE', '炉火初鸣', 'UPGRADE_EQUIPMENT', JSON_OBJECT('actionType', 'UPGRADE_EQUIPMENT', 'targetCount', 1), JSON_OBJECT('exp', 100, 'spiritStone', 20), 'FORGE_HAND', 1),
    (8108, 'SECT_CONTRIBUTION_50', '宗门有功', 'SECT_CONTRIBUTION', JSON_OBJECT('actionType', 'SECT_CONTRIBUTION', 'targetCount', 50), JSON_OBJECT('exp', 120, 'spiritStone', 25), 'SECT_CONTRIBUTOR', 1),
    (8109, 'FIRST_HIDDEN_ENCOUNTER', '雾里机缘', 'HIDDEN', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('eventType', 'HIDDEN', 'success', 'true')), JSON_OBJECT('exp', 120, 'spiritStone', 30), 'HIDDEN_CHANCE_FINDER', 1),
    (8110, 'ANCIENT_RUINS_COMPLETION', '踏遍遗迹', 'SECRET_REALM', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 3, 'detail', JSON_OBJECT('regionId', '2005', 'success', 'true')), JSON_OBJECT('exp', 180, 'spiritStone', 40), 'RUINS_WALKER', 1),
    (8111, 'RARE_EXPLORE_TREASURE', '奇珍入手', 'RARE_DROP', JSON_OBJECT('actionType', 'EXPLORE', 'targetCount', 1, 'detail', JSON_OBJECT('rewardItem', 'RUIN_EDGE_SWORD', 'success', 'true')), JSON_OBJECT('exp', 160, 'spiritStone', 35), 'RARE_TREASURE_HOLDER', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    achievement_type = VALUES(achievement_type),
    condition_json = VALUES(condition_json),
    reward_json = VALUES(reward_json),
    title_code = VALUES(title_code),
    enabled = VALUES(enabled);
