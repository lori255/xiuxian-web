-- 四期 A：探幽 Roguelike 化。
-- 每次探幽变成一次小构筑：三岔路（每层推进前同层三选一）+ 探幽词条（单次探幽会话内生效的临时增益）。
-- 让「这次探幽」与「上次探幽」不同，缓解 99 次/日重复点深入的疲劳。
-- 兼容：旧探幽会话无新字段，按默认（无岔路/无词条）走原结算逻辑。

-- ===== 1. player_node_delve 增列：会话种子 + 当前选路 + 已选词条 =====

ALTER TABLE player_node_delve
    ADD COLUMN session_seed BIGINT NULL COMMENT '本次探幽会话随机种子（startDelve 时生成，保证刷新不重 roll）' AFTER state_json,
    ADD COLUMN current_route VARCHAR(16) NULL COMMENT '本层已选岔路：SAFE/RISK/EVENT；为空表示未选路（不能深入）' AFTER session_seed,
    ADD COLUMN boons_json JSON NULL COMMENT '本次探幽已选词条 code 数组（仅会话内生效，收手/过期清空）' AFTER current_route;

-- ===== 2. 探幽词条模板 =====

CREATE TABLE IF NOT EXISTS delve_boon_template (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    effect_json JSON NOT NULL,                 -- {"yieldPercent":15}/{"riskFlat":-8}/{"setbackKeepPercent":10}/{"complexEventPercent":10}/{"auxBonus":1}/{"setbackImmune":true}
    rarity VARCHAR(16) NOT NULL,               -- COMMON/RARE/EPIC
    weight INT NOT NULL DEFAULT 100,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_delve_boon_enabled (enabled, rarity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 首批 15 条词条：COMMON 8 / RARE 5 / EPIC 2。
INSERT INTO delve_boon_template (id, code, name, description, effect_json, rarity, weight, enabled)
VALUES
    -- COMMON
    (1020001, 'BOON_KEEN_EYE', '灵眸', '本次探幽产出 +10%。', JSON_OBJECT('yieldPercent', 10), 'COMMON', 100, 1),
    (1020002, 'BOON_STEADY_STEP', '稳步', '本次探幽风险增量 -6。', JSON_OBJECT('riskFlat', -6), 'COMMON', 100, 1),
    (1020003, 'BOON_LUCKY_HAND', '巧手', '本次探幽产出 +8%。', JSON_OBJECT('yieldPercent', 8), 'COMMON', 100, 1),
    (1020004, 'BOON_CALM_MIND', '静心', '本次探幽遇挫保留率 +8%。', JSON_OBJECT('setbackKeepPercent', 8), 'COMMON', 100, 1),
    (1020005, 'BOON_SHARP_SENSE', '锐觉', '本次探幽复杂事件触发率 +8%。', JSON_OBJECT('complexEventPercent', 8), 'COMMON', 100, 1),
    (1020006, 'BOON_SURE_FOOT', '踏实', '本次探幽风险增量 -8。', JSON_OBJECT('riskFlat', -8), 'COMMON', 100, 1),
    (1020007, 'BOON_GATHERER', '采撷', '本次探幽产出 +12%。', JSON_OBJECT('yieldPercent', 12), 'COMMON', 90, 1),
    (1020008, 'BOON_PATIENCE', '沉稳', '本次探幽遇挫保留率 +10%。', JSON_OBJECT('setbackKeepPercent', 10), 'COMMON', 90, 1),
    -- RARE
    (1020009, 'BOON_RICH_VEIN', '富脉', '本次探幽产出 +20%。', JSON_OBJECT('yieldPercent', 20), 'RARE', 60, 1),
    (1020010, 'BOON_IRON_NERVE', '铁胆', '本次探幽风险增量 -14。', JSON_OBJECT('riskFlat', -14), 'RARE', 60, 1),
    (1020011, 'BOON_FORTUNE', '机缘', '本次探幽复杂事件触发率 +15%。', JSON_OBJECT('complexEventPercent', 15), 'RARE', 55, 1),
    (1020012, 'BOON_GUARDED', '守拙', '本次探幽遇挫保留率 +18%。', JSON_OBJECT('setbackKeepPercent', 18), 'RARE', 55, 1),
    (1020013, 'BOON_TREASURE_SENSE', '寻宝', '本次探幽产出 +18%，风险增量 -6。', JSON_OBJECT('yieldPercent', 18, 'riskFlat', -6), 'RARE', 50, 1),
    -- EPIC
    (1020014, 'BOON_LEYLINE_RESONANCE', '地脉共鸣', '本次探幽辅料掉落 +1（仍计周上限），产出 +15%。', JSON_OBJECT('auxBonus', 1, 'yieldPercent', 15), 'EPIC', 25, 1),
    (1020015, 'BOON_SNOW_TRACE', '踏雪无痕', '本次探幽遇挫必定保全已得收获。', JSON_OBJECT('setbackImmune', true), 'EPIC', 25, 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name), description = VALUES(description), effect_json = VALUES(effect_json),
    rarity = VALUES(rarity), weight = VALUES(weight), enabled = VALUES(enabled);

-- ===== 3. game_config =====

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('delve.route_safe_yield_percent', '80', '稳径产出系数（百分比）', 1),
    ('delve.route_safe_risk_percent', '50', '稳径风险增量系数（百分比，<100 为降低）', 1),
    ('delve.route_risk_yield_percent', '160', '险径产出系数（百分比）', 1),
    ('delve.route_risk_risk_percent', '200', '险径风险增量系数（百分比）', 1),
    ('delve.route_risk_keep_penalty_percent', '10', '险径额外降低的遇挫保留率', 1),
    ('delve.route_event_yield_percent', '60', '异径产出系数（百分比）', 1),
    ('delve.route_event_bonus_percent', '40', '异径复杂事件触发率加成（百分比点）', 1),
    ('delve.boon_interval_layers', '2', '每深入多少层提供一次词条三选一', 1),
    ('delve.boon_rarity_weight_common', '70', '词条三选一稀有度权重：普通', 1),
    ('delve.boon_rarity_weight_rare', '25', '词条三选一稀有度权重：稀有', 1),
    ('delve.boon_rarity_weight_epic', '5', '词条三选一稀有度权重：史诗', 1),
    ('delve.boon_cap_percent', '60', '词条对产出/风险的单次探幽聚合上限（百分比，防叠加失控）', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value), description = VALUES(description), enabled = VALUES(enabled);
