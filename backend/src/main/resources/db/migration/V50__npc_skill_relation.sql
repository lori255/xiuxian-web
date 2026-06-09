-- ============================================================
-- JSON 关系化切片 #1：npc_template.skills_json -> npc_skill 表
--
-- 背景：skills_json 存的是技能 code 字符串数组（如 ["BASIC_CLAW","WATER_SHIELD"]），
--       被 BattleService.npcSkills() 消费。数组顺序影响 NPC 技能 fallback 选择，
--       故新表用 ordinal 列保序。
--
-- 本迁移：建表 -> 用 JSON_TABLE 回填 -> 删除 skills_json 列。
-- 新代码（NpcSkillMapper / BattleService）与本迁移同批部署，不读旧列。
-- ============================================================

CREATE TABLE npc_skill (
    id BIGINT PRIMARY KEY COMMENT '主键',
    npc_template_id BIGINT NOT NULL COMMENT 'NPC 模板 ID',
    skill_id BIGINT NOT NULL COMMENT '技能 ID',
    ordinal INT NOT NULL DEFAULT 0 COMMENT '技能在原数组中的顺序（影响 fallback 选择）',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_npc_skill_npc
        FOREIGN KEY (npc_template_id) REFERENCES npc_template(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_npc_skill_skill
        FOREIGN KEY (skill_id) REFERENCES skill(id)
        ON DELETE CASCADE,

    INDEX idx_npc_skill_npc (npc_template_id),
    INDEX idx_npc_skill_skill (skill_id),
    UNIQUE KEY uk_npc_skill (npc_template_id, skill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='NPC 技能配置表（替代 npc_template.skills_json）';

-- 回填：炸开 skills_json 数组，按 code JOIN skill 表取 skill_id。
-- ID 采用 5e18 起始的独立区段，远高于当前雪花 ID（约 2.06e18），避免与运行时插入冲突。
INSERT INTO npc_skill (id, npc_template_id, skill_id, ordinal)
SELECT
    5000000000000000000 + ROW_NUMBER() OVER (ORDER BY n.id, jt.ord) AS id,
    n.id AS npc_template_id,
    s.id AS skill_id,
    jt.ord AS ordinal
FROM npc_template n
JOIN JSON_TABLE(
    n.skills_json,
    '$[*]' COLUMNS (
        skill_code VARCHAR(64) CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci PATH '$',
        ord FOR ORDINALITY
    )
) jt ON TRUE
JOIN skill s ON s.code = jt.skill_code;

-- 回填完成后删除冗余 JSON 列。
ALTER TABLE npc_template DROP COLUMN skills_json;
