-- ============================================
-- JSON字段全面移除 - 统一迁移脚本
-- 执行前请务必备份数据库！
-- ============================================

-- ============================================
-- 1. 掉落表系统
-- ============================================

-- 秘境掉落表（已创建在 V50）
-- secret_realm_drop 表

-- NPC掉落表（已创建在 V50）
-- npc_drop 表

-- 迁移完成后删除JSON列
-- ALTER TABLE secret_realm_template DROP COLUMN drop_table_json;
-- ALTER TABLE npc_template DROP COLUMN drop_table_json;

-- ============================================
-- 2. 物品效果系统
-- ============================================

CREATE TABLE item_effect (
    id BIGINT PRIMARY KEY,
    item_template_id BIGINT NOT NULL COMMENT '物品模板ID',
    effect_type VARCHAR(32) NOT NULL COMMENT '效果类型：HEAL/BUFF/DEBUFF/TOXIN_CURE/EXP_BOOST',
    effect_value INT NOT NULL COMMENT '效果数值',
    target_stat VARCHAR(32) COMMENT '目标属性：hp/mp/attack/defense',
    duration_seconds INT COMMENT '持续时间（秒），NULL表示即时',
    priority INT NOT NULL DEFAULT 0 COMMENT '执行优先级',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_item_effect_item
        FOREIGN KEY (item_template_id) REFERENCES item_template(id)
        ON DELETE CASCADE,
    INDEX idx_item (item_template_id),
    INDEX idx_type (effect_type),
    INDEX idx_stat (target_stat)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物品效果表';

-- ALTER TABLE item_template DROP COLUMN effect_json;

-- ============================================
-- 3. 装备词缀系统
-- ============================================

CREATE TABLE player_equipment_affix (
    id BIGINT PRIMARY KEY,
    equipment_id BIGINT NOT NULL COMMENT '装备ID',
    stat_type VARCHAR(32) NOT NULL COMMENT '属性类型：attack/defense/hp/mp/critical/dodge',
    stat_value INT NOT NULL COMMENT '属性值',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_equipment_affix_equipment
        FOREIGN KEY (equipment_id) REFERENCES player_equipment(id)
        ON DELETE CASCADE,
    INDEX idx_equipment (equipment_id),
    INDEX idx_stat_type (stat_type),
    UNIQUE KEY uk_equipment_stat (equipment_id, stat_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='装备词缀表';

-- ALTER TABLE player_equipment DROP COLUMN affix_json;

-- ============================================
-- 4. NPC技能系统
-- ============================================

CREATE TABLE npc_skill (
    id BIGINT PRIMARY KEY,
    npc_template_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL COMMENT '技能ID',
    priority INT NOT NULL DEFAULT 0 COMMENT '使用优先级',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_npc_skill_npc
        FOREIGN KEY (npc_template_id) REFERENCES npc_template(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_npc_skill_skill
        FOREIGN KEY (skill_id) REFERENCES skill(id)
        ON DELETE CASCADE,
    INDEX idx_npc (npc_template_id),
    INDEX idx_skill (skill_id),
    UNIQUE KEY uk_npc_skill (npc_template_id, skill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='NPC技能表';

-- ALTER TABLE npc_template DROP COLUMN skills_json;

-- ============================================
-- 5. 配方系统
-- ============================================

CREATE TABLE recipe_input (
    id BIGINT PRIMARY KEY,
    recipe_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_recipe_input_recipe
        FOREIGN KEY (recipe_id) REFERENCES recipe_template(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_recipe_input_item
        FOREIGN KEY (item_template_id) REFERENCES item_template(id)
        ON DELETE CASCADE,
    INDEX idx_recipe (recipe_id),
    INDEX idx_item (item_template_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配方输入材料';

CREATE TABLE recipe_output (
    id BIGINT PRIMARY KEY,
    recipe_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    min_quantity INT NOT NULL DEFAULT 1,
    max_quantity INT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_recipe_output_recipe
        FOREIGN KEY (recipe_id) REFERENCES recipe_template(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_recipe_output_item
        FOREIGN KEY (item_template_id) REFERENCES item_template(id)
        ON DELETE CASCADE,
    INDEX idx_recipe (recipe_id),
    INDEX idx_item (item_template_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配方输出物品';

-- ALTER TABLE recipe_template DROP COLUMN input_json;
-- ALTER TABLE recipe_template DROP COLUMN output_json;
-- ALTER TABLE recipe_template DROP COLUMN usage_tags_json;
-- ALTER TABLE recipe_template DROP COLUMN success_rate_json;

-- ============================================
-- 6. 任务条件与奖励系统
-- ============================================

CREATE TABLE task_condition (
    id BIGINT PRIMARY KEY,
    task_type VARCHAR(32) NOT NULL COMMENT 'DAILY/ACHIEVEMENT/LONG/SECT',
    task_id BIGINT NOT NULL COMMENT '任务ID',
    condition_type VARCHAR(32) NOT NULL COMMENT 'KILL_NPC/GATHER_ITEM/REACH_REALM/COMPLETE_QUEST',
    target_id VARCHAR(64) COMMENT '目标ID（如npc_id, item_id）',
    required_count INT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_task (task_type, task_id),
    INDEX idx_type (condition_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务条件';

CREATE TABLE task_reward (
    id BIGINT PRIMARY KEY,
    task_type VARCHAR(32) NOT NULL,
    task_id BIGINT NOT NULL,
    reward_type VARCHAR(32) NOT NULL COMMENT 'EXP/SPIRIT_STONE/ITEM',
    reward_value BIGINT NOT NULL COMMENT '奖励数值或物品ID',
    quantity INT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_task (task_type, task_id),
    INDEX idx_type (reward_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务奖励';

-- ALTER TABLE daily_task_template DROP COLUMN condition_json;
-- ALTER TABLE daily_task_template DROP COLUMN reward_json;
-- ALTER TABLE achievement_template DROP COLUMN condition_json;
-- ALTER TABLE achievement_template DROP COLUMN reward_json;
-- ALTER TABLE long_task_template DROP COLUMN cost_json;
-- ALTER TABLE long_task_template DROP COLUMN reward_json;
-- ALTER TABLE sect_task_template DROP COLUMN cost_json;
-- ALTER TABLE sect_task_template DROP COLUMN reward_json;

-- ============================================
-- 7. 探幽事件选项
-- ============================================

CREATE TABLE delve_event_choice (
    id BIGINT PRIMARY KEY,
    event_template_id BIGINT NOT NULL,
    choice_id VARCHAR(64) NOT NULL COMMENT '选项唯一标识',
    choice_text TEXT NOT NULL COMMENT '选项文本',
    risk_level INT NOT NULL DEFAULT 0 COMMENT '风险等级 0-100',
    required_realm VARCHAR(32) COMMENT '需求境界',
    reward_exp INT DEFAULT 0,
    reward_spirit_stone INT DEFAULT 0,
    success_rate DECIMAL(5,2) COMMENT '成功率',
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_event_choice_event
        FOREIGN KEY (event_template_id) REFERENCES delve_event_template(id)
        ON DELETE CASCADE,
    INDEX idx_event (event_template_id),
    UNIQUE KEY uk_event_choice (event_template_id, choice_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='探幽事件选项';

-- ALTER TABLE delve_event_template DROP COLUMN choices_json;

-- ============================================
-- 8. 地图节点标签
-- ============================================

CREATE TABLE map_node_tag (
    id BIGINT PRIMARY KEY,
    node_id BIGINT NOT NULL,
    tag_type VARCHAR(32) NOT NULL COMMENT 'RESOURCE/ENCOUNTER',
    tag_value VARCHAR(64) NOT NULL COMMENT '标签值',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_node_tag_node
        FOREIGN KEY (node_id) REFERENCES map_node(id)
        ON DELETE CASCADE,
    INDEX idx_node (node_id),
    INDEX idx_type_value (tag_type, tag_value),
    UNIQUE KEY uk_node_tag (node_id, tag_type, tag_value)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='地图节点标签';

-- ALTER TABLE map_node DROP COLUMN resource_tags_json;
-- ALTER TABLE map_node DROP COLUMN encounter_tags_json;

-- ============================================
-- 9. 设施升级系统
-- ============================================

CREATE TABLE facility_upgrade_level (
    id BIGINT PRIMARY KEY,
    facility_code VARCHAR(64) NOT NULL COMMENT '设施代码',
    level INT NOT NULL COMMENT '等级',
    cost_spirit_stone INT NOT NULL DEFAULT 0 COMMENT '升级消耗灵石',
    cost_time_hours INT NOT NULL DEFAULT 0 COMMENT '升级耗时（小时）',
    cultivation_bonus_percent INT NOT NULL DEFAULT 0 COMMENT '修炼加成百分比',
    description VARCHAR(255),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_facility_level_template
        FOREIGN KEY (facility_code) REFERENCES facility_template(code)
        ON DELETE CASCADE,
    INDEX idx_facility (facility_code),
    UNIQUE KEY uk_facility_level (facility_code, level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设施升级等级表';

-- ALTER TABLE facility_template DROP COLUMN upgrade_cost_json;
-- ALTER TABLE facility_template DROP COLUMN effect_json;

-- ============================================
-- 10. 技能升级消耗
-- ============================================

CREATE TABLE skill_upgrade_cost (
    id BIGINT PRIMARY KEY,
    skill_id BIGINT NOT NULL,
    from_level INT NOT NULL COMMENT '当前等级',
    to_level INT NOT NULL COMMENT '目标等级',
    cost_spirit_stone INT NOT NULL DEFAULT 0,
    cost_item_id BIGINT COMMENT '消耗物品ID',
    cost_item_quantity INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_skill_cost_skill
        FOREIGN KEY (skill_id) REFERENCES skill(id)
        ON DELETE CASCADE,
    INDEX idx_skill (skill_id),
    UNIQUE KEY uk_skill_level (skill_id, from_level, to_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='技能升级消耗';

-- ALTER TABLE skill DROP COLUMN upgrade_cost_json;

-- ============================================
-- 11. 路线配置系统
-- ============================================

CREATE TABLE path_bonus (
    id BIGINT PRIMARY KEY,
    path_code VARCHAR(64) NOT NULL,
    bonus_type VARCHAR(32) NOT NULL COMMENT '加成类型：ATTACK/DEFENSE/HP/MP/EXP',
    bonus_value INT NOT NULL COMMENT '加成数值',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_path_bonus_path
        FOREIGN KEY (path_code) REFERENCES path_template(code)
        ON DELETE CASCADE,
    INDEX idx_path (path_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='路线加成';

CREATE TABLE path_hint (
    id BIGINT PRIMARY KEY,
    path_code VARCHAR(64) NOT NULL,
    hint_type VARCHAR(32) NOT NULL COMMENT 'BATTLE/EXPLORATION',
    hint_text TEXT NOT NULL,
    priority INT NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_path_hint_path
        FOREIGN KEY (path_code) REFERENCES path_template(code)
        ON DELETE CASCADE,
    INDEX idx_path (path_code),
    INDEX idx_type (hint_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='路线提示';

-- ALTER TABLE path_template DROP COLUMN bonus_json;
-- ALTER TABLE path_template DROP COLUMN exploration_bonus_json;
-- ALTER TABLE path_template DROP COLUMN combat_style_json;
-- ALTER TABLE path_template DROP COLUMN unlock_json;
-- ALTER TABLE path_template DROP COLUMN battle_hints_json;
-- ALTER TABLE path_template DROP COLUMN exploration_hints_json;
-- ALTER TABLE path_template DROP COLUMN recommended_actions_json;

-- ============================================
-- 12. 称号属性
-- ============================================

CREATE TABLE title_attribute (
    id BIGINT PRIMARY KEY,
    title_code VARCHAR(64) NOT NULL,
    attr_type VARCHAR(32) NOT NULL COMMENT '属性类型',
    attr_value INT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_title_attr_title
        FOREIGN KEY (title_code) REFERENCES title_template(code)
        ON DELETE CASCADE,
    INDEX idx_title (title_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='称号属性';

-- ALTER TABLE title_template DROP COLUMN attr_json;

-- ============================================
-- 说明：
-- 1. 所有 DROP COLUMN 语句已注释，请在确认数据迁移完成后手动执行
-- 2. 历史快照类JSON字段（battle_log_json等）保留不删除
-- 3. 临时状态JSON字段（state_json等）保留，建议后续移入Redis
-- ============================================
