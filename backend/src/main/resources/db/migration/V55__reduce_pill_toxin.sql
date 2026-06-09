-- 降低所有丹药丹毒累积量（应玩家反馈：丹毒累积过快，影响游戏体验）
--
-- 调整前：COMMON +5 / UNCOMMON +3 / RARE +2 / EPIC +1 / LEGENDARY 0
-- 调整后：COMMON +2 / UNCOMMON +1 / RARE +1 / EPIC 0 / LEGENDARY 0
--
-- 影响：
-- - 凡品丹药：每颗丹毒从 +5 降为 +2（减少 60%）
-- - 良品丹药：每颗丹毒从 +3 降为 +1（减少 67%）
-- - 上品丹药：每颗丹毒从 +2 降为 +1（减少 50%）
-- - 极品丹药：每颗丹毒从 +1 降为 0（无毒）
-- - 传说丹药：保持 0（无毒）
--
-- 突破惩罚保持不变（每层丹毒 -2% 突破率，上限 -30%）

UPDATE game_config SET config_value = '2' WHERE config_key = 'pill.toxin.per_pill.common';
UPDATE game_config SET config_value = '1' WHERE config_key = 'pill.toxin.per_pill.uncommon';
UPDATE game_config SET config_value = '1' WHERE config_key = 'pill.toxin.per_pill.rare';
UPDATE game_config SET config_value = '0' WHERE config_key = 'pill.toxin.per_pill.epic';
-- pill.toxin.per_pill.legendary 已经是 0，无需修改
