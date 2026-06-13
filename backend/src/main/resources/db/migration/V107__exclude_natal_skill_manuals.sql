-- 本命技能由本命法宝锻造解锁，不应进入普通功法玉简的掉落、商店或商人池。
-- V98 引入 path_type=NATAL 后，启动自动补数曾为这些技能生成 SKILL_MANUAL_* 配置；
-- 这里停用已生成的获取来源，避免玩家继续获得无法学习的本命功法玉简。

UPDATE drop_rule_item dri
JOIN item_template it ON it.code = dri.target_code
JOIN skill_manual sm ON sm.item_template_id = it.id
JOIN skill s ON s.id = sm.skill_id
SET dri.enabled = 0
WHERE s.path_type = 'NATAL'
  AND it.item_type = 'SKILL_MANUAL'
  AND it.code LIKE 'SKILL_MANUAL_%';

UPDATE sect_shop_item ssi
JOIN skill_manual sm ON sm.item_template_id = ssi.item_template_id
JOIN item_template it ON it.id = sm.item_template_id
JOIN skill s ON s.id = sm.skill_id
SET ssi.enabled = 0
WHERE s.path_type = 'NATAL'
  AND it.item_type = 'SKILL_MANUAL'
  AND it.code LIKE 'SKILL_MANUAL_%';

UPDATE merchant_offer_template mot
JOIN skill_manual sm ON sm.item_template_id = mot.item_template_id
JOIN item_template it ON it.id = sm.item_template_id
JOIN skill s ON s.id = sm.skill_id
SET mot.enabled = 0
WHERE s.path_type = 'NATAL'
  AND it.item_type = 'SKILL_MANUAL'
  AND it.code LIKE 'SKILL_MANUAL_%';

UPDATE merchant_daily_offer mdo
JOIN skill_manual sm ON sm.item_template_id = mdo.item_template_id
JOIN item_template it ON it.id = sm.item_template_id
JOIN skill s ON s.id = sm.skill_id
SET mdo.enabled = 0
WHERE s.path_type = 'NATAL'
  AND it.item_type = 'SKILL_MANUAL'
  AND it.code LIKE 'SKILL_MANUAL_%';
