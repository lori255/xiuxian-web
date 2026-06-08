-- 物品/称号来源改为运行时动态计算（ItemCatalogSourceService / 成就反查），
-- source_text 静态字段不再被任何业务读取，删除以消除"写死的冗余来源描述"。
-- 之前 V19__accurate_item_source_text 等"修正来源描述"的迁移即此字段维护成本的体现。

ALTER TABLE item_template DROP COLUMN source_text;
ALTER TABLE title_template DROP COLUMN source_text;
