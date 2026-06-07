-- 将散落在后端代码中的玩法调参常量统一迁移到 game_config，便于 GM 后台调整。
INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    -- 角色与装备
    ('player.max_equipped_skills', '4', '角色同时装备的技能数量上限', 1),
    ('player.max_skill_level', '10', '技能可升级到的最高等级', 1),
    ('equipment.max_level', '10', '装备可强化到的最高等级', 1),
    ('player.natural_hp_recovery_ratio_per_hour', '0.20', '离线/在线自然恢复气血占上限的每小时比例', 1),
    ('player.natural_mp_recovery_ratio_per_hour', '0.15', '离线/在线自然恢复灵力占上限的每小时比例', 1),
    -- 修炼与打坐
    ('cultivation.hp_recovery_ratio_per_hour', '0.50', '修炼时气血每小时恢复占上限比例', 1),
    ('cultivation.mp_recovery_ratio_per_hour', '0.35', '修炼时灵力每小时恢复占上限比例', 1),
    ('cultivation.rest_hp_recovery_ratio_per_hour', '2.00', '打坐休息时气血每小时恢复占上限比例', 1),
    ('cultivation.rest_mp_recovery_ratio_per_hour', '1.50', '打坐休息时灵力每小时恢复占上限比例', 1),
    -- 探索
    ('exploration.daily_limit', '5', '每日探索次数上限', 1),
    ('exploration.cooldown_seconds', '60', '两次探索之间的冷却秒数', 1),
    ('exploration.intel.default_history_limit', '8', '探索情报历史默认返回条数', 1),
    -- 战斗
    ('battle.max_supplies', '3', '战斗中最多携带的丹药补给数量', 1),
    ('battle.retreat_talisman_code', 'SHADOW_RETREAT_TALISMAN', '战斗撤退所需的符箓物品码', 1),
    ('battle.winrate.safe_threshold', '75', '胜率评估为「安全」的最低百分比', 1),
    ('battle.winrate.even_threshold', '50', '胜率评估为「势均」的最低百分比', 1),
    ('battle.winrate.danger_threshold', '30', '胜率评估为「危险」的最低百分比', 1),
    -- 宗门
    ('sect.discovery_contribution', '3', '发现资源点获得的贡献点', 1),
    ('sect.report_contribution', '1', '上报资源点获得的贡献点', 1),
    ('sect.max_notice_length', '80', '宗门公告最大字数', 1),
    -- 世界 Boss
    ('worldboss.daily_attack_limit', '10', '每日讨伐世界Boss次数上限', 1),
    ('worldboss.top_limit', '10', '世界Boss伤害榜展示人数', 1),
    -- 地图秘境探查（delve）
    ('world.delve.ttl_minutes', '30', '秘境探查会话有效分钟数', 1),
    ('world.delve.setback_keep_ratio', '0.65', '探查受挫时保留进度的比例', 1),
    ('world.delve.daily_yield', '100,70,50,30,30', '每日多次探查的产出序列（逗号分隔）', 1),
    -- 账号与社交文本
    ('account.max_nickname_length', '20', '角色昵称最大字数', 1),
    ('chat.max_content_length', '500', '单条聊天消息最大字数', 1),
    ('chat.max_history_limit', '100', '聊天历史一次最多返回条数', 1),
    -- 列表分页上限
    ('market.list_limit', '50', '交易行挂单列表返回上限', 1),
    ('merchant.trade_record_limit', '20', '商人成交记录返回上限', 1),
    ('merchant.default_merchant_code', 'QINGYUN_MERCHANT', '默认坊市商人编码', 1),
    ('ranking.list_limit', '50', '排行榜返回人数上限', 1),
    ('records.per_source_limit', '20', '编年史每个来源返回上限', 1),
    ('records.timeline_limit', '50', '编年史时间线返回上限', 1)
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    enabled = VALUES(enabled);
