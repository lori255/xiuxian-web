-- 探幽吸并「高级行动」：原来地标上分散的 11 个高级行动（采集/搜寻/辨药/登记/破阵/
-- 进入地点/侦查/追踪/挑战/交涉/扎营）改为在探幽逐层时按概率触发的事件卡，统一进入
-- 探幽的事件池，与各地标的「签名复杂事件」按权重共抽一个。
--
-- action_event_weight：单个「行动事件」在事件池中的权重。命中事件后，候选池 =
--   该地标可用签名事件（各用模板自身 weight）+ 该地标语境适用的行动事件（每个用本权重）。
--   设为 0 即关闭行动事件（代码侧 default 亦为 0，保证未配置环境/单测行为不变）。

INSERT INTO game_config (config_key, config_value, description, enabled)
VALUES
    ('world.delve.action_event_weight', '5', '探幽行动事件单条权重（与签名事件按权重共抽，0=关闭）', 1)
ON DUPLICATE KEY UPDATE description = VALUES(description), enabled = VALUES(enabled);
