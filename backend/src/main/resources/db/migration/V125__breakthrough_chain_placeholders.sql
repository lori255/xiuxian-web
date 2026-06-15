-- 后期内容大扩展 Phase 0 · 0a：突破链占位。
-- 为 元婴→化神 … 渡劫→飞升 各境界插"占位破境丹"item + breakthrough_requirement 行(status=PLACEHOLDER)。
-- 占位丹 enabled=1、realm_required=目标境界；其获取闭环（配方/掉落）由对应境界纵切补齐并转 status=ACTIVE。
-- ObtainabilityValidator 对 PLACEHOLDER 输出 WARNING（不 FAIL）；合入纵切前校验无 PLACEHOLDER 残留。
-- 列结构以线上为准：item_template(id,code,name,item_type,rarity,realm_required,description,enabled)，无 effect_json。
-- 幂等：ON DUPLICATE KEY UPDATE 重跑安全。

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, description, enabled) VALUES
  (60001, 'SOUL_FORMATION_BREAKTHROUGH_PILL',  '化神破境丹', 'PILL', 'EPIC',      'SOUL_FORMATION',  '突破化神所需的破境丹（占位，待化神纵切补齐获取途径）', 1),
  (61001, 'VOID_REFINEMENT_BREAKTHROUGH_PILL', '炼虚破境丹', 'PILL', 'EPIC',      'VOID_REFINEMENT', '突破炼虚所需的破境丹（占位，待炼虚纵切补齐）',       1),
  (62001, 'INTEGRATION_BREAKTHROUGH_PILL',     '合体破境丹', 'PILL', 'LEGENDARY', 'INTEGRATION',     '突破合体所需的破境丹（占位，待合体纵切补齐）',       1),
  (63001, 'MAHAYANA_BREAKTHROUGH_PILL',        '大乘破境丹', 'PILL', 'LEGENDARY', 'MAHAYANA',        '突破大乘所需的破境丹（占位，待大乘纵切补齐）',       1),
  (64001, 'TRIBULATION_BREAKTHROUGH_PILL',     '渡劫破境丹', 'PILL', 'LEGENDARY', 'TRIBULATION',     '突破渡劫所需的破境丹（占位，待渡劫纵切补齐）',       1),
  (65001, 'ASCENSION_BREAKTHROUGH_PILL',       '飞升破境丹', 'PILL', 'LEGENDARY', 'ASCENSION',       '突破飞升所需的破境丹（占位，待飞升纵切补齐）',       1)
ON DUPLICATE KEY UPDATE
  name = VALUES(name), item_type = VALUES(item_type), rarity = VALUES(rarity),
  realm_required = VALUES(realm_required), description = VALUES(description), enabled = VALUES(enabled);

-- 突破料：source_realm=当前境界、min_realm_level=9、消耗对应"目标境界破境丹"，status=PLACEHOLDER。
-- 现有突破料 id 18101-18107（线上），此处从 18108 起，不冲突。
INSERT INTO breakthrough_requirement (id, source_realm, min_realm_level, item_template_id, quantity, sort_order, enabled, status) VALUES
  (18108, 'NASCHANT_SOUL',   9, 60001, 1, 10, 1, 'PLACEHOLDER'),
  (18109, 'SOUL_FORMATION',  9, 61001, 1, 10, 1, 'PLACEHOLDER'),
  (18110, 'VOID_REFINEMENT', 9, 62001, 1, 10, 1, 'PLACEHOLDER'),
  (18111, 'INTEGRATION',     9, 63001, 1, 10, 1, 'PLACEHOLDER'),
  (18112, 'MAHAYANA',        9, 64001, 1, 10, 1, 'PLACEHOLDER'),
  (18113, 'TRIBULATION',     9, 65001, 1, 10, 1, 'PLACEHOLDER')
ON DUPLICATE KEY UPDATE
  item_template_id = VALUES(item_template_id), quantity = VALUES(quantity),
  sort_order = VALUES(sort_order), enabled = VALUES(enabled), status = VALUES(status);
