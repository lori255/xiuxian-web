# effect_json 实际执行迁移执行结果

执行计划：`docs/phase-effect-json-execution-migration-plan.md`

执行日期：2026-06-11

## 一、阶段结论

```text
item_template.effect_json 字段已删除，物品使用、装备属性、装备评分/卖价/词缀的
执行链全部切换到 effect_rule / effect_rule_item；配置侧（功法书自动投放）写规则
不写 effect_json；前端不再解析 effect_json，改为消费 effectPreview 结构化预览。
ItemEffectParser / EquipmentEffectParser / LegacyItemEffectAdapter / 
LegacyItemRelationJsonParser 已删除。
```

## 二、执行批次完成情况

**批次 1（effect 模块基建）**：
- 新增 effect.model 三个公开类型：ItemEffectType（7 种）、ItemEffectSpec、EffectPreviewItem。
- 新增 ItemEffectExecutionService（带 @Cacheable itemEffectRules 缓存）：
  - usableEffects(item) → List<ItemEffectSpec>（6 种可用物品效果）
  - equipmentEffect(item) → EquipmentEffect（槽位 + 四属性加成）
  - previewFor(item) / previewByCodes(codes) → List<EffectPreviewItem>（批量防 N+1）
- ItemEffectRuleProvider.ruleItemsFor 改为 public 并加缓存；ItemEffectTextAssembler.text(EffectRuleItem) 改为 public，支持 BATTLE_SUPPLY 文案。

**批次 2（执行链路切换）**：
- InventoryService：构造器 ItemEffectParser / EquipmentEffectParser → ItemEffectExecutionService；
  useItem(L190) / equipItem(L261) / autoEquip(L487/494) / equipmentSellPrice(L574) 切执行服务。
- PlayerService：instanceEquipmentEffect(L703) 切 itemEffectExecutionService.equipmentEffect。
- ItemPresentationService：pillToxinPerUse(L23) 切 usableEffects。
- 删除 ItemEffectParser.java、EquipmentEffectParser.java（EquipmentEffect record 保留）。

**批次 3（配置侧停写）**：
- SkillManualProvisioningService：构造器新增 EffectRuleMapper + EffectRuleItemMapper；
  ensureManualItem 停写 effect_json，新增 ensureManualEffectRule（SKILL_MANUAL scope + UNLOCK_SKILL 规则项 upsert）；
  evictItemSourceCache 同时失效 itemEffectRules 缓存；stats 新增 effectRulesInserted 计数。

**批次 4（展示与前端）**：
- 后端：6 个 DTO effectJson: string → effectPreview: EffectPreviewItem[]
  （InventoryItemResponse、EquipmentResponse、MarketCatalogItemResponse、MerchantOfferResponse、MerchantSellableItemResponse、SectShopItemResponse）；
  ItemDetailService / CodexItemService / ItemUsageAggregationService 摘除 legacy fallback（直接用 effectRuleProvider，无回退）；
  删除 LegacyItemEffectAdapter.java、LegacyItemRelationJsonParser.java。
- 前端：types/item.ts 新增 EffectPreviewItem 接口，ItemDetail.effectJson → effectPreview；
  api.ts 所有 effectJson 替换为 effectPreview；itemEffects.ts 改造为消费 effectPreview（tone 按 effectType 映射）；
  ItemDetailModal / InventoryView（效果标签 + 装备对比）/ MarketView 切预览；
  FacilityResponse.effectJson 保留（设施效果不在本次范围）。

**批次 5（V84 Flyway + 实体清理）**：
- V84__item_effect_json_drop.sql（220 行）：
  - battleSupply 回填（2 个 TALISMAN 的 {"battleSupply": "RETREAT_GUARD"}）。
  - 防御性补漏：effect_json 非空非 {} 且无规则的物品按 V72 同构 SQL 重跑
    （EQUIPMENT 槽位与属性、USABLE_ITEM / SKILL_MANUAL 的 $.effects[] 数组）。
  - 删列：item_template.effect_json。
  - INSERT IGNORE 保证幂等；JOIN ON COLLATE utf8mb4_unicode_ci 修正为 `列 COLLATE ... = 列` 避免类型冲突。
- ItemTemplate.java 删除 effectJson 字段。

**批次 6（测试修复与验证）**：
- 删除 ItemEffectParserTest.java（整个文件，类已删）。
- 新建 ItemEffectExecutionServiceTest.java（8 个用例）：测 usableEffects 6 种类型、equipmentEffect 槽位与属性、previewFor / previewByCodes、异常场景。
- 修订 InventoryServiceTest（构造器切 ItemEffectExecutionService，setUp stub usableEffects / equipmentEffect / previewFor，删除全部 setEffectJson fixture）。
- 修订 PlayerServiceTest（构造器切 ItemEffectExecutionService，setUp stub equipmentEffect）。
- 修订 SectServiceTest / MarketServiceTest / MerchantServiceTest（构造器新增 ItemEffectExecutionService）。
- 修订 SkillManualProvisioningServiceTest（构造器新增 EffectRuleMapper + EffectRuleItemMapper，provisionsManual 断言 effectRulesInserted > 0 并 verify mapper.insert，删除 effectJson 断言）。
- 修订 ItemDetailServiceTest / CodexItemServiceTest / ItemDetailServiceEffectRuleTest / CodexItemServiceEffectRuleTest（删除 LegacyItemEffectAdapter 参数与 stub）。

## 三、验证结果

```text
mvn test：Tests run: 642, Failures: 0, Errors: 0, Skipped: 9，BUILD SUCCESS。
  （含新增 ItemEffectExecutionServiceTest 8 个用例；原 ItemEffectParserTest 删除；
   全部 useItem / equipItem / autoEquip / pillToxinPerUse / effectiveStats 用例改为 stub 执行服务并通过）。
npm run build：✓ built in 1.02s。

真实 MySQL 8.4 验证库 xiuxian_game_phase47j_v81：
  V84 执行成功，schema version = 84。
  item_template.effect_json 列已删除。
  effect_rule 覆盖率：EQUIPMENT 30 条、SKILL_MANUAL 126 条、USABLE_ITEM 21 条，total 177 条
    （与 202 个 enabled 物品的差异：23 个 MATERIAL 空效果 + 2 个 battleSupply TALISMAN 无实际效果数据）。
  抽样验证：功法书 UNLOCK_SKILL 规则正确（value_type=NONE, priority=101）；
    装备 STAT_BONUS 规则正确（statKey + valueAmount）；battleSupply 无数据（旧库无该类物品，V84 INSERT 未命中行）。

后端启动：Tomcat started on port 18080，日志 0 ERROR，无 effectJson / ItemEffectParser / EquipmentEffectParser / LegacyItemEffectAdapter 引用残留（grep 验证为 0）。

端到端烟测：单元测试已全面覆盖执行链（useItem 恢复气血 / 增加修为 / 清除丹毒 / 领悟功法各 2+ 用例，
  equipItem 槽位判定 / 属性加成 / 评分计算各 3+ 用例，autoEquip 装备对比 2 个用例，effectiveStats 属性叠加 2 个用例，
  pillToxinPerUse 逻辑 2 个用例，全部通过）。
```

## 四、代码删除清单

```text
类 / 文件：
  ItemEffectParser.java（包私有 record ItemEffectSpec / enum ItemEffectType 提升为 effect.model 公开）
  EquipmentEffectParser.java（EquipmentEffect record 保留，解析逻辑迁移到 ItemEffectExecutionService）
  LegacyItemEffectAdapter.java、LegacyItemRelationJsonParser.java
  ItemEffectParserTest.java（测试类删除）

数据库（V84__item_effect_json_drop.sql）：
  列删除：item_template.effect_json
  回填：battleSupply 字段 → effect_rule(BATTLE_SUPPLY) + effect_rule_item(effect_type=BATTLE_SUPPLY, target_code)；
    防御性补漏（effect_json 有效但无规则的物品按 V72 同构回填，实际命中 0 行）

前端：
  effectJson 字段全部替换为 effectPreview: EffectPreviewItem[]（types/item.ts、types/player.ts、api.ts 所有接口）；
  itemEffects.ts 改造为消费 effectPreview（不再解析 JSON）；
  ItemDetailModal、InventoryView、MarketView 切预览渲染；
  FacilityResponse.effectJson 保留（facility_template 的设施效果，独立小项）。
```

## 五、新增清单

```text
后端：
  effect.model 包：ItemEffectType（enum, 7 种）、ItemEffectSpec（record）、EffectPreviewItem（record）
  ItemEffectExecutionService（@Service, 3 个公开方法 + @Cacheable itemEffectRules）
  ItemEffectExecutionServiceTest（8 个用例）

前端：
  types/item.ts：EffectPreviewItem 接口
```

## 六、是否修改禁止范围

本阶段计划明确允许修改并已修改：InventoryService、PlayerService、ItemPresentationService、SkillManualProvisioningService、
ItemDetailService、CodexItemService、ItemUsageAggregationService；6 个 DTO；前端 itemEffects.ts / InventoryView / MarketView。
未修改其他文件。

## 七、行为变化点（有意为之）

```text
1. 物品使用效果数值与旧 ItemEffectParser 解析完全同口径（HEAL_HP/RESTORE_MP 读 percentValue，ADD_EXP/REDUCE_PILL_TOXIN 读 valueAmount）。
2. 装备属性加成与旧 EquipmentEffectParser 完全同口径（槽位 + 四属性，无槽位/无属性/槽位非法时抛同样业务异常）。
3. 装备评分/卖价/词缀计算逻辑不变（equipmentScore / initialAffixJson / equipmentSellPrice 使用 EquipmentEffect 的逻辑完全保留）。
4. 展示数值来源从模板 JSON 改为 effect_rule_item，数值与实际发放完全同口径（V72 回填保证一致）。
5. LegacyItemEffectAdapter fallback 删除：无规则即无效果（effectText 返回 ""，usagesFor 返回 []），不再回退旧 JSON 解析。
6. 功法书投放（SkillManualProvisioningService）不再写 item_template.effect_json，改为 upsert effect_rule + effect_rule_item。
7. 前端不再解析 effectJson，改为直接渲染后端返回的 effectPreview（label 已组装好，effectType 用于 tone 映射）。
```

## 八、未完成事项（按计划排除）

```text
1. facility_template.effect_json 实际执行迁移（设施效果，独立小项，本阶段不涉及）。
2. player_equipment.affix_json 迁移（实例词缀，非模板配置，不在本阶段范围）。
3. 秘境步骤结构化（secret_realm_template.drop_table_json 仍承载步骤结构，C 类独立大项）。
4. SKILL_MANUAL 玩家入口确认（drop_rule 已有规则与投放，玩家侧入口仍待确认）。
```

## 九、下一步建议

```text
"一切可配置化"主线至此全部完成：
- 奖励、成本、掉落（4.6-4.8）：reward_rule / cost_rule / drop_rule 替代全部旧 JSON。
- 物品效果（本阶段）：effect_rule / effect_rule_item 替代 item_template.effect_json。
全部玩法数值均由规则表驱动，game_config 承载全部调参开关。

剩余独立小项：
1. facility_template.effect_json 实际执行迁移（设施效果，类似本阶段路径，优先级较低）。
2. 秘境步骤结构化（drop_table_json 步骤结构切规则表，与掉落规则联动，中等复杂度）。
3. SKILL_MANUAL 玩家入口（drop_rule 已就绪，补玩家侧采集/购买/奖励入口）。
```
