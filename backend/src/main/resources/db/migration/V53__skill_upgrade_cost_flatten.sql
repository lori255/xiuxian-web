-- ============================================================
-- JSON 关系化切片 #4：skill.upgrade_cost_json
--
-- 背景：upgrade_cost_json 存储技能学习和升级的消耗（经验和灵石），
--       固定 4 个标量字段无嵌套，适合拍平成表列。
--
-- 字段说明：
-- - learnExp: 学习技能所需经验
-- - learnSpiritStone: 学习技能所需灵石
-- - upgradeExpBase: 升级技能所需经验基数（实际消耗 = base * level）
-- - upgradeSpiritStoneBase: 升级技能所需灵石基数（实际消耗 = base * level）
--
-- 改造策略：拍平为 4 个列，删除 JSON 列
-- ============================================================

-- Step 1: 添加 4 个拍平列
ALTER TABLE skill
ADD COLUMN learn_exp BIGINT NOT NULL DEFAULT 0 COMMENT '学习技能所需经验（从 upgrade_cost_json.learnExp 拍平）' AFTER realm_required,
ADD COLUMN learn_spirit_stone BIGINT NOT NULL DEFAULT 0 COMMENT '学习技能所需灵石（从 upgrade_cost_json.learnSpiritStone 拍平）' AFTER learn_exp,
ADD COLUMN upgrade_exp_base BIGINT NOT NULL DEFAULT 80 COMMENT '升级经验基数，实际消耗=base*level（从 upgrade_cost_json.upgradeExpBase 拍平）' AFTER learn_spirit_stone,
ADD COLUMN upgrade_spirit_stone_base BIGINT NOT NULL DEFAULT 20 COMMENT '升级灵石基数，实际消耗=base*level（从 upgrade_cost_json.upgradeSpiritStoneBase 拍平）' AFTER upgrade_exp_base;

-- Step 2: 回填数据（提取 JSON 字段到新列）
UPDATE skill
SET
    learn_exp = COALESCE(JSON_EXTRACT(upgrade_cost_json, '$.learnExp'), 0),
    learn_spirit_stone = COALESCE(JSON_EXTRACT(upgrade_cost_json, '$.learnSpiritStone'), 0),
    upgrade_exp_base = COALESCE(JSON_EXTRACT(upgrade_cost_json, '$.upgradeExpBase'), 80),
    upgrade_spirit_stone_base = COALESCE(JSON_EXTRACT(upgrade_cost_json, '$.upgradeSpiritStoneBase'), 20);

-- Step 3: 删除冗余 JSON 列
ALTER TABLE skill DROP COLUMN upgrade_cost_json;
