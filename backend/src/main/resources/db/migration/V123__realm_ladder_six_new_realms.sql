-- 后期内容大扩展 Phase 0 · 0a：元婴之上 6 境界阶梯（化神→飞升）。
-- 战斗等级轴 g=境界序号×9+层级，maxCombatLevel 由 RealmService 按境界数自动算（4→10 境 ⇒ 36→90），无需改代码。
--
-- 注意（实读代码所得，见计划"错误假设纠正"）：
--   stat_multiplier / min_exp 是历史"死字段"（全 Java 代码库零引用）——此处仍填自洽文档值仅供展示/未来用，
--   平衡断言以 canonical(g)/nextBreakthroughExp/hunt_base_* 等真实生效路径为准（见 BalanceProbe）。
--   元婴库内 code 为历史拼写 NASCHANT_SOUL；新 6 境界用正确拼写新 code（无历史包袱）。
-- 幂等：模板曲线以代码为准，用 ON DUPLICATE KEY UPDATE 重跑覆盖。

-- 加宽 stat_multiplier：原 DECIMAL(5,2) 上限 999.99，容不下飞升的文档值；加宽对现有4行安全（仅展示/未来用）。
ALTER TABLE realm_template
    MODIFY COLUMN stat_multiplier DECIMAL(8,2) NOT NULL DEFAULT 1.0 COMMENT '属性倍率（历史死字段，仅展示/未来用）';

INSERT INTO realm_template
  (id, code, name, display_order, min_exp, stat_multiplier, description, hunt_base_exp, hunt_base_stone, natal_max_stage)
VALUES
  (5,  'SOUL_FORMATION',  '化神', 4,   250000,   37.00, '神识化形，言出法随，初窥天地法则。',     1200,   900,  10),
  (6,  'VOID_REFINEMENT', '炼虚', 5,   600000,   82.00, '炼神返虚，举手投足引动周天灵机。',       2400,  1800,  10),
  (7,  'INTEGRATION',     '合体', 6,  1400000,  180.00, '法力与法则合体，肉身即是法域。',         4800,  3600,  10),
  (8,  'MAHAYANA',        '大乘', 7,  3200000,  396.00, '大乘圆满，一念可崩山填海。',             9600,  7200,  10),
  (9,  'TRIBULATION',     '渡劫', 8,  7000000,  870.00, '直面天劫，于生死之间淬炼道果。',        19200, 14400,  10),
  (10, 'ASCENSION',       '飞升', 9, 15000000, 1900.00, '功行圆满，白日飞升，超脱此界。',        38400, 28800,  10)
ON DUPLICATE KEY UPDATE
  code = VALUES(code),
  name = VALUES(name),
  display_order = VALUES(display_order),
  min_exp = VALUES(min_exp),
  stat_multiplier = VALUES(stat_multiplier),
  description = VALUES(description),
  hunt_base_exp = VALUES(hunt_base_exp),
  hunt_base_stone = VALUES(hunt_base_stone),
  natal_max_stage = VALUES(natal_max_stage);
