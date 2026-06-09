-- Split equipped skills into active/passive slots and migrate existing equipped rows.

ALTER TABLE player_skill
ADD COLUMN slot_type VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '技能栏类型：ACTIVE/PASSIVE' AFTER equipped,
ADD INDEX idx_player_skill_slot (player_id, equipped, slot_type);

UPDATE player_skill ps
JOIN skill s ON s.id = ps.skill_id
SET ps.slot_type = CASE WHEN s.type = 'PASSIVE' THEN 'PASSIVE' ELSE 'ACTIVE' END;

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('player.max_active_skills', '3', '角色主动功法栏位上限', 1),
    ('player.max_passive_skills', '4', '角色被动功法栏位上限', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);

DELETE FROM game_config WHERE config_key = 'player.max_equipped_skills';
