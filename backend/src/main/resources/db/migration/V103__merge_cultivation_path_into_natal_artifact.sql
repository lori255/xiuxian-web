-- 修行路线玩法并入本命法宝：
-- 1) 删除独立路线表与路线等级配置。
-- 2) 本命法宝模板不再绑定 path_code，认主/重铸由玩家直接选择 artifact_code。

DROP TABLE IF EXISTS player_path;
DROP TABLE IF EXISTS path_template;

ALTER TABLE natal_artifact_template
    DROP INDEX path_code,
    DROP COLUMN path_code;

DELETE FROM game_config
WHERE config_key IN ('natal.unlock_path_level', 'natal.stage_per_path_level');

UPDATE item_template
SET description = '蕴含先天灵机的法宝胚，持有后可选择本命剑、本命丹炉、本命法印、本命阵盘等本命法宝认主。来源：世界 Boss 主力档首次达成（三期周本上线后转为周本首通保底）。'
WHERE code = 'NATAL_EMBRYO';

UPDATE natal_artifact_template
SET description = CASE code
    WHEN 'NATAL_SWORD' THEN '以剑意为核心的本命法宝，偏向攻击与爆发，认主后长期绑定。'
    WHEN 'NATAL_RELIC' THEN '以护体金身为核心的本命法宝，偏向气血、防御与站场，认主后长期绑定。'
    WHEN 'NATAL_FURNACE' THEN '以丹火温养为核心的本命法宝，偏向气血、灵力与续航，认主后长期绑定。'
    WHEN 'NATAL_SEAL' THEN '以五行法印为核心的本命法宝，偏向术法调度与均衡攻防，认主后长期绑定。'
    WHEN 'NATAL_DISK' THEN '以周天阵盘为核心的本命法宝，偏向攻守兼备与控场，认主后长期绑定。'
    ELSE description
END
WHERE code IN ('NATAL_SWORD', 'NATAL_RELIC', 'NATAL_FURNACE', 'NATAL_SEAL', 'NATAL_DISK');
