-- NPC 模板配置化：为秘境配置默认 NPC
-- 用于替代硬编码的 NPC ID 判断逻辑

ALTER TABLE secret_realm_template
    ADD COLUMN default_npc_template_id BIGINT DEFAULT NULL COMMENT '默认NPC模板ID',
    ADD COLUMN boss_npc_template_id BIGINT DEFAULT NULL COMMENT 'BOSS NPC模板ID';

-- 根据现有逻辑设置默认值
UPDATE secret_realm_template SET
    default_npc_template_id = 3002,
    boss_npc_template_id = 3002
WHERE code = 'HERB_GARDEN_REALM';

UPDATE secret_realm_template SET
    default_npc_template_id = 3005,
    boss_npc_template_id = 3005
WHERE code = 'RUIN_SWORD_REALM';

UPDATE secret_realm_template SET
    default_npc_template_id = 3007,
    boss_npc_template_id = 3007
WHERE code = 'MINE_HEART_REALM';

UPDATE secret_realm_template SET
    default_npc_template_id = 3009,
    boss_npc_template_id = 3009
WHERE code = 'CORAL_MAZE_REALM';

-- 为其他秘境设置默认兜底值
UPDATE secret_realm_template SET
    default_npc_template_id = COALESCE(default_npc_template_id, 3001),
    boss_npc_template_id = COALESCE(boss_npc_template_id, 3002)
WHERE default_npc_template_id IS NULL;
