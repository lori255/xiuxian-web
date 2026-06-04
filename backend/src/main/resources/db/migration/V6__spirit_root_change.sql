CREATE TABLE IF NOT EXISTS spirit_root_change_record (
    id BIGINT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    from_root VARCHAR(32) NOT NULL,
    to_root VARCHAR(32) NOT NULL,
    cost_json JSON NOT NULL,
    status VARCHAR(24) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_spirit_root_change_player_time (player_id, created_at),
    CONSTRAINT fk_spirit_root_change_player FOREIGN KEY (player_id) REFERENCES player(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO item_template (id, code, name, item_type, rarity, realm_required, effect_json, source_text, description, enabled)
VALUES
    (6030, 'LIGHTNING_MARROW', '雷劫髓', 'MATERIAL', 'EPIC', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '风雷天门、雷劫试坛、金丹后高危探索', '雷劫落地后凝出的髓光，可牵引雷灵根重塑。', 1),
    (6031, 'PURE_JADE_MARROW', '无垢玉髓', 'MATERIAL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '秘境深层、宗门高级补给、坊市稀有求购', '温和无垢的玉髓，用于重塑经脉时稳定灵机。', 1),
    (6032, 'SPIRIT_SEAL_TALISMAN', '镇灵符', 'TALISMAN', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '制符副业、宗门商店、遗迹封印事件', '压住灵根转化时外溢灵机的符箓。', 1),
    (6033, 'MYSTIC_ICE_CORE', '玄冰灵核', 'MATERIAL', 'EPIC', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY()), '寒潭、水府、冰裂矿线高危探索', '极寒水脉中孕出的冰核，可牵引冰灵根重塑。', 1),
    (6034, 'MERIDIAN_GUARD_PILL', '护脉丹', 'PILL', 'RARE', 'FOUNDATION', JSON_OBJECT('effects', JSON_ARRAY(JSON_OBJECT('type', 'RESTORE_MP', 'value', 80))), '炼丹副业、金丹前秘境、宗门补给', '护住经脉的丹药，是灵根重塑的稳定辅材。', 1),
    (6035, 'HEAVEN_MARROW_CRYSTAL', '天髓晶', 'MATERIAL', 'LEGENDARY', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '金丹照影台、风雷天门首通、星海外环', '天光凝髓成晶，可牵引天灵根重塑。', 1),
    (6036, 'CREATION_SPIRIT_DEW', '造化灵液', 'MATERIAL', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '秘境首通、深层探索、宗门高阶兑换', '蕴含造化生机的灵液，能缓和灵根转化的冲击。', 1),
    (6037, 'CHAOS_SOURCE_CORE', '混沌源核', 'MATERIAL', 'LEGENDARY', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '星海陨核矿坑、古星坞、后期秘境核心', '混沌灵机凝成的核心，是重塑混沌灵根的主材。', 1),
    (6038, 'FIVE_ELEMENT_ORIGIN', '五行本源', 'MATERIAL', 'EPIC', 'GOLDEN_CORE', JSON_OBJECT('effects', JSON_ARRAY()), '五行高危地标、秘境深层、宗门高阶兑换', '五行灵机压缩后的本源结晶，可作为混沌重塑辅材。', 1)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    item_type = VALUES(item_type),
    rarity = VALUES(rarity),
    realm_required = VALUES(realm_required),
    effect_json = VALUES(effect_json),
    source_text = VALUES(source_text),
    description = VALUES(description),
    enabled = VALUES(enabled);
