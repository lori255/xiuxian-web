-- 创建掉落表关联表
-- 替代 secret_realm_template.drop_table_json 和 npc_template.drop_table_json

-- 秘境掉落表
CREATE TABLE secret_realm_drop (
    id BIGINT PRIMARY KEY COMMENT '主键',
    realm_id BIGINT NOT NULL COMMENT '秘境模板ID',
    item_template_id BIGINT NOT NULL COMMENT '物品模板ID',
    drop_chance DECIMAL(5,4) NOT NULL COMMENT '掉落概率 0-1',
    min_quantity INT NOT NULL DEFAULT 1 COMMENT '最小数量',
    max_quantity INT NOT NULL DEFAULT 1 COMMENT '最大数量',
    weight INT NOT NULL DEFAULT 100 COMMENT '权重（用于多掉落池）',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_realm_drop_realm
        FOREIGN KEY (realm_id) REFERENCES secret_realm_template(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_realm_drop_item
        FOREIGN KEY (item_template_id) REFERENCES item_template(id)
        ON DELETE CASCADE,

    INDEX idx_realm (realm_id),
    INDEX idx_item (item_template_id),
    INDEX idx_chance (drop_chance DESC),
    UNIQUE KEY uk_realm_item (realm_id, item_template_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秘境掉落表';

-- NPC掉落表
CREATE TABLE npc_drop (
    id BIGINT PRIMARY KEY COMMENT '主键',
    npc_template_id BIGINT NOT NULL COMMENT 'NPC模板ID',
    item_template_id BIGINT NOT NULL COMMENT '物品模板ID',
    drop_chance DECIMAL(5,4) NOT NULL COMMENT '掉落概率 0-1',
    min_quantity INT NOT NULL DEFAULT 1 COMMENT '最小数量',
    max_quantity INT NOT NULL DEFAULT 1 COMMENT '最大数量',
    weight INT NOT NULL DEFAULT 100 COMMENT '权重',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_npc_drop_npc
        FOREIGN KEY (npc_template_id) REFERENCES npc_template(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_npc_drop_item
        FOREIGN KEY (item_template_id) REFERENCES item_template(id)
        ON DELETE CASCADE,

    INDEX idx_npc (npc_template_id),
    INDEX idx_item (item_template_id),
    INDEX idx_chance (drop_chance DESC),
    UNIQUE KEY uk_npc_item (npc_template_id, item_template_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='NPC掉落表';
