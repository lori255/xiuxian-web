-- 阶段 4.3：展示字典配置表
--
-- meta_code_registry 只承载 code -> name/description/sort_order 这类展示元信息。
-- 不承载掉落概率、境界排序计算、稀有度权重等业务规则。

CREATE TABLE meta_code_registry (
    id BIGINT PRIMARY KEY,
    category VARCHAR(64) NOT NULL,
    code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_meta_code_registry_category_code (category, code),
    KEY idx_meta_code_registry_category_enabled (category, enabled, sort_order),
    KEY idx_meta_code_registry_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO meta_code_registry (id, category, code, name, description, sort_order, enabled) VALUES
(6900000000000000001, 'SOURCE_TYPE', 'NPC_DROP', '怪物掉落', '物品来源：NPC 或怪物掉落', 10, 1),
(6900000000000000002, 'SOURCE_TYPE', 'MAP_NODE_DROP', '地图产出', '物品来源：地图节点采集或探幽产出', 20, 1),
(6900000000000000003, 'SOURCE_TYPE', 'RECIPE_OUTPUT', '合成产出', '物品来源：副业合成产出', 30, 1),
(6900000000000000004, 'SOURCE_TYPE', 'MERCHANT_OFFER', '商人商品', '物品来源：商人商品', 40, 1),
(6900000000000000005, 'SOURCE_TYPE', 'SECT_SHOP', '宗门商店', '物品来源：宗门商店兑换', 50, 1),

(6900000000000000101, 'USAGE_TYPE', 'RECIPE_INPUT', '合成材料', '物品用途：作为合成材料', 10, 1),
(6900000000000000102, 'USAGE_TYPE', 'ITEM_EFFECT', '使用效果', '物品用途：使用后产生效果', 20, 1),

(6900000000000000201, 'ITEM_TYPE', 'PILL', '丹药', '物品类型：丹药', 10, 1),
(6900000000000000202, 'ITEM_TYPE', 'MATERIAL', '材料', '物品类型：材料', 20, 1),
(6900000000000000203, 'ITEM_TYPE', 'SKILL_MANUAL', '功法书', '物品类型：功法书', 30, 1),
(6900000000000000204, 'ITEM_TYPE', 'EQUIPMENT', '装备', '物品类型：装备', 40, 1),
(6900000000000000205, 'ITEM_TYPE', 'TALISMAN', '符箓', '物品类型：符箓', 50, 1),
(6900000000000000206, 'ITEM_TYPE', 'CURRENCY', '货币', '物品类型：货币', 60, 1),
(6900000000000000207, 'ITEM_TYPE', 'RESOURCE', '资源', '物品类型：资源', 70, 1),
(6900000000000000208, 'ITEM_TYPE', 'TREASURE', '奇珍', '物品类型：奇珍', 80, 1),
(6900000000000000209, 'ITEM_TYPE', 'UNKNOWN', '未知物品', '物品类型：未知', 900, 1),

(6900000000000000301, 'RARITY', 'COMMON', '凡品', '品阶：凡品', 10, 1),
(6900000000000000302, 'RARITY', 'UNCOMMON', '良品', '品阶：良品', 20, 1),
(6900000000000000303, 'RARITY', 'RARE', '上品', '品阶：上品', 30, 1),
(6900000000000000304, 'RARITY', 'EPIC', '极品', '品阶：极品', 40, 1),
(6900000000000000305, 'RARITY', 'LEGENDARY', '传说', '品阶：传说', 50, 1),

(6900000000000000401, 'REALM', 'QI_REFINING', '练气', '境界：练气', 10, 1),
(6900000000000000402, 'REALM', 'FOUNDATION', '筑基', '境界：筑基', 20, 1),
(6900000000000000403, 'REALM', 'GOLDEN_CORE', '金丹', '境界：金丹', 30, 1),
(6900000000000000404, 'REALM', 'NASCHANT_SOUL', '元婴', '境界：元婴', 40, 1),

(6900000000000000501, 'DROP_MODE', 'INDEPENDENT', '独立判定', '掉落模式：逐项独立按概率判定', 10, 1),
(6900000000000000502, 'DROP_MODE', 'WEIGHTED', '权重抽取', '掉落模式：按权重抽取', 20, 1),

(6900000000000000601, 'TARGET_TYPE', 'ITEM', '物品', '奖励目标：物品', 10, 1),
(6900000000000000602, 'TARGET_TYPE', 'CURRENCY', '货币', '奖励目标：货币', 20, 1),
(6900000000000000603, 'TARGET_TYPE', 'STAT', '数值', '奖励目标：角色数值', 30, 1),
(6900000000000000604, 'TARGET_TYPE', 'RESOURCE', '资源', '奖励目标：资源', 40, 1),

(6900000000000000701, 'BIND_TYPE', 'BOUND', '绑定', '绑定状态：绑定', 10, 1),
(6900000000000000702, 'BIND_TYPE', 'UNBOUND', '非绑定', '绑定状态：非绑定', 20, 1),

(6900000000000000801, 'REWARD_SOURCE_TYPE', 'BATTLE', '战斗', '奖励来源：战斗', 10, 1),
(6900000000000000802, 'REWARD_SOURCE_TYPE', 'EXPLORE', '探索', '奖励来源：探索', 20, 1),
(6900000000000000803, 'REWARD_SOURCE_TYPE', 'ITEM_USE', '服丹', '奖励来源：物品使用', 30, 1),
(6900000000000000804, 'REWARD_SOURCE_TYPE', 'DAILY_TASK', '今日目标', '奖励来源：今日目标', 40, 1),
(6900000000000000805, 'REWARD_SOURCE_TYPE', 'SECT_TASK', '宗门任务', '奖励来源：宗门任务', 50, 1),
(6900000000000000806, 'REWARD_SOURCE_TYPE', 'LONG_TASK', '长期派遣', '奖励来源：长期派遣', 60, 1),
(6900000000000000807, 'REWARD_SOURCE_TYPE', 'ACHIEVEMENT', '成就', '奖励来源：成就', 70, 1),
(6900000000000000808, 'REWARD_SOURCE_TYPE', 'MARKET', '坊市', '奖励来源：坊市', 80, 1),

(6900000000000000901, 'RECORD_STATUS', 'ACTIVE', '进行中', '记录状态：进行中', 10, 1),
(6900000000000000902, 'RECORD_STATUS', 'RUNNING', '进行中', '记录状态：进行中', 11, 1),
(6900000000000000903, 'RECORD_STATUS', 'RESOLVING', '结算中', '记录状态：结算中', 20, 1),
(6900000000000000904, 'RECORD_STATUS', 'RESOLVED', '已结算', '记录状态：已结算', 30, 1),
(6900000000000000905, 'RECORD_STATUS', 'FINISHED', '已结算', '记录状态：已结算', 31, 1),
(6900000000000000906, 'RECORD_STATUS', 'EXPIRED', '已过期', '记录状态：已过期', 40, 1),
(6900000000000000907, 'RECORD_STATUS', 'READY', '可领取', '记录状态：可领取', 50, 1),
(6900000000000000908, 'RECORD_STATUS', 'CLAIMED', '已领取', '记录状态：已领取', 60, 1),
(6900000000000000909, 'RECORD_STATUS', 'CANCELED', '已取消', '记录状态：已取消', 70, 1),
(6900000000000000910, 'RECORD_STATUS', 'SUCCESS', '成功', '记录状态：成功', 80, 1),
(6900000000000000911, 'RECORD_STATUS', 'FAILED', '失败', '记录状态：失败', 90, 1),
(6900000000000000912, 'RECORD_STATUS', 'WIN', '胜利', '记录状态：胜利', 100, 1),
(6900000000000000913, 'RECORD_STATUS', 'LOSE', '失败', '记录状态：失败', 110, 1),

(6900000000000001001, 'ACTION_TYPE', 'EXPLORE', '探索', '行为类型：探索', 10, 1),
(6900000000000001002, 'ACTION_TYPE', 'BATTLE', '战斗', '行为类型：战斗', 20, 1),
(6900000000000001003, 'ACTION_TYPE', 'USE_PILL', '服丹', '行为类型：服丹', 30, 1),
(6900000000000001004, 'ACTION_TYPE', 'ITEM_USE', '服丹', '行为类型：物品使用', 31, 1),
(6900000000000001005, 'ACTION_TYPE', 'LEARN_SKILL', '功法', '行为类型：学习功法', 40, 1),
(6900000000000001006, 'ACTION_TYPE', 'BREAKTHROUGH', '突破', '行为类型：突破', 50, 1),
(6900000000000001007, 'ACTION_TYPE', 'EQUIP_ITEM', '装备', '行为类型：装备', 60, 1),
(6900000000000001008, 'ACTION_TYPE', 'UPGRADE_EQUIPMENT', '淬器', '行为类型：淬器', 70, 1),
(6900000000000001009, 'ACTION_TYPE', 'SECT_CONTRIBUTION', '宗门贡献', '行为类型：宗门贡献', 80, 1),
(6900000000000001010, 'ACTION_TYPE', 'SECT_SHOP_PURCHASE', '宗门兑换', '行为类型：宗门兑换', 90, 1),
(6900000000000001011, 'ACTION_TYPE', 'CULTIVATION', '闭关', '行为类型：闭关', 100, 1),
(6900000000000001012, 'ACTION_TYPE', 'SECT', '宗门', '行为类型：宗门', 110, 1),

(6900000000000001101, 'DROP_CHANNEL', 'BATTLE', '战斗', '掉落通道：战斗', 10, 1),
(6900000000000001102, 'DROP_CHANNEL', 'GATHER', '采集', '掉落通道：地图采集', 20, 1),
(6900000000000001103, 'DROP_CHANNEL', 'SKILL_MANUAL', '功法', '掉落通道：功法探寻', 30, 1);
