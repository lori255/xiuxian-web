ALTER TABLE skill
    ADD COLUMN path_type VARCHAR(32) NOT NULL DEFAULT 'COMBAT' AFTER type,
    ADD COLUMN passive_effect_json JSON NULL AFTER realm_required,
    ADD COLUMN upgrade_cost_json JSON NULL AFTER passive_effect_json,
    ADD COLUMN enabled TINYINT NOT NULL DEFAULT 1 AFTER upgrade_cost_json;

UPDATE skill
SET path_type = CASE
        WHEN type = 'PASSIVE' THEN 'TUNA'
        WHEN type = 'SUPPORT' THEN 'HEAL'
        WHEN type = 'DEFENSE' THEN 'DEFENSE'
        ELSE 'COMBAT'
    END,
    passive_effect_json = COALESCE(passive_effect_json, JSON_OBJECT()),
    upgrade_cost_json = COALESCE(upgrade_cost_json, JSON_OBJECT()),
    enabled = COALESCE(enabled, 1);

INSERT INTO skill (id, code, name, type, path_type, element, damage, mp_cost, cooldown, realm_required, passive_effect_json, upgrade_cost_json, enabled, description)
VALUES
    (1001, 'BASIC_SWORD_QI', '基础剑气', 'ATTACK', 'COMBAT', 'METAL', 32, 8, 1, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 0, 'learnSpiritStone', 0, 'upgradeExpBase', 80, 'upgradeSpiritStoneBase', 20), 1, '凝气成刃，适合练气期修士反复打磨。'),
    (1002, 'WOOD_HEALING', '青木回春', 'SUPPORT', 'HEAL', 'WOOD', -26, 12, 3, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 0, 'learnSpiritStone', 0, 'upgradeExpBase', 90, 'upgradeSpiritStoneBase', 24), 1, '引青木生机修复伤势。'),
    (1003, 'FIRE_BURST', '烈火诀', 'ATTACK', 'COMBAT', 'FIRE', 46, 16, 2, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 160, 'learnSpiritStone', 40, 'upgradeExpBase', 110, 'upgradeSpiritStoneBase', 28), 1, '爆发火行灵力，造成更高伤害。'),
    (1004, 'WATER_SHIELD', '水幕护身', 'DEFENSE', 'DEFENSE', 'WATER', 0, 14, 3, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT('learnExp', 150, 'learnSpiritStone', 38, 'upgradeExpBase', 100, 'upgradeSpiritStoneBase', 26), 1, '以水幕卸力，短时间提升防御。'),
    (1005, 'THUNDER_STRIKE', '掌心雷', 'ATTACK', 'COMBAT', 'THUNDER', 68, 28, 3, 'FOUNDATION', JSON_OBJECT(), JSON_OBJECT('learnExp', 360, 'learnSpiritStone', 90, 'upgradeExpBase', 160, 'upgradeSpiritStoneBase', 45), 1, '筑基后可稳定引雷攻敌。'),
    (1006, 'GOLDEN_CORE_PRESSURE', '金丹威压', 'CONTROL', 'COMBAT', 'METAL', 52, 34, 4, 'GOLDEN_CORE', JSON_OBJECT(), JSON_OBJECT('learnExp', 720, 'learnSpiritStone', 180, 'upgradeExpBase', 260, 'upgradeSpiritStoneBase', 70), 1, '以金丹灵压压制低阶修士。'),
    (1007, 'BASIC_CLAW', '撕咬', 'ATTACK', 'BEAST', 'BEAST', 24, 0, 1, 'QI_REFINING', JSON_OBJECT(), JSON_OBJECT(), 1, '低阶妖兽的本能攻击。'),
    (1011, 'QINGMU_BREATHING', '青木吐纳诀', 'PASSIVE', 'TUNA', 'WOOD', 0, 0, 0, 'QI_REFINING', JSON_OBJECT('cultivationRatePercent', 4, 'mp', 4), JSON_OBJECT('learnExp', 180, 'learnSpiritStone', 45, 'upgradeExpBase', 120, 'upgradeSpiritStoneBase', 30), 1, '以青木生机调和吐纳，装配后提升闭关收益与灵力上限。'),
    (1012, 'BODY_FORGING_ART', '锻体诀', 'PASSIVE', 'BODY', 'EARTH', 0, 0, 0, 'QI_REFINING', JSON_OBJECT('hp', 10, 'defense', 1), JSON_OBJECT('learnExp', 200, 'learnSpiritStone', 50, 'upgradeExpBase', 130, 'upgradeSpiritStoneBase', 34), 1, '以灵气锤炼筋骨，装配后提升气血、防御与战力评分。')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    path_type = VALUES(path_type),
    element = VALUES(element),
    damage = VALUES(damage),
    mp_cost = VALUES(mp_cost),
    cooldown = VALUES(cooldown),
    realm_required = VALUES(realm_required),
    passive_effect_json = VALUES(passive_effect_json),
    upgrade_cost_json = VALUES(upgrade_cost_json),
    enabled = VALUES(enabled),
    description = VALUES(description);
