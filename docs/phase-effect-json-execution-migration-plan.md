# 阶段：effect_json 实际执行迁移执行计划

> 前置：4.6 已完成展示迁移（effect_rule/effect_rule_item，177 条），4.8 已删除全部
> reward/cost/drop 旧 JSON。本阶段是"一切可配置化"主线的最后一个大项。

**Goal:** 物品使用、装备属性、装备评分/卖价/词缀的执行链全部切换到
effect_rule / effect_rule_item；配置侧（功法书自动投放）停写 effect_json；
补齐缺口回填后删除 item_template.effect_json 与 LegacyItemEffectAdapter，
前端不再解析 effect_json。

**回滚方案:** 代码层 git revert；V84 执行前对验证库 mysqldump 备份。

## 一、侦察结论（修正既有认知）

```text
1. 覆盖率"缺口 25"实情：23 个 MATERIAL 的 effect_json 是 {"effects": []}（本就无效果，
   无需规则）；2 个 TALISMAN 是 {"battleSupply": "RETREAT_GUARD"}。
2. battleSupply 在执行侧是死配置：BattleService.reserveBattleSupplies 硬编码
   retreatTalismanCode()（game_config）+ itemType=TALISMAN 校验，从不解析 effect_json。
   因此只需为其建展示规则（effect_type=BATTLE_SUPPLY），无执行迁移。
3. UNLOCK_SKILL 执行不依赖 effect_json 内容：learnSkillFromManual(playerId, templateId)
   经 skill_manual 表映射；规则只需声明该效果存在。
4. 装备词缀（player_equipment.affix_json）是实例数据非模板配置，不在本阶段范围。
5. FacilityResponse/FacilitiesView 的 effectJson 来自 facility_template（设施效果），
   非 item_template，不在本阶段范围。
6. 前端 effect_json 解析点仅 3 处：itemEffects.ts(ItemDetailModal)、InventoryView.vue
   （效果标签+装备对比）、MarketView.vue（透传）。
7. PlayerService.effectiveStats 是热路径（每次属性计算解析全部已穿戴装备模板），
   切规则表必须带缓存，否则查询放大。
```

## 二、执行批次

```text
批次 1（effect 模块基建）：
  ItemEffectSpec/ItemEffectType 从 inventory.service 包私有提升为 effect.model 公开类型，
    ItemEffectType 增加 BATTLE_SUPPLY（执行侧忽略）。
  新增 EffectPreviewItem(effectType, statKey, targetCode, value, percent, label)：
    替代 effectJson 透传给前端的结构化展示形态。
  新增 ItemEffectExecutionService（带 @Cacheable 按 item code 缓存）：
    usableEffects(item) -> List<ItemEffectSpec>（HEAL_HP/RESTORE_MP percentValue、
      ADD_EXP/REDUCE_PILL_TOXIN valueAmount、CLEAR_PILL_TOXIN/UNLOCK_SKILL 0）
    equipmentEffect(item) -> EquipmentEffect（EQUIPMENT_SLOT targetCode -> slot、
      STAT_BONUS statKey -> hp/mp/attack/defense；无槽位/无属性时抛与旧解析器
      一致的业务异常）
    previewFor(item) / previewByCodes(codes) -> EffectPreviewItem（批量防 N+1）
  ItemEffectTextAssembler 支持 BATTLE_SUPPLY 文案。

批次 2（执行链路切换）：
  InventoryService：useItem(L190)、equipItem(L261)、autoEquip(L487/494)、
    equipmentSellPrice(L574) 切 ItemEffectExecutionService；
  ItemPresentationService.pillToxinPerUse 切 usableEffects；
  PlayerService.instanceEquipmentEffect(L703) 切 equipmentEffect；
  删除 ItemEffectParser、EquipmentEffectParser（EquipmentEffect record 保留）。

批次 3（配置侧停写）：
  SkillManualProvisioningService：ensureManualItem 停写 effect_json，
    新增 ensureEffectRule（scope=SKILL_MANUAL + UNLOCK_SKILL 规则项 upsert）；
    变更时同步失效 itemEffects 缓存。

批次 4（展示与前端）：
  6 个 DTO 的 effectJson -> List<EffectPreviewItem> effectPreview：
    InventoryItemResponse、EquipmentResponse、MarketCatalogItemResponse、
    MerchantOfferResponse、MerchantSellableItemResponse、SectShopItemResponse。
  ItemDetailService/CodexItemService/ItemUsageAggregationService 摘除 legacy fallback；
  删除 LegacyItemEffectAdapter、LegacyItemRelationJsonParser（已无他用）。
  前端：itemEffects.ts 改造为消费 effectPreview（tone 按 effectType 映射保留前端）；
    InventoryView 效果标签与装备对比改读 effectPreview；MarketView 透传改 effectPreview；
    types/api.ts 类型同步。

批次 5（V84 Flyway + 实体清理）：
  回填：battleSupply 字段 -> effect_rule(scope=BATTLE_SUPPLY) +
    effect_rule_item(effect_type=BATTLE_SUPPLY, value_type=CODE, target_code=$.battleSupply)；
    防御性补漏：effect_json 含有效结构但无规则的其余 enabled 物品（按 V72 同构 SQL + NOT EXISTS）。
  删列：item_template.effect_json；实体字段同步删除。
  注意 MySQL 8.4：JSON_TABLE/JSON_UNQUOTE 输出与业务列比较需显式 COLLATE utf8mb4_unicode_ci。

批次 6（验证与文档）：
  mvn test 全绿（受影响测试：ItemEffectParserTest 迁移为执行服务测试、
    InventoryServiceTest/PlayerService 相关、两个 EffectRule 展示测试、
    SkillManualProvisioningServiceTest、ItemPresentationService 相关）；
  npm run build；真实库 V84 + 烟测（用丹药/穿装备看属性/功法书学习/图鉴与背包展示）；
  结果文档 docs/phase-effect-json-execution-migration-result.md；
  roadmap 与 NEXT_SESSION_PROMPT 更新。
```

## 三、明确不做

```text
不迁移 facility_template.effect_json（设施效果，独立小项）。
不迁移 player_equipment.affix_json（实例词缀，非模板配置）。
不改 BattleService 补给执行逻辑（本就不读 effect_json）。
不做秘境步骤结构化 / SKILL_MANUAL 玩家入口（后续独立项）。
数值零变化：执行结果与旧 JSON 解析完全同口径（V72 回填保证一致）。
```

## 四、完成条件

```text
代码与 schema 中不存在 item_template.effect_json / ItemEffectParser /
EquipmentEffectParser / LegacyItemEffectAdapter / LegacyItemRelationJsonParser。
物品使用、装备穿戴/评分/卖价、玩家属性计算全部由 effect_rule 驱动且带缓存。
功法书投放写 effect_rule 不写 effect_json。
V84 在真实 MySQL 8.4 执行成功，effect 覆盖缺口=0（空效果与 battleSupply 均有结论）。
mvn test 全绿、npm run build 通过、默认配置烟测通过。
```
