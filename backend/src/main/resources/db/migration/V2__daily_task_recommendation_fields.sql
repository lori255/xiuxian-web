SET @schema_name = DATABASE();

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE daily_task_template ADD COLUMN recommendation_title VARCHAR(64) NOT NULL DEFAULT '''' AFTER reward_json',
        'SET @noop = 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'daily_task_template'
      AND COLUMN_NAME = 'recommendation_title'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE daily_task_template ADD COLUMN route_target VARCHAR(255) NOT NULL DEFAULT '''' AFTER recommendation_title',
        'SET @noop = 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'daily_task_template'
      AND COLUMN_NAME = 'route_target'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE daily_task_template ADD COLUMN short_desc VARCHAR(512) NOT NULL DEFAULT '''' AFTER route_target',
        'SET @noop = 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'daily_task_template'
      AND COLUMN_NAME = 'short_desc'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE daily_task_template
SET recommendation_title = CASE code
    WHEN 'DAILY_MARKET_PATTERN_LEDGER' THEN '追踪青云墨账'
    WHEN 'DAILY_MARKET_PATTERN_LEDGER_REVIEW' THEN '复核青云墨账'
    WHEN 'DAILY_FERRY_TIDEWARD_STOCK' THEN '备好避潮丹'
    WHEN 'DAILY_MINE_BRACER_CACHE' THEN '整理护脉残匣'
    WHEN 'DAILY_MINE_SWORD_BLANK' THEN '撬取剑坯锋意'
    WHEN 'DAILY_MINE_SWORD_SIGIL_RETURN_SLOT' THEN '复测矿槽回印'
    WHEN 'DAILY_WASTE_BONE_CACHE' THEN '破开焦骨藏匣'
    WHEN 'DAILY_CORE_LIGHT_CLUE' THEN '追索丹光线索'
    WHEN 'DAILY_RUINS_CORE_LIGHT_FILAMENT' THEN '收拢丹光细缕'
    WHEN 'DAILY_RUINS_DAIS_SWORD_MARK' THEN '追摹台边剑痕'
    WHEN 'DAILY_ASH_BELL_TUNING' THEN '安排灰响调炉'
    WHEN 'DAILY_ASH_HEARTH_STILLNESS' THEN '安排熔窟定息'
    WHEN 'DAILY_MINE_SWORD_BLANK_TEMPERING' THEN '安排剑坯温养'
    WHEN 'DAILY_MINE_SWORD_TRIAL_REFORGE' THEN '安排试剑回炉'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_PROOFING' THEN '安排卷宗校样'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW' THEN '安排剑印复校'
    WHEN 'DAILY_MINE_SWORD_SIGIL_ANCHOR' THEN '安排回印定槽'
    WHEN 'DAILY_CORE_LIGHT_TEMPERING' THEN '安排照影温养'
    WHEN 'DAILY_CORE_LIGHT_EDGE_TUNING' THEN '安排丹光试锋'
    WHEN 'DAILY_CORE_PATTERN_TUNING' THEN '安排回廊调纹'
    WHEN 'DAILY_CORE_PATTERN_CHARM_TEMPERING' THEN '安排定佩温养'
    WHEN 'DAILY_CORE_PATTERN_CHARM_PATROL' THEN '安排定佩巡纹'
    WHEN 'DAILY_SECT_MINE_SWORD_BLANK' THEN '校验矿槽剑坯'
    WHEN 'DAILY_SECT_MINE_SWORD_TRIAL_REVIEW' THEN '复核矿槽试剑'
    WHEN 'DAILY_SECT_MINE_SWORD_DOSSIER_COPY' THEN '抄录试剑卷宗'
    WHEN 'DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE' THEN '登记回印样本'
    WHEN 'DAILY_MINE_SWORD_TRIAL_SHADE' THEN '试剑矿槽残影'
    WHEN 'DAILY_CORE_SEED_PILL' THEN '炼制凝丹引'
    WHEN 'DAILY_CORE_PRESSURE_PILL' THEN '炼制丹压丸'
    WHEN 'DAILY_CORE_LIGHT_SWORD' THEN '锻造丹光小剑'
    WHEN 'DAILY_MINE_SWORD_BLANK_EDGE' THEN '锻造矿槽温锋剑'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_SIGIL' THEN '锻造试剑校样剑印'
    WHEN 'DAILY_CORE_PATTERN_TALISMAN' THEN '绘制丹纹护符'
    WHEN 'DAILY_CORE_PATTERN_SETTLED_CHARM' THEN '重调丹纹定佩'
    ELSE recommendation_title
END,
route_target = CASE code
    WHEN 'DAILY_MARKET_PATTERN_LEDGER' THEN '/explore?chainCode=MARKET_PATTERN_LEDGER'
    WHEN 'DAILY_MARKET_PATTERN_LEDGER_REVIEW' THEN '/explore?event=MARKET_PATTERN_LEDGER_REVIEW'
    WHEN 'DAILY_FERRY_TIDEWARD_STOCK' THEN '/explore?event=FERRY_TIDEWARD_STOCK'
    WHEN 'DAILY_MINE_BRACER_CACHE' THEN '/explore?event=MINE_BRACER_CACHE'
    WHEN 'DAILY_MINE_SWORD_BLANK' THEN '/explore?event=MINE_SWORD_BLANK_SLOT'
    WHEN 'DAILY_MINE_SWORD_SIGIL_RETURN_SLOT' THEN '/explore?event=MINE_SWORD_SIGIL_RETURN_SLOT'
    WHEN 'DAILY_WASTE_BONE_CACHE' THEN '/explore?event=WASTE_BONE_CACHE'
    WHEN 'DAILY_CORE_LIGHT_CLUE' THEN '/explore?chainCode=CORE_LIGHT_CLUE'
    WHEN 'DAILY_RUINS_CORE_LIGHT_FILAMENT' THEN '/explore?event=RUINS_CORE_LIGHT_FILAMENT'
    WHEN 'DAILY_RUINS_DAIS_SWORD_MARK' THEN '/explore?event=RUINS_DAIS_SWORD_MARK'
    WHEN 'DAILY_ASH_BELL_TUNING' THEN '/long-tasks'
    WHEN 'DAILY_ASH_HEARTH_STILLNESS' THEN '/long-tasks'
    WHEN 'DAILY_MINE_SWORD_BLANK_TEMPERING' THEN '/long-tasks'
    WHEN 'DAILY_MINE_SWORD_TRIAL_REFORGE' THEN '/long-tasks'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_PROOFING' THEN '/long-tasks'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW' THEN '/long-tasks'
    WHEN 'DAILY_MINE_SWORD_SIGIL_ANCHOR' THEN '/long-tasks'
    WHEN 'DAILY_CORE_LIGHT_TEMPERING' THEN '/long-tasks'
    WHEN 'DAILY_CORE_LIGHT_EDGE_TUNING' THEN '/long-tasks'
    WHEN 'DAILY_CORE_PATTERN_TUNING' THEN '/long-tasks'
    WHEN 'DAILY_CORE_PATTERN_CHARM_TEMPERING' THEN '/long-tasks'
    WHEN 'DAILY_CORE_PATTERN_CHARM_PATROL' THEN '/long-tasks'
    WHEN 'DAILY_SECT_MINE_SWORD_BLANK' THEN '/sect'
    WHEN 'DAILY_SECT_MINE_SWORD_TRIAL_REVIEW' THEN '/sect'
    WHEN 'DAILY_SECT_MINE_SWORD_DOSSIER_COPY' THEN '/sect'
    WHEN 'DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE' THEN '/sect'
    WHEN 'DAILY_MINE_SWORD_TRIAL_SHADE' THEN '/battle?npc=3015&sourceType=DAILY_TASK&sourceName=%E7%9F%BF%E6%A7%BD%E8%AF%95%E5%89%91'
    WHEN 'DAILY_CORE_SEED_PILL' THEN '/professions'
    WHEN 'DAILY_CORE_PRESSURE_PILL' THEN '/professions'
    WHEN 'DAILY_CORE_LIGHT_SWORD' THEN '/professions'
    WHEN 'DAILY_MINE_SWORD_BLANK_EDGE' THEN '/professions'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_SIGIL' THEN '/professions'
    WHEN 'DAILY_CORE_PATTERN_TALISMAN' THEN '/professions'
    WHEN 'DAILY_CORE_PATTERN_SETTLED_CHARM' THEN '/professions'
    ELSE route_target
END,
short_desc = CASE code
    WHEN 'DAILY_MARKET_PATTERN_LEDGER' THEN '今日目标需要完成青云墨账，去青云坊核对丹纹墨价，把潮墨价目、残拓和墨样归入坊市小册。'
    WHEN 'DAILY_MARKET_PATTERN_LEDGER_REVIEW' THEN '今日目标需要完成墨账复核，去青云坊按新归档的丹纹墨账取一份潮墨样本，接回坊市与制符循环。'
    WHEN 'DAILY_FERRY_TIDEWARD_STOCK' THEN '今日目标需要完成避潮备药，去清溪渡口按潮位价购入一枚避潮丹，把水路补给接回炼丹和探索循环。'
    WHEN 'DAILY_MINE_BRACER_CACHE' THEN '今日目标需要处理护脉残匣，去黑石矿脉撬取铁脉心，补上护脉腕甲与矿脉炼器材料循环。'
    WHEN 'DAILY_MINE_SWORD_BLANK' THEN '今日目标需要处理剑坯矿槽，去黑石矿脉撬出锋意碎片，把黑铁矿气与遗迹剑片接回丹光小剑前置循环。'
    WHEN 'DAILY_MINE_SWORD_SIGIL_RETURN_SLOT' THEN '今日目标需要完成矿槽回印复测，佩印复校后回黑石矿脉沉定剑印回痕，把旧槽样本接回宗门登记与定槽派遣。'
    WHEN 'DAILY_WASTE_BONE_CACHE' THEN '今日目标需要处理焦骨藏匣，去炎荒外缘破开旧匣取焦骨板，再把灰骨粉接回筑基火行炼制循环。'
    WHEN 'DAILY_CORE_LIGHT_CLUE' THEN '今日目标需要完成丹光照影线索，去断碑遗迹追索丹纹初照、试压石阶和照影台门的金丹线索。'
    WHEN 'DAILY_RUINS_CORE_LIGHT_FILAMENT' THEN '今日目标需要在断碑遗迹收拢丹光细缕，稳住金丹气机后带回丹光碎片，接上照影台材料循环。'
    WHEN 'DAILY_RUINS_DAIS_SWORD_MARK' THEN '今日目标需要循剑痕引光，去断碑遗迹追摹台边剑痕，把遗迹剑片与丹光炼器路线接回丹光小剑。'
    WHEN 'DAILY_ASH_BELL_TUNING' THEN '今日目标需要完成灰响调炉，去炼器台温养灰响铃余韵，把炉心灰晶与焦骨板接回筑基符器循环。'
    WHEN 'DAILY_ASH_HEARTH_STILLNESS' THEN '今日目标需要完成熔窟定息，去洞府稳住炉心灰晶与火息，把补给炼制和洞府调息接回筑基中段循环。'
    WHEN 'DAILY_MINE_SWORD_BLANK_TEMPERING' THEN '今日目标需要完成剑坯温养，去炼器台把黑石矿脉带回的剑坯锋意温稳，为后续丹光小剑准备遗迹剑片。'
    WHEN 'DAILY_MINE_SWORD_TRIAL_REFORGE' THEN '今日目标需要完成试剑回炉，去炼器台复核矿槽试剑影留下的剑痕，把黑铁矿气和遗迹剑片循环接稳。'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_PROOFING' THEN '今日目标需要完成试剑卷宗校样，去炼器台复核宗门抄录的黑铁矿账和遗迹剑片残注，把卷宗样本整理成可重复校验的筑基材料循环。'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW' THEN '今日目标需要完成试剑剑印复校，去炼器台把佩印后的黑铁矿账、咸灵墨痕和剑印余意重新对齐。'
    WHEN 'DAILY_MINE_SWORD_SIGIL_ANCHOR' THEN '今日目标需要完成回印定槽，去炼器台把矿槽回印样本、咸灵墨和遗迹剑片压成可佩戴的筑基定槽钉。'
    WHEN 'DAILY_CORE_LIGHT_TEMPERING' THEN '今日目标需要完成金丹照影温养，去洞府收束初成金丹的外放灵压，把熔窟定息丹和丹光碎片循环接稳。'
    WHEN 'DAILY_CORE_LIGHT_EDGE_TUNING' THEN '今日目标需要完成丹光试锋，去炼器台温养丹光小剑，把遗迹剑片与丹光碎片接回金丹初期炼器循环。'
    WHEN 'DAILY_CORE_PATTERN_TUNING' THEN '今日目标需要完成回廊调纹，先去炼器台把丹纹回廊余痕调成可重复派遣的稳纹路线。'
    WHEN 'DAILY_CORE_PATTERN_CHARM_TEMPERING' THEN '今日目标需要完成定佩温养，去炼器台把丹纹定佩、潮灵墨和丹光碎片接成稳定的金丹期护身循环。'
    WHEN 'DAILY_CORE_PATTERN_CHARM_PATROL' THEN '今日目标需要完成定佩巡纹，去炼器台复核丹纹定佩的回压痕路，维持潮灵墨与丹光碎片的后续循环。'
    WHEN 'DAILY_SECT_MINE_SWORD_BLANK' THEN '今日目标需要完成矿槽剑坯宗门校验，去宗门领取校验差事，把剑坯样本接回宗门贡献与丹光小剑前置循环。'
    WHEN 'DAILY_SECT_MINE_SWORD_TRIAL_REVIEW' THEN '今日目标需要完成矿槽试剑宗门复核，去宗门提交试剑回炉记录，把温锋剑的筑基试剑结果归档。'
    WHEN 'DAILY_SECT_MINE_SWORD_DOSSIER_COPY' THEN '今日目标需要完成试剑卷宗抄录，去宗门把矿槽试剑卷宗备份成册，接稳黑铁矿和遗迹剑片的后续材料循环。'
    WHEN 'DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE' THEN '今日目标需要完成回印样本登记，去宗门把矿槽回印旧路写入卷宗，给后续回印定槽派遣留下样本。'
    WHEN 'DAILY_MINE_SWORD_TRIAL_SHADE' THEN '今日目标需要击破矿槽试剑影，去斗法页挑战黑石矿脉旧剑槽残影，把温锋初淬后的筑基战力校验完。'
    WHEN 'DAILY_CORE_SEED_PILL' THEN '今日目标需要炼制凝丹引，先确认炉心灰晶、熔窟定息丹和遗迹剑片是否齐备。'
    WHEN 'DAILY_CORE_PRESSURE_PILL' THEN '今日目标需要炼制丹压丸，先确认丹光碎片、熔窟定息丹和咸灵墨是否齐备。'
    WHEN 'DAILY_CORE_LIGHT_SWORD' THEN '今日目标需要锻造丹光小剑，先确认丹光碎片、遗迹剑片和炉心灰晶是否齐备。'
    WHEN 'DAILY_MINE_SWORD_BLANK_EDGE' THEN '今日目标需要锻造矿槽温锋剑，先确认遗迹剑片、黑铁矿和铁脉心是否齐备，把剑坯温养接成筑基过渡武器。'
    WHEN 'DAILY_MINE_SWORD_DOSSIER_SIGIL' THEN '今日目标需要锻造试剑校样剑印，先确认黑铁矿、遗迹剑片和咸灵墨是否齐备，把卷宗校样接成筑基护符循环。'
    WHEN 'DAILY_CORE_PATTERN_TALISMAN' THEN '今日目标需要绘制丹纹护符，先确认丹光碎片、咸灵墨和灰响铃是否齐备。'
    WHEN 'DAILY_CORE_PATTERN_SETTLED_CHARM' THEN '今日目标需要重调丹纹定佩，先确认丹纹护符、丹光碎片和潮灵墨是否齐备。'
    ELSE short_desc
END
WHERE code IN (
    'DAILY_MARKET_PATTERN_LEDGER',
    'DAILY_MARKET_PATTERN_LEDGER_REVIEW',
    'DAILY_FERRY_TIDEWARD_STOCK',
    'DAILY_MINE_BRACER_CACHE',
    'DAILY_MINE_SWORD_BLANK',
    'DAILY_MINE_SWORD_SIGIL_RETURN_SLOT',
    'DAILY_WASTE_BONE_CACHE',
    'DAILY_CORE_LIGHT_CLUE',
    'DAILY_RUINS_CORE_LIGHT_FILAMENT',
    'DAILY_RUINS_DAIS_SWORD_MARK',
    'DAILY_ASH_BELL_TUNING',
    'DAILY_ASH_HEARTH_STILLNESS',
    'DAILY_MINE_SWORD_BLANK_TEMPERING',
    'DAILY_MINE_SWORD_TRIAL_REFORGE',
    'DAILY_MINE_SWORD_DOSSIER_PROOFING',
    'DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW',
    'DAILY_MINE_SWORD_SIGIL_ANCHOR',
    'DAILY_CORE_LIGHT_TEMPERING',
    'DAILY_CORE_LIGHT_EDGE_TUNING',
    'DAILY_CORE_PATTERN_TUNING',
    'DAILY_CORE_PATTERN_CHARM_TEMPERING',
    'DAILY_CORE_PATTERN_CHARM_PATROL',
    'DAILY_SECT_MINE_SWORD_BLANK',
    'DAILY_SECT_MINE_SWORD_TRIAL_REVIEW',
    'DAILY_SECT_MINE_SWORD_DOSSIER_COPY',
    'DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE',
    'DAILY_MINE_SWORD_TRIAL_SHADE',
    'DAILY_CORE_SEED_PILL',
    'DAILY_CORE_PRESSURE_PILL',
    'DAILY_CORE_LIGHT_SWORD',
    'DAILY_MINE_SWORD_BLANK_EDGE',
    'DAILY_MINE_SWORD_DOSSIER_SIGIL',
    'DAILY_CORE_PATTERN_TALISMAN',
    'DAILY_CORE_PATTERN_SETTLED_CHARM'
);
