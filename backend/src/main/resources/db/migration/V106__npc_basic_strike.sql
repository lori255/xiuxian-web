-- Introduce shared skill availability scopes and seed BASIC_STRIKE as an NPC-shared fallback.
--
-- World/delve NPC battles previously required a per-template npc_skill row for every fallback
-- action. That makes universally available skills expensive to maintain. availability_scope lets a
-- skill be explicit about who gets it by default while keeping npc_skill reserved for template-
-- specific loadouts.

ALTER TABLE skill
    ADD COLUMN availability_scope VARCHAR(24) NOT NULL DEFAULT 'SPECIFIC'
        COMMENT '技能可用范围：SPECIFIC/NPC_SHARED/PLAYER_SHARED/GLOBAL_SHARED'
        AFTER enabled;

UPDATE skill
SET availability_scope = 'SPECIFIC'
WHERE availability_scope IS NULL OR availability_scope = '';

INSERT INTO skill (
    id,
    code,
    name,
    type,
    path_type,
    element,
    target_scope,
    damage,
    mp_cost,
    cooldown,
    realm_required,
    learn_exp,
    learn_spirit_stone,
    upgrade_exp_base,
    upgrade_spirit_stone_base,
    enabled,
    availability_scope,
    description
)
VALUES (
    1099,
    'BASIC_STRIKE',
    '普通攻击',
    'ATTACK',
    'BEAST',
    'BEAST',
    'SINGLE_ENEMY',
    0,
    0,
    0,
    'QI_REFINING',
    0,
    0,
    0,
    0,
    1,
    'NPC_SHARED',
    '不消耗灵力的基础攻击，用于自动战斗中的兜底出手。'
)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    path_type = VALUES(path_type),
    element = VALUES(element),
    target_scope = VALUES(target_scope),
    damage = VALUES(damage),
    mp_cost = VALUES(mp_cost),
    cooldown = VALUES(cooldown),
    realm_required = VALUES(realm_required),
    learn_exp = VALUES(learn_exp),
    learn_spirit_stone = VALUES(learn_spirit_stone),
    upgrade_exp_base = VALUES(upgrade_exp_base),
    upgrade_spirit_stone_base = VALUES(upgrade_spirit_stone_base),
    enabled = VALUES(enabled),
    availability_scope = VALUES(availability_scope),
    description = VALUES(description);
