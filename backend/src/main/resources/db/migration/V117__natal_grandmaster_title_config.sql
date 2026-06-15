INSERT INTO game_config (config_key, config_value, description, enabled)
SELECT 'natal.grandmaster_title_code', 'NATAL_GRAND_MASTER', '本命法宝全服首位 10 阶授予的称号 code', 1
WHERE NOT EXISTS (SELECT 1 FROM game_config WHERE config_key = 'natal.grandmaster_title_code');
