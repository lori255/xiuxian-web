-- 后期内容大扩展 Phase 0 · 0f：一次性补字段，使成就/称号/灵宠/秘境可按境界扩展，避免每期改表。
-- 另给 breakthrough_requirement 加 status，支持"占位待补"（PLACEHOLDER）→纵切补实转 ACTIVE。
-- Flyway 版本化执行一次；MySQL 不支持 ADD COLUMN IF NOT EXISTS。

ALTER TABLE achievement_template
    ADD COLUMN target_realm VARCHAR(32) NULL COMMENT '目标境界（按境界派发的成就，可空=不限境界）';

ALTER TABLE title_template
    ADD COLUMN min_realm VARCHAR(32) NULL COMMENT '最低境界要求（可空=不限）';

ALTER TABLE pet_template
    ADD COLUMN realm_required VARCHAR(32) NULL COMMENT '灵宠对应/适配境界（可空=不限）';

ALTER TABLE secret_realm_template
    ADD COLUMN difficulty_grade VARCHAR(16) NOT NULL DEFAULT 'MID' COMMENT '难度分档 LOW/MID/HIGH（该境界 1-3/4-6/7-9 层推荐）';

ALTER TABLE breakthrough_requirement
    ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态 ACTIVE/PLACEHOLDER(待对应境界纵切补实获取闭环)';
