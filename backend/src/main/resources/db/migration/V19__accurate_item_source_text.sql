UPDATE item_template
SET source_text = CASE code
    WHEN 'LOW_HEAL_PILL' THEN '每日目标、探索事件、副业炼丹、系统商人'
    WHEN 'LOW_QI_PILL' THEN '每日目标、灵圃小境、副业炼丹、宗门商店、系统商人'
    WHEN 'SPIRIT_HERB' THEN '世界采集/探幽、灵田守卫、派遣、宗门任务、秘境、系统商人'
    WHEN 'WOLF_FANG' THEN '灰鬃狼妖、探索事件、系统商人'
    WHEN 'BREAKTHROUGH_PILL' THEN '探索事件：残诀临摹'
    WHEN 'CLEAR_TOXIN_PILL' THEN '每日目标、探索事件、灵圃小境首通、宗门任务/商店、系统商人'
    WHEN 'SMALL_SPIRIT_STONE_POUCH' THEN '探索事件、法宝温养派遣、系统商人'
    WHEN 'BONE_TEMPERING_POWDER' THEN '石皮山豕、探索事件、副业炼丹'
    WHEN 'RUIN_SWORD_FRAGMENT' THEN '世界采集/探幽、遗迹剑影、秘境、宗门任务、派遣'
    WHEN 'MINOR_MERIDIAN_PILL' THEN '副业炼丹、宗门商店、探索事件、系统商人'
    WHEN 'SHADOW_RETREAT_TALISMAN' THEN '制符副业、宗门任务/商店、探索事件'
    WHEN 'BLACK_IRON_ORE' THEN '世界采集/探幽、矿卫掉落、秘境、派遣、宗门任务、系统商人'
    WHEN 'WATER_SPIRIT_SHELL' THEN '世界采集/探幽、水泽精怪、秘境、派遣、宗门任务、系统商人'
    WHEN 'FIRE_BONE_CHIP' THEN '世界采集/探幽、炎骨兽、秘境、派遣、探索事件'
    WHEN 'WARM_JADE_DEW' THEN '副业炼丹、派遣、宗门任务/商店、每日目标、系统商人'
    WHEN 'STONE_VEIN_SAND' THEN '副业炼器、派遣、宗门任务、探索事件、每日目标'
    WHEN 'FIRE_CALM_POWDER' THEN '副业炼丹、焦骨巡卫'
    WHEN 'VEIN_STABILIZING_PILL' THEN '副业炼丹'
    WHEN 'BRINE_SPIRIT_INK' THEN '世界采集/探幽、潮舟劫修、制符副业、派遣、宗门任务/商店'
    WHEN 'IRON_VEIN_CORE' THEN '黑石矿脉事件、脉石潜伏者、派遣、宗门任务/商店'
    WHEN 'TIDEWARD_PILL' THEN '副业炼丹、清溪渡口事件、宗门商店'
    WHEN 'ASH_BONE_DUST' THEN '灰骨猎修/炎荒事件、秘境、派遣、宗门任务/商店'
    WHEN 'SCORCHED_BONE_PLATE' THEN '焦骨巡卫/炎荒事件、秘境、派遣、宗门任务/商店'
    WHEN 'ASH_GUARD_POWDER' THEN '副业炼丹、秘境、每日目标、宗门商店、系统商人'
    WHEN 'ASH_HEART_CINDER' THEN '灰烬熔窟秘境、长期派遣、成就奖励'
    WHEN 'VAULT_STILLNESS_PILL' THEN '副业炼丹、每日目标、成就奖励'
    WHEN 'CORE_SEED_PILL' THEN '副业炼丹'
    WHEN 'CORE_LIGHT_FRAGMENT' THEN '金丹照影台秘境/事件、金影试压、派遣、宗门任务/商店'
    WHEN 'CORE_PRESSURE_PILL' THEN '副业炼丹、金影试压、探索事件、宗门商店'
    WHEN 'LIGHTNING_MARROW' THEN '雷痕焦脊事件、炎骨窟秘境、系统商人'
    WHEN 'PURE_JADE_MARROW' THEN '无垢玉髓矿缝事件、炎骨窟首通、宗门商店、系统商人'
    WHEN 'SPIRIT_SEAL_TALISMAN' THEN '制符副业、宗门商店'
    WHEN 'MYSTIC_ICE_CORE' THEN '寒潭冰核事件、清溪水府首通、系统商人'
    WHEN 'MERIDIAN_GUARD_PILL' THEN '副业炼丹、宗门商店'
    WHEN 'HEAVEN_MARROW_CRYSTAL' THEN '金丹照影台首通、系统商人'
    WHEN 'CREATION_SPIRIT_DEW' THEN '造化灵液浅池事件、金丹照影台秘境、宗门商店'
    WHEN 'CHAOS_SOURCE_CORE' THEN '金丹照影台首通、系统商人'
    WHEN 'FIVE_ELEMENT_ORIGIN' THEN '五行本源裂隙事件、金丹照影台秘境、宗门商店、系统商人'
    WHEN 'IRONWOOD_SWORD' THEN '灰鬃狼妖、每日目标、宗门商店'
    WHEN 'SPIRIT_VINE_ROBE' THEN '守药灵傀'
    WHEN 'MIST_JADE_CHARM' THEN '散修劫客、探索事件'
    WHEN 'STONE_SKIN_BOOTS' THEN '石皮山豕'
    WHEN 'RUIN_EDGE_SWORD' THEN '遗迹剑影、探索事件'
    WHEN 'STREAM_CLOUD_BOOTS' THEN '水泽精怪、清溪水府首通、宗门商店'
    WHEN 'BLACK_IRON_AXE' THEN '矿卫掉落、副业炼器、灵矿心窟首通、宗门商店'
    WHEN 'FLAME_BONE_ARMOR' THEN '炎骨兽、副业炼器、炎骨窟首通、探索事件'
    WHEN 'STREAM_JADE_CHARM' THEN '制符副业、宗门商店'
    WHEN 'VEIN_GUARD_BRACER' THEN '脉石潜伏者、副业炼器、宗门商店'
    WHEN 'EMBER_EDGE_RING' THEN '灰骨猎修、副业制符、灰烬熔窟首通、宗门商店'
    WHEN 'CHARRED_BONE_ARMGUARD' THEN '焦骨巡卫、副业炼器、灰烬熔窟首通、探索事件、宗门商店'
    WHEN 'ASH_RESONANCE_BELL' THEN '副业炼器'
    WHEN 'CORE_LIGHT_CHARM' THEN '金丹照影台首通'
    WHEN 'CORE_LIGHT_SWORD' THEN '副业炼器'
    WHEN 'CORE_PATTERN_TALISMAN' THEN '副业制符、金影试压、派遣/每日目标、宗门商店'
    WHEN 'CORE_PATTERN_SETTLED_CHARM' THEN '副业制符'
    WHEN 'MINE_SWORD_BLANK_EDGE' THEN '副业炼器'
    WHEN 'MINE_SWORD_DOSSIER_SIGIL' THEN '副业炼器'
    WHEN 'MINE_SWORD_SIGIL_ANCHOR' THEN '副业炼器、回印定槽派遣'
    ELSE source_text
END
WHERE code IN (
    'LOW_HEAL_PILL',
    'LOW_QI_PILL',
    'SPIRIT_HERB',
    'WOLF_FANG',
    'BREAKTHROUGH_PILL',
    'CLEAR_TOXIN_PILL',
    'SMALL_SPIRIT_STONE_POUCH',
    'BONE_TEMPERING_POWDER',
    'RUIN_SWORD_FRAGMENT',
    'MINOR_MERIDIAN_PILL',
    'SHADOW_RETREAT_TALISMAN',
    'BLACK_IRON_ORE',
    'WATER_SPIRIT_SHELL',
    'FIRE_BONE_CHIP',
    'WARM_JADE_DEW',
    'STONE_VEIN_SAND',
    'FIRE_CALM_POWDER',
    'VEIN_STABILIZING_PILL',
    'BRINE_SPIRIT_INK',
    'IRON_VEIN_CORE',
    'TIDEWARD_PILL',
    'ASH_BONE_DUST',
    'SCORCHED_BONE_PLATE',
    'ASH_GUARD_POWDER',
    'ASH_HEART_CINDER',
    'VAULT_STILLNESS_PILL',
    'CORE_SEED_PILL',
    'CORE_LIGHT_FRAGMENT',
    'CORE_PRESSURE_PILL',
    'LIGHTNING_MARROW',
    'PURE_JADE_MARROW',
    'SPIRIT_SEAL_TALISMAN',
    'MYSTIC_ICE_CORE',
    'MERIDIAN_GUARD_PILL',
    'HEAVEN_MARROW_CRYSTAL',
    'CREATION_SPIRIT_DEW',
    'CHAOS_SOURCE_CORE',
    'FIVE_ELEMENT_ORIGIN',
    'IRONWOOD_SWORD',
    'SPIRIT_VINE_ROBE',
    'MIST_JADE_CHARM',
    'STONE_SKIN_BOOTS',
    'RUIN_EDGE_SWORD',
    'STREAM_CLOUD_BOOTS',
    'BLACK_IRON_AXE',
    'FLAME_BONE_ARMOR',
    'STREAM_JADE_CHARM',
    'VEIN_GUARD_BRACER',
    'EMBER_EDGE_RING',
    'CHARRED_BONE_ARMGUARD',
    'ASH_RESONANCE_BELL',
    'CORE_LIGHT_CHARM',
    'CORE_LIGHT_SWORD',
    'CORE_PATTERN_TALISMAN',
    'CORE_PATTERN_SETTLED_CHARM',
    'MINE_SWORD_BLANK_EDGE',
    'MINE_SWORD_DOSSIER_SIGIL',
    'MINE_SWORD_SIGIL_ANCHOR'
);
