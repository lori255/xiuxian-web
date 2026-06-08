-- 调整探幽复杂事件触发概率与破障丹事件权重，让「壁上残诀」以合理频率触发。
-- 背景：修复 delveDeeper "最深 DEEP 层直接进核心、不掷复杂事件" 的逻辑后，
--       配合下列两项数值微调，使破障丹整局触发率约 17%（约每 5~6 局稳定一次）。

-- 1) 复杂事件触发概率 30 -> 40
UPDATE game_config
SET config_value = '40'
WHERE config_key = 'world.delve.complex_event_chance';

-- 2) 壁上残诀（破障丹来源）权重 4 -> 6
--    临时洞府 DEEP 层 eligible 含 ANY 的洞府灵滴(12)，会稀释稀有事件占比，
--    适度提权让破障丹在 DEEP 层占比更合理。
UPDATE delve_event_template
SET weight = 6
WHERE code = 'CAVE_WALL_MANTRA';

