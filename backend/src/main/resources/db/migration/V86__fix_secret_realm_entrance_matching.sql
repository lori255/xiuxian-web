-- 修复秘境入口匹配问题
--
-- 问题1：CAVE 节点无法匹配任何秘境（青溪水境 terrain=water 不匹配 CAVE）
-- 问题2：筑基期秘境 terrain=wasteland，但4个入口节点都不是 wasteland 类型
-- 问题3：高境界玩家从 RUINS 节点进入会匹配到练气期的"断碑剑境"
--
-- 修复：
-- 1. 青溪水境改为 terrain=plain，让 CAVE 节点能匹配
-- 2. 筑基期秘境改为能从现有节点进入
-- 3. 代码层面改为按境界从高到低匹配

UPDATE secret_realm_template 
SET entrance_rule_json = '{"terrain": "plain"}'
WHERE code = 'QINGXI_WATER_REALM';

UPDATE secret_realm_template 
SET entrance_rule_json = '{"terrain": "mountain", "specialLocation": "MINE"}'
WHERE code = 'FLAME_BONE_CRYPT';

UPDATE secret_realm_template 
SET entrance_rule_json = '{"terrain": "plain", "specialLocation": "CAVE"}'
WHERE code = 'ASH_REFINING_VAULT';
