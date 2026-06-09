-- ============================================================
-- JSON 关系化切片 #2：recipe_template.input_json / output_json
--
-- 背景：
-- - input_json: [{code, quantity}] 数组，表示配方输入材料
-- - output_json: {items:[{code, quantity}], professionExp} 表示产物和副业经验
--
-- 改造策略：
-- - input_json -> recipe_input 表（一对多）
-- - output_json.items -> recipe_output 表（一对多）
-- - output_json.professionExp -> recipe_template.profession_exp 列（拍平标量）
--
-- 本迁移：建表 -> 添加列 -> 回填 -> 删除 JSON 列
-- ============================================================

-- Step 1: 建 input 子表
DROP TABLE IF EXISTS recipe_input;
CREATE TABLE recipe_input (
    id BIGINT PRIMARY KEY COMMENT '主键',
    recipe_id BIGINT NOT NULL COMMENT '配方模板 ID',
    item_template_id BIGINT NOT NULL COMMENT '材料物品模板 ID',
    quantity INT NOT NULL COMMENT '所需数量',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_recipe_input_recipe
        FOREIGN KEY (recipe_id) REFERENCES recipe_template(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_recipe_input_item
        FOREIGN KEY (item_template_id) REFERENCES item_template(id)
        ON DELETE CASCADE,

    INDEX idx_recipe_input_recipe (recipe_id),
    INDEX idx_recipe_input_item (item_template_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配方输入材料表（替代 recipe_template.input_json）';

-- Step 2: 建 output 子表
DROP TABLE IF EXISTS recipe_output;
CREATE TABLE recipe_output (
    id BIGINT PRIMARY KEY COMMENT '主键',
    recipe_id BIGINT NOT NULL COMMENT '配方模板 ID',
    item_template_id BIGINT NOT NULL COMMENT '产物物品模板 ID',
    quantity INT NOT NULL COMMENT '产出数量',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_recipe_output_recipe
        FOREIGN KEY (recipe_id) REFERENCES recipe_template(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_recipe_output_item
        FOREIGN KEY (item_template_id) REFERENCES item_template(id)
        ON DELETE CASCADE,

    INDEX idx_recipe_output_recipe (recipe_id),
    INDEX idx_recipe_output_item (item_template_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配方产物表（替代 recipe_template.output_json.items）';

-- Step 3: 添加 profession_exp 列。
-- 部分已导入环境可能提前带有该列；MySQL 不支持 ADD COLUMN IF NOT EXISTS，
-- 因此用 information_schema + prepared statement 做兼容。
SET @recipe_profession_exp_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'recipe_template'
      AND COLUMN_NAME = 'profession_exp'
);
SET @recipe_profession_exp_ddl = IF(
    @recipe_profession_exp_exists = 0,
    'ALTER TABLE recipe_template ADD COLUMN profession_exp INT NOT NULL DEFAULT 0',
    'SELECT 1'
);
PREPARE recipe_profession_exp_stmt FROM @recipe_profession_exp_ddl;
EXECUTE recipe_profession_exp_stmt;
DEALLOCATE PREPARE recipe_profession_exp_stmt;

-- Step 4: 回填 input 表（炸开 input_json 数组）
INSERT INTO recipe_input (id, recipe_id, item_template_id, quantity)
SELECT
    5100000000000000000 + ROW_NUMBER() OVER (ORDER BY r.id, jt.ord) AS id,
    r.id AS recipe_id,
    it.id AS item_template_id,
    jt.quantity
FROM recipe_template r
JOIN JSON_TABLE(
    r.input_json,
    '$[*]' COLUMNS (
        item_code VARCHAR(64) CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci PATH '$.code',
        quantity INT PATH '$.quantity',
        ord FOR ORDINALITY
    )
) jt ON TRUE
JOIN item_template it ON it.code = jt.item_code;

-- Step 5: 回填 output 表（炸开 output_json.items 数组）
INSERT INTO recipe_output (id, recipe_id, item_template_id, quantity)
SELECT
    5200000000000000000 + ROW_NUMBER() OVER (ORDER BY r.id, jt.ord) AS id,
    r.id AS recipe_id,
    it.id AS item_template_id,
    jt.quantity
FROM recipe_template r
JOIN JSON_TABLE(
    r.output_json,
    '$.items[*]' COLUMNS (
        item_code VARCHAR(64) CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci PATH '$.code',
        quantity INT PATH '$.quantity',
        ord FOR ORDINALITY
    )
) jt ON TRUE
JOIN item_template it ON it.code = jt.item_code;

-- Step 6: 回填 profession_exp 列（提取 output_json.professionExp）
UPDATE recipe_template r
SET profession_exp = JSON_EXTRACT(r.output_json, '$.professionExp');

-- Step 7: 删除冗余 JSON 列
ALTER TABLE recipe_template DROP COLUMN input_json;
ALTER TABLE recipe_template DROP COLUMN output_json;
