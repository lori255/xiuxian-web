type OptionalCode = string | null | undefined

let runtimeCodeLabels: Record<string, string> = {}

export const setRuntimeCodeLabels = (labels: Record<string, string> | null | undefined) => {
  runtimeCodeLabels = labels || {}
}

const realmLabels: Record<string, string> = {
  QI_REFINING: '练气',
  FOUNDATION: '筑基',
  GOLDEN_CORE: '金丹',
  NASCHANT_SOUL: '元婴'
}

const spiritRootLabels: Record<string, string> = {
  FIVE_ELEMENTS: '五行杂灵根',
  MIXED: '四属性灵根',
  WOOD: '木灵根',
  FIRE: '火灵根',
  THUNDER: '雷灵根',
  METAL: '金灵根',
  WATER: '水灵根',
  EARTH: '土灵根',
  WIND: '风灵根',
  ICE: '冰灵根',
  HEAVENLY: '天灵根',
  CHAOS: '混沌灵根'
}

const rarityLabels: Record<string, string> = {
  COMMON: '凡品',
  UNCOMMON: '良品',
  RARE: '上品',
  EPIC: '极品',
  LEGENDARY: '传说'
}

const itemTypeLabels: Record<string, string> = {
  PILL: '丹药',
  MATERIAL: '材料',
  EQUIPMENT: '装备',
  TALISMAN: '符箓',
  SKILL_MANUAL: '功法书',
  CURRENCY: '货币',
  RESOURCE: '资源',
  TREASURE: '奇珍',
  UNKNOWN: '未知物品'
}

const elementLabels: Record<string, string> = {
  METAL: '金',
  WOOD: '木',
  WATER: '水',
  FIRE: '火',
  EARTH: '土',
  THUNDER: '雷',
  WIND: '风',
  ICE: '冰',
  BEAST: '兽',
  MIXED: '混元'
}

const skillPathLabels: Record<string, string> = {
  COMBAT: '斗法',
  HEAL: '疗愈',
  DEFENSE: '护身',
  TUNA: '吐纳',
  BODY: '炼体',
  MIND: '守心',
  MIXED: '混元',
  BEAST: '妖术'
}

const skillTypeLabels: Record<string, string> = {
  ATTACK: '主动攻击',
  SUPPORT: '主动疗愈',
  DEFENSE: '主动防御',
  CONTROL: '控制',
  PASSIVE: '被动'
}

const taskTypeLabels: Record<string, string> = {
  EXPLORE: '探索',
  BATTLE: '战斗',
  USE_PILL: '服丹',
  LEARN_SKILL: '功法',
  BREAKTHROUGH: '突破',
  EQUIP_ITEM: '装备',
  UPGRADE_EQUIPMENT: '淬器',
  SECT_CONTRIBUTION: '宗门贡献',
  HIDDEN: '奇遇',
  SECRET_REALM: '秘境',
  RARE_DROP: '奇珍',
  CULTIVATION: '闭关',
  FIELD: '灵田',
  ARTIFACT: '法宝',
  SECT: '宗门',
  VISITOR: '访客',
  SUPPORT: '支援',
  PATROL: '巡守',
  DONATE: '供奉',
  REWARD: '奖励',
  ITEM_USE: '服丹',
  ACTION: '行为'
}

const statusLabels: Record<string, string> = {
  ACTIVE: '进行中',
  FINISHED: '已结束',
  COMPLETED: '已完成',
  EXPIRED: '已过期',
  RUNNING: '进行中',
  READY: '可领取',
  CLAIMED: '已领取',
  CANCELED: '已取消',
  LISTED: '在售',
  SOLD: '已售出',
  SUCCESS: '成功',
  FAILED: '失败',
  WIN: '胜利',
  LOSE: '失败',
  CULTIVATING: '闭关中',
  IDLE: '空闲'
}

const sourceTypeLabels: Record<string, string> = {
  REWARD: '奖励',
  BATTLE: '战斗',
  EXPLORE: '探索',
  ITEM_USE: '服丹',
  ACTION: '行为',
  CULTIVATION: '闭关',
  SECT: '宗门',
  SECT_TASK: '宗门任务',
  LONG_TASK: '长期派遣',
  MARKET: '坊市',
  ACHIEVEMENT: '成就',
  EVENT_CHAIN: '事件链',
  WORLD_TILE: '世界地块',
  WORLD_NODE: '世界地标',
  SECRET_REALM: '秘境',
  GOAL: '目标'
}

const systemLabels: Record<string, string> = {
  exploration: '探索',
  EXPLORE: '探索',
  CRAFT: '副业',
  crafting: '副业',
  profession: '副业',
  professions: '副业',
  MARKET: '坊市',
  market: '坊市',
  SECRET_REALM: '秘境',
  secretRealm: '秘境',
  secret_realm: '秘境',
  CAVE: '洞府',
  cave: '洞府',
  FACILITY: '设施',
  facilities: '设施',
  SECT: '宗门',
  sect: '宗门',
  SOCIAL: '传闻',
  social: '传闻',
  BATTLE: '斗法',
  battle: '斗法',
  INVENTORY: '背包',
  inventory: '背包',
  RECORDS: '记录',
  records: '记录',
  ACHIEVEMENT: '成就',
  achievement: '成就',
  ACHIEVEMENTS: '名望',
  achievements: '名望',
  EVENT_CHAIN: '事件链',
  WORLD_TILE: '世界地块',
  WORLD_NODE: '世界地标',
  WORLD: '世界',
  world: '世界',
  LONG_TASK: '派遣',
  longTask: '派遣',
  long_tasks: '派遣'
}

const eventTypeLabels: Record<string, string> = {
  WORLD_STATE: '天象',
  BREAKTHROUGH_SUCCESS: '破境',
  BREAKTHROUGH_FAILED: '冲关受阻',
  BATTLE_WIN: '战胜',
  BATTLE_LOSE: '败退',
  EXPLORE_SUCCESS: '探索有成',
  EXPLORE_FAILED: '探索受阻',
  EVENT_CHAIN_DISCOVERED: '发现线索',
  EVENT_CHAIN_COMPLETED: '完成线索',
  WORLD_TILE_ACTION: '地块行动',
  SECRET_REALM_CLEAR: '秘境通关',
  ACHIEVEMENT: '成就',
  GATHER: '采集',
  MERCHANT: '行商',
  DANGER: '险境',
  HIDDEN: '奇遇',
  SECRET_REALM: '秘境'
}

const regionTypeLabels: Record<string, string> = {
  SAFE: '安全地带',
  RESOURCE: '资源点',
  WILD: '荒野',
  CULTIVATION: '静修地',
  DUNGEON: '秘境'
}

const slotTypeLabels: Record<string, string> = {
  GENERAL: '通用',
  CULTIVATION: '闭关位',
  FIELD: '灵田位',
  ARTIFACT: '法宝位',
  SECT: '宗门位',
  VISITOR: '访客位'
}

const facilityTypeLabels: Record<string, string> = {
  CULTIVATION: '洞府',
  FIELD: '灵田',
  ARTIFACT: '炼器'
}

const achievementTypeLabels: Record<string, string> = {
  EXPLORE: '探索',
  BATTLE: '战斗',
  USE_PILL: '丹药',
  BREAKTHROUGH: '突破',
  LEARN_SKILL: '功法',
  EQUIP_ITEM: '装备',
  UPGRADE_EQUIPMENT: '淬器',
  SECT: '宗门',
  SECT_CONTRIBUTION: '宗门贡献',
  HIDDEN: '奇遇',
  SECRET_REALM: '秘境',
  RARE_DROP: '奇珍'
}

const battleTypeLabels: Record<string, string> = {
  NPC: '妖兽试炼',
  PVE: '试炼',
  TRAINING: '木人推演'
}

const effectTypeLabels: Record<string, string> = {
  PILL_TOXIN: '丹毒',
  CULTIVATION_BUFF: '修炼增益',
  BATTLE_BUFF: '战斗增益',
  HEAL_HP: '恢复气血',
  RESTORE_MP: '恢复灵力',
  ADD_EXP: '增长修为',
  CLEAR_PILL_TOXIN: '清除丹毒',
  REDUCE_PILL_TOXIN: '化解丹毒',
  UNLOCK_SKILL: '领悟功法'
}

// 持续状态的具体效果描述（用于 /character 持续状态的悬停提示）
const statusEffectDescriptions: Record<string, string> = {
  PILL_TOXIN: [
    '丹毒滞留经脉，灵机不畅。',
    '· 每层降低闭关修炼效率 3%（上限 45%）',
    '· 每层降低突破成功率 2%（上限 30%）',
    '· 服丹按品阶累积，约 24 小时后自动消散',
    '· 可服清灵丹清空，或玉清化丹丸化解多层'
  ].join('\n')
}

const terrainTypeLabels: Record<string, string> = {
  forest: '青木林',
  mountain: '金锋山',
  water: '碧水泽',
  wasteland: '炎荒地',
  ruins: '古遗迹',
  town: '修士集镇',
  plain: '厚土原',
  UNKNOWN: '未知地形'
}

const specialLocationLabels: Record<string, string> = {
  HERB_FIELD: '灵草圃',
  SECRET_REALM: '秘境入口',
  RUINS: '古遗迹',
  MINE: '矿脉',
  TOWN: '修士集镇',
  FERRY: '渡口'
}

const actionTypeLabels: Record<string, string> = {
  SCOUT: '侦查',
  GATHER: '采集',
  SEARCH: '搜索',
  TRACK: '追踪',
  BREAK_ARRAY: '破阵',
  IDENTIFY_HERB: '辨药',
  NEGOTIATE: '交涉',
  CHALLENGE: '挑战',
  CAMP: '扎营',
  REGISTER: '登记',
  ENTER_LOCATION: '进入地点'
}

const detailKeyLabels: Record<string, string> = {
  action: '行为',
  actionCode: '行动',
  actionName: '行动',
  actionType: '行为',
  achievement: '成就',
  battleType: '战斗类型',
  chainCode: '线索',
  choice: '选择',
  event: '事件',
  eventType: '事件类型',
  equipmentId: '装备',
  fromLevel: '原层数',
  fromRealm: '原境界',
  itemCode: '物品',
  npc: '对手',
  regionId: '区域',
  rewardItem: '奖励',
  risk: '风险',
  riskLevel: '风险',
  skillId: '功法',
  sourceId: '来源',
  sourceType: '来源类型',
  specialLocation: '特殊地点',
  status: '状态',
  step: '步骤',
  success: '结果',
  taskCode: '任务',
  terrain: '地形',
  terrainType: '地形',
  title: '称号',
  nodeId: '地标',
  toLevel: '新层数',
  toRealm: '新境界',
  effect: '效果'
}

const knownCodeLabels: Record<string, string> = {
  LOW_HEAL_PILL: '小还丹',
  LOW_QI_PILL: '凝气丹',
  SPIRIT_HERB: '凝露草',
  WOLF_FANG: '狼妖牙',
  BREAKTHROUGH_PILL: '破障丹',
  CLEAR_TOXIN_PILL: '清灵丹',
  SMALL_SPIRIT_STONE_POUCH: '碎灵石袋',
  BONE_TEMPERING_POWDER: '淬骨散',
  RUIN_SWORD_FRAGMENT: '遗迹剑片',
  MINOR_MERIDIAN_PILL: '通脉丸',
  ASH_HEART_CINDER: '炉心灰晶',
  VAULT_STILLNESS_PILL: '熔窟定息丹',
  CORE_SEED_PILL: '凝丹引',
  CORE_SEED_PILL_RECIPE: '炼制凝丹引',
  DAILY_CORE_SEED_PILL: '完成一次凝丹引炼制',
  CORE_SEED_CRAFT: '凝丹有引',
  CORE_LIGHT_DAIS: '金丹照影台',
  CORE_LIGHT_DAIS_NODE: '金丹照影台',
  CORE_LIGHT_FRAGMENT: '丹光碎片',
  CORE_LIGHT_CHARM: '丹光符坠',
  CORE_LIGHT_CHARM_EQUIPPED: '丹光护坠',
  CORE_LIGHT_CHARM_WEARER: '丹光护坠',
  CORE_LIGHT_SWORD_EQUIPPED: '丹光执锋',
  CORE_LIGHT_SWORD_WIELDER: '丹光执锋',
  CORE_LIGHT_SWORD_UPGRADED: '丹光淬锋',
  CORE_LIGHT_SWORD_FORGED_HAND: '丹光淬锋',
  CORE_LIGHT_REALM_CLEAR: '照影初明',
  CORE_PRESSURE_PILL: '丹压丸',
  CORE_PRESSURE_PILL_RECIPE: '炼制丹压丸',
  DAILY_CORE_PRESSURE_PILL: '完成一次丹压丸炼制',
  CORE_PRESSURE_PILL_CRAFT: '丹压初稳',
  CORE_LIGHT_TEMPERING_240M: '金丹照影温养',
  DAILY_CORE_LIGHT_TEMPERING: '完成一次金丹照影温养',
  CORE_LIGHT_SHADE: '丹光照影',
  CORE_LIGHT_SHADE_WIN: '照影定丹',
  CORE_LIGHT_SWORD: '丹光小剑',
  CORE_LIGHT_SWORD_RECIPE: '锻造丹光小剑',
  CORE_LIGHT_SWORD_CRAFT: '丹光铸锋',
  CORE_PATTERN_TALISMAN: '丹纹护符',
  CORE_PATTERN_TALISMAN_RECIPE: '绘制丹纹护符',
  DAILY_CORE_PATTERN_TALISMAN: '完成一次丹纹护符绘制',
  CORE_PATTERN_TALISMAN_CRAFT: '丹纹入符',
  CORE_PATTERN_INSCRIBER: '丹纹入符',
  CORE_PATTERN_TALISMAN_EQUIPPED: '佩纹稳息',
  CORE_PATTERN_TALISMAN_WEARER: '佩纹稳息',
  SECT_CORE_PATTERN_TALISMAN_BOUGHT: '宗坊入符',
  SECT_PATTERN_TALISMAN_BUYER: '宗坊护符',
  FIRST_SECT_SHOP_PURCHASE: '宗坊初兑',
  SECT_SHOP_BUYER: '宗坊采办',
  CORE_PATTERN_SETTLED_CHARM: '丹纹定佩',
  CORE_PATTERN_SETTLED_CHARM_RECIPE: '重调丹纹定佩',
  CORE_PATTERN_SETTLED_CHARM_CRAFT: '丹纹定佩',
  CORE_PATTERN_SETTLER: '丹纹定佩',
  CORE_PATTERN_SETTLED_CHARM_EQUIPPED: '定佩合息',
  CORE_PATTERN_SETTLED_CHARM_WEARER: '定佩合息',
  CORE_PATTERN_TRACING_210M: '丹纹复描',
  CORE_PATTERN_TRACING_DONE: '丹纹复描',
  CORE_PATTERN_TRACER: '丹纹复描',
  CORE_PATTERN_GUARD: '丹纹护身',
  CORE_PATTERN_GUARD_LEARNED: '丹纹护身',
  CORE_PATTERN_GUARDIAN: '丹纹护身',
  CORE_PATTERN_REFLOW: '丹纹回息',
  CORE_PATTERN_REFLOW_LEARNED: '丹纹回息',
  CORE_PATTERN_REFLOW_KEEPER: '丹纹回息',
  CORE_PATTERN_WARDEN: '丹纹守影',
  CORE_PATTERN_WARDEN_WIN: '破纹定影',
  CORE_PATTERN_BREAKER: '破纹定影',
  CORE_PATTERN_WARDING_240M: '守影定纹',
  CORE_PATTERN_WARDING_DONE: '守影定纹',
  CORE_PATTERN_WARDER: '守影定纹',
  CORE_PATTERN_CORRIDOR: '丹纹回廊',
  CORE_PATTERN_CORRIDOR_CHAIN: '回廊定纹',
  CORE_PATTERN_CORRIDOR_KEEPER: '回廊定纹',
  CORE_PATTERN_CORRIDOR_TUNING_240M: '回廊调纹',
  CORE_PATTERN_CORRIDOR_TUNED: '回廊调纹',
  CORE_PATTERN_TUNER: '回廊调纹',
  CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M: '定佩温养',
  CORE_PATTERN_CHARM_TEMPERED: '定佩温养',
  CORE_PATTERN_CHARM_KEEPER: '定佩温养',
  CORE_PATTERN_SETTLED_CHARM_PATROL_360M: '定佩巡纹',
  CORE_PATTERN_CHARM_PATROLLED: '定佩巡纹',
  CORE_PATTERN_CHARM_PATROLLER: '定佩巡纹',
  CORE_LIGHT_EDGE_TUNING_240M: '丹光试锋',
  MINE_SWORD_BLANK_TEMPERING_150M: '剑坯温养',
  DAILY_MINE_SWORD_BLANK_TEMPERING: '完成一次剑坯温养',
  MINE_SWORD_BLANK_TEMPERED: '剑坯温炉',
  MINE_SWORD_BLANK_TEMPERER: '剑坯温炉',
  MINE_SWORD_BLANK_EDGE: '矿槽温锋剑',
  MINE_SWORD_BLANK_EDGE_RECIPE: '锻造矿槽温锋剑',
  DAILY_MINE_SWORD_BLANK_EDGE: '完成一次矿槽温锋剑锻造',
  MINE_SWORD_BLANK_EDGE_CRAFTED: '矿槽温锋',
  MINE_SWORD_BLANK_EDGE_SMITH: '矿槽温锋',
  MINE_SWORD_BLANK_EDGE_EQUIPPED: '温锋执剑',
  MINE_SWORD_BLANK_EDGE_WIELDER: '温锋执剑',
  MINE_SWORD_BLANK_EDGE_UPGRADED: '温锋初淬',
  MINE_SWORD_BLANK_EDGE_FORGED_HAND: '温锋初淬',
  MINE_SWORD_TRIAL_SHADE: '矿槽试剑影',
  MINE_SWORD_TRIAL_SHADE_WIN: '矿槽试剑',
  MINE_SWORD_TRIAL_BREAKER: '矿槽试剑',
  DAILY_MINE_SWORD_TRIAL_SHADE: '击破一次矿槽试剑影',
  MINE_SWORD_TRIAL_REFORGE_120M: '试剑回炉',
  DAILY_MINE_SWORD_TRIAL_REFORGE: '完成一次试剑回炉',
  MINE_SWORD_TRIAL_REFORGED: '试剑回炉',
  MINE_SWORD_TRIAL_REFORGER: '试剑回炉',
  SECT_MINE_SWORD_TRIAL_REVIEW: '复核矿槽试剑',
  SECT_MINE_SWORD_DOSSIER_COPY: '抄录试剑卷宗',
  DAILY_SECT_MINE_SWORD_TRIAL_REVIEW: '完成一次矿槽试剑宗门复核',
  DAILY_SECT_MINE_SWORD_DOSSIER_COPY: '完成一次试剑卷宗抄录',
  SECT_MINE_SWORD_TRIAL_REVIEW_DONE: '试剑归宗',
  SECT_MINE_SWORD_TRIAL_REVIEWER: '试剑归宗',
  SECT_MINE_SWORD_DOSSIER_COPIED: '卷宗抄录',
  SECT_MINE_SWORD_DOSSIER_SCRIBE: '卷宗抄手',
  MINE_SWORD_DOSSIER_PROOFING_180M: '试剑卷宗校样',
  DAILY_MINE_SWORD_DOSSIER_PROOFING: '完成一次试剑卷宗校样',
  MINE_SWORD_DOSSIER_PROOFED: '卷宗校样',
  MINE_SWORD_DOSSIER_PROOFREADER: '校卷执笔',
  MINE_SWORD_DOSSIER_SIGIL: '试剑校样剑印',
  MINE_SWORD_DOSSIER_SIGIL_RECIPE: '锻造试剑校样剑印',
  DAILY_MINE_SWORD_DOSSIER_SIGIL: '完成一次试剑校样剑印锻造',
  MINE_SWORD_DOSSIER_SIGIL_CRAFTED: '校样成印',
  MINE_SWORD_DOSSIER_SIGIL_SMITH: '校样印手',
  MINE_SWORD_DOSSIER_SIGIL_EQUIPPED: '佩印稳卷',
  MINE_SWORD_DOSSIER_SIGIL_WEARER: '佩印稳卷',
  MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M: '试剑剑印复校',
  DAILY_MINE_SWORD_DOSSIER_SIGIL_REVIEW: '完成一次试剑剑印复校',
  MINE_SWORD_DOSSIER_SIGIL_REVIEWED: '剑印复校',
  MINE_SWORD_DOSSIER_SIGIL_REVIEWER: '复印校手',
  MINE_SWORD_SIGIL_RETURN_SLOT: '矿槽回印旧路',
  SETTLE_SIGIL_TRACE: '沉定剑印回痕',
  CHECK_RETURN_SLOT: '核对回印旧槽',
  DAILY_MINE_SWORD_SIGIL_RETURN_SLOT: '完成一次矿槽回印复测',
  MINE_SWORD_SIGIL_RETURN_SLOT_SETTLED: '回印探槽',
  MINE_SWORD_SIGIL_RETURN_TRACER: '回印探槽',
  SECT_MINE_SWORD_SIGIL_FIELD_NOTE: '登记矿槽回印样本',
  DAILY_SECT_MINE_SWORD_SIGIL_FIELD_NOTE: '完成一次回印样本登记',
  SECT_MINE_SWORD_SIGIL_FIELD_NOTE_DONE: '回印录样',
  SECT_MINE_SWORD_SIGIL_FIELD_CLERK: '回印录手',
  MINE_SWORD_SIGIL_ANCHOR: '回印定槽钉',
  MINE_SWORD_SIGIL_ANCHOR_RECIPE: '锻造回印定槽钉',
  MINE_SWORD_SIGIL_ANCHOR_240M: '回印定槽',
  DAILY_MINE_SWORD_SIGIL_ANCHOR: '完成一次回印定槽',
  MINE_SWORD_SIGIL_ANCHOR_DONE: '回印定槽',
  MINE_SWORD_SIGIL_ANCHOR_KEEPER: '回印定槽',
  MINE_SWORD_SIGIL_ANCHOR_EQUIPPED: '定槽佩钉',
  MINE_SWORD_SIGIL_ANCHOR_WEARER: '定槽佩钉',
  MINE_SWORD_TRIAL_DOSSIER: '矿槽试剑卷宗',
  MINE_SWORD_TRIAL_DOSSIER_FILED: '试剑成卷',
  MINE_SWORD_TRIAL_DOSSIER_KEEPER: '试剑成卷',
  MINE_SWORD_TRIAL_DOSSIER_ARCHIVED: '试剑留档',
  MINE_SWORD_TRIAL_DOSSIER_ARCHIVIST: '试剑留档',
  COMPARE_ORE_LEDGER: '核对黑铁矿账',
  SET_ASIDE_FRAGMENT_NOTE: '留下剑片残注',
  FILE_TRIAL_DOSSIER: '归档试剑卷宗',
  SEND_COPY_TO_SECT: '送回宗门备份',
  DAILY_MINE_SWORD_TRIAL_DOSSIER: '完成一次矿槽试剑卷宗',
  DAILY_CORE_LIGHT_EDGE_TUNING: '完成一次丹光试锋',
  CORE_LIGHT_EDGE_TUNED: '试锋守光',
  DAILY_CORE_LIGHT_SWORD: '完成一次丹光小剑锻造',
  CORE_LIGHT_RUINS_ROUTE: '照影寻纹',
  CORE_LIGHT_PATHFINDER: '照影寻纹',
  CORE_LIGHT_CLUE: '丹光照影线索',
  DAILY_CORE_LIGHT_CLUE: '完成一次丹光照影线索',
  CORE_LIGHT_CLUE_CHAIN: '丹纹引路',
  CORE_LIGHT_CLUE_KEEPER: '丹纹引路',
  RUINS_CORE_LIGHT_FILAMENT: '丹光细缕',
  DAILY_RUINS_CORE_LIGHT_FILAMENT: '完成一次丹光细缕收拢',
  RUINS_CORE_PRESSURE_TRACE: '金影压痕',
  RUINS_DAIS_SWORD_MARK: '台边剑痕',
  DAILY_RUINS_DAIS_SWORD_MARK: '完成一次台边剑痕引光',
  RUINS_DAIS_SWORD_MARK_TRACED: '台痕引锋',
  DAIS_SWORD_TRACER: '台痕引剑',
  RUINS_CORE_PRESSURE_TRACE_WITHSTOOD: '金痕稳压',
  CORE_PRESSURE_TRIALIST: '金痕试压',
  RUINS_PATTERN_INK_POOL: '墨纹浅池',
  SKIM_PATTERN_INK: '撇取墨纹灵液',
  RUINS_PATTERN_INK_POOL_SKIMMED: '浅池入墨',
  PATTERN_INK_POOL_KEEPER: '浅池撇墨',
  RUINS_SETTLED_CHARM_RUBBING: '定佩拓痕',
  RUB_SETTLED_CHARM_TRACE: '拓下定佩痕路',
  RUINS_SETTLED_CHARM_RUBBING_COPIED: '定佩留痕',
  SETTLED_CHARM_RUBBING_KEEPER: '定佩拓痕',
  FIELD_DEW_POUCH: '清露药囊',
  BASIC_SWORD_QI: '基础剑气',
  WOOD_HEALING: '青木回春',
  FIRE_BURST: '烈火诀',
  WATER_SHIELD: '水幕护身',
  THUNDER_STRIKE: '掌心雷',
  GOLDEN_CORE_PRESSURE: '金丹威压',
  BASIC_CLAW: '撕咬',
  EARTH_GUARD: '厚土守势',
  VINE_BINDING: '缠藤术',
  WIND_CUT: '流风刃',
  QINGMU_BREATHING: '青木吐纳诀',
  BODY_FORGING_ART: '锻体诀',
  MIND_STILL_MANTRA: '守心诀',
  WATER_NEEDLE: '水针术',
  CRACK_STONE_STRIKE: '裂石击',
  EMBER_BLADE: '烬火刃',
  ASH_BODY_GUARD: '灰骨护身',
  SKILL_MANUAL_BASIC_SWORD_QI: '基础剑气玉简',
  SKILL_MANUAL_WOOD_HEALING: '青木回春玉简',
  SKILL_MANUAL_FIRE_BURST: '烈火诀玉简',
  SKILL_MANUAL_WATER_SHIELD: '水幕护身玉简',
  SKILL_MANUAL_THUNDER_STRIKE: '掌心雷玉简',
  SKILL_MANUAL_GOLDEN_CORE_PRESSURE: '金丹威压玉简',
  SKILL_MANUAL_BASIC_CLAW: '撕咬玉简',
  SKILL_MANUAL_EARTH_GUARD: '厚土守势玉简',
  SKILL_MANUAL_VINE_BINDING: '缠藤术玉简',
  SKILL_MANUAL_WIND_CUT: '流风刃玉简',
  SKILL_MANUAL_QINGMU_BREATHING: '青木吐纳诀玉简',
  SKILL_MANUAL_BODY_FORGING_ART: '锻体诀玉简',
  SKILL_MANUAL_MIND_STILL_MANTRA: '守心诀玉简',
  SKILL_MANUAL_WATER_NEEDLE: '水针术玉简',
  SKILL_MANUAL_CRACK_STONE_STRIKE: '裂石击玉简',
  SKILL_MANUAL_EMBER_BLADE: '烬火刃玉简',
  SKILL_MANUAL_ASH_BODY_GUARD: '灰骨护身玉简',
  SKILL_MANUAL_CORE_PATTERN_GUARD: '丹纹护身玉简',
  SKILL_MANUAL_CORE_PATTERN_REFLOW: '丹纹回息玉简',
  FILTER_WARM_DEW: '滤出温玉露',
  STABILIZE_CLEAR_PILL: '稳火调清灵丹',
  FIELD_DEW_POUCH_STABILIZED: '清露成丹',
  FIELD_DEW_KEEPER: '清露匣手',
  MINE_BRACER_CACHE: '护脉残匣',
  REFIT_BRACER_LINING: '重整护腕内衬',
  PRY_VEIN_CORE: '撬取铁脉心',
  MINE_BRACER_CACHE_OPENED: '铁心入匣',
  BRACER_CACHE_KEEPER: '护脉匣手',
  MINE_SWORD_BLANK_SLOT: '剑坯矿槽',
  SORT_SWORD_BLANKS: '筛拣剑坯',
  PRY_SHARP_FRAGMENT: '撬出锋意碎片',
  MINE_SWORD_BLANK_FRAGMENT_PRIED: '矿槽引锋',
  MINE_SWORD_BLANK_TRACER: '矿槽引锋',
  SECT_MINE_SWORD_BLANK_DONE: '矿槽归宗',
  SECT_MINE_SWORD_BLANK_KEEPER: '矿槽归宗',
  WASTE_BONE_CACHE: '焦骨藏匣',
  OPEN_CACHE: '破开旧匣',
  TAKE_ONLY_DUST: '只取灰骨粉',
  WASTE_BONE_CACHE_OPENED: '焦板入匣',
  BONE_CACHE_BREAKER: '焦骨匣手',
  FERRY_TIDEWARD_STOCK: '避潮药篓',
  CHECK_TIDEWARD_STOCK: '核对避潮药数',
  BUY_TIDEWARD_PILL: '购入一枚避潮丹',
  FERRY_TIDEWARD_STOCKED: '避潮备药',
  TIDEWARD_STOCKER: '避潮备药',
  TIDEWARD_PILL: '避潮丹',
  TIDEWARD_PILL_RECIPE: '炼制避潮丹',
  TIDEWARD_PILL_CRAFTED: '潮丹入炉',
  TIDEWARD_BREWER: '避潮丹手',
  STREAM_JADE_CHARM: '溪玉符坠',
  STREAM_JADE_CHARM_RECIPE: '绘制溪玉符坠',
  STREAM_JADE_CHARM_CRAFTED: '溪玉成坠',
  STREAM_JADE_CHARMER: '溪玉坠手',
  VEIN_GUARD_BRACER_CRAFTED: '护脉成甲',
  VEIN_GUARD_BRACER_SMITH: '护脉匠手',
  ASH_GUARD_POWDER_CRAFTED: '灰散护脉',
  ASH_GUARD_APOTHECARY: '灰脉药手',
  ASH_RESONANCE_BELL_CRAFTED: '灰铃定响',
  ASH_BELL_FORGER: '灰铃铸手',
  ASH_BELL_TUNING_180M: '灰响调炉',
  DAILY_ASH_BELL_TUNING: '完成一次灰响调炉',
  ASH_BELL_TUNED: '灰响入炉',
  ASH_BELL_KEEPER: '灰铃温炉',
  ASH_HEARTH_STILLNESS_180M: '熔窟定息',
  DAILY_ASH_HEARTH_STILLNESS: '完成一次熔窟定息',
  ASH_HEARTH_STILLED: '熔息入定',
  ASH_HEARTH_STEWARD: '熔窟守息',
  MARKET_PATTERN_INK_QUOTE: '丹纹墨价',
  CHECK_PATTERN_INK_QUOTE: '核对潮墨行情',
  TRADE_FOR_PATTERN_INK: '换取一份潮墨',
  MARKET_PATTERN_LEDGER_REVIEW: '墨账复核',
  RECHECK_LEDGER_LINES: '复核墨账小票',
  BUY_LEDGER_INK_SAMPLE: '按账价取一份墨样',
  MARKET_PATTERN_LEDGER_REVIEWED: '墨账复核',
  LEDGER_REVIEWER: '墨账校手',
  MARKET_PATTERN_INK_TRADED: '墨价入册',
  PATTERN_INK_QUOTE_KEEPER: '墨价记名',
  MARKET_PATTERN_LEDGER: '青云墨账',
  MARKET_PATTERN_LEDGER_DONE: '青云墨账',
  PATTERN_LEDGER_KEEPER: '墨账执笔',
  COPY_INK_PRICE: '抄下潮墨价目',
  ASK_PATTERN_DEMAND: '询问丹纹缺口',
  VERIFY_RUBBING: '核验丹纹残拓',
  SET_ASIDE_INK_SAMPLE: '留下一份墨样',
  FILE_PATTERN_LEDGER: '归档丹纹墨账',
  SEND_TO_TALISMAN_STALL: '送去符摊试墨',
  IRONWOOD_SWORD: '铁木剑',
  SPIRIT_VINE_ROBE: '青藤法袍',
  MIST_JADE_CHARM: '雾玉护符',
  STONE_SKIN_BOOTS: '石皮步履',
  RUIN_EDGE_SWORD: '残碑剑',
  DAILY_EXPLORE_1: '完成一次区域探索',
  DAILY_BATTLE_1: '赢得一次 NPC 战斗',
  DAILY_USE_PILL_1: '服用一次丹药',
  DAILY_SKILL_1: '学习或升级一次功法',
  DAILY_CORE_LIGHT_PRACTICE: '完成两次金丹照影修行',
  DAILY_CORE_PATTERN_TRACING: '完成一次丹纹复描',
  DAILY_CORE_PATTERN_WARDING: '完成一次守影定纹',
  DAILY_CORE_PATTERN_CORRIDOR: '追踪一次丹纹回廊',
  DAILY_CORE_PATTERN_TUNING: '完成一次回廊调纹',
  DAILY_CORE_PATTERN_SETTLED_CHARM: '重调一次丹纹定佩',
  DAILY_CORE_PATTERN_CHARM_TEMPERING: '完成一次定佩温养',
  DAILY_CORE_PATTERN_CHARM_PATROL: '完成一次定佩巡纹',
  DAILY_MARKET_PATTERN_LEDGER: '完成一次青云墨账',
  DAILY_MARKET_PATTERN_LEDGER_REVIEW: '完成一次墨账复核',
  DAILY_FERRY_TIDEWARD_STOCK: '完成一次避潮备药',
  DAILY_MINE_BRACER_CACHE: '完成一次护脉残匣',
  DAILY_MINE_SWORD_BLANK: '完成一次剑坯矿槽引锋',
  DAILY_SECT_MINE_SWORD_BLANK: '完成一次矿槽剑坯宗门校验',
  DAILY_WASTE_BONE_CACHE: '完成一次焦骨藏匣',
  SECT_FIELD_DUTY: '照看宗门灵田',
  SECT_FIELD_DEW_POUCH: '整理清露药囊',
  SECT_PATROL_MIST: '巡查迷雾林边界',
  SECT_DONATE_STONES: '上缴灵石供奉',
  SECT_CORE_LIGHT_NOTES: '护送丹光札记',
  SECT_CORE_PATTERN_COPY: '校录照影丹纹',
  SECT_CORE_PATTERN_TIDE_LOG: '巡记丹纹回潮',
  SECT_CORE_DAIS_PATROL: '巡照台边痕路',
  SECT_MINE_SWORD_BLANK: '校验矿槽剑坯',
  DEEP_CULTIVATION_2H: '深度闭关',
  SPIRIT_FIELD_CARE_1H: '灵田培育',
  ARTIFACT_WARMING_90M: '法宝温养',
  CAVE_DWELLING: '洞府',
  SPIRIT_FIELD: '灵田',
  FORGING_BENCH: '炼器台',
  AURA_TIDE: '灵气潮汐',
  BEAST_RESTLESS: '妖兽躁动',
  MARKET_BOOM: '坊市繁荣',
  SECRET_REALM_GLOW: '秘境显化',
  CALM_SKY: '天象平稳',
  CORE_LIGHT_RIPPLE: '丹光回澜',
  CORE_PATTERN_TIDE: '丹纹回潮',
  MINE_TRIAL_LEDGER_WIND: '试剑账风',
  FIRST_EXPLORE: '初入山门',
  FIRST_BATTLE_WIN: '初斩妖邪',
  FIRST_PILL_USE: '丹火初试',
  FIRST_BREAKTHROUGH_ATTEMPT: '叩问关隘',
  FIRST_SKILL_STUDY: '初窥功法',
  FIRST_EQUIP_ITEM: '披挂上阵',
  FIRST_EQUIPMENT_UPGRADE: '炉火初鸣',
  SECT_CONTRIBUTION_50: '宗门有功',
  SECT_CORE_DAIS_PATROL_DONE: '台痕归宗',
  CORE_DAIS_PATROL_KEEPER: '台痕巡记',
  FIRST_HIDDEN_ENCOUNTER: '雾里机缘',
  ANCIENT_RUINS_COMPLETION: '踏遍遗迹',
  RARE_EXPLORE_TREASURE: '奇珍入手',
  spirit_stone: '灵石',
  spirit_herb: '凝露草',
  wolf_fang: '狼妖牙',
  foundation_manual_page: '筑基残页'
}

const tokenLabels: Record<string, string> = {
  LOW: '小',
  HEAL: '还',
  QI: '气',
  PILL: '丹',
  SPIRIT: '灵',
  HERB: '草',
  WOLF: '狼',
  FANG: '牙',
  BREAKTHROUGH: '破境',
  CLEAR: '清',
  TOXIN: '毒',
  SMALL: '碎',
  STONE: '石',
  POUCH: '袋',
  BONE: '骨',
  TEMPERING: '淬炼',
  POWDER: '散',
  RUIN: '遗迹',
  SWORD: '剑',
  FRAGMENT: '碎片',
  MINOR: '小',
  MERIDIAN: '通脉',
  IRONWOOD: '铁木',
  VINE: '藤',
  ROBE: '法袍',
  MIST: '雾',
  JADE: '玉',
  CHARM: '护符',
  SKIN: '皮',
  BOOTS: '步履',
  EDGE: '锋',
  FIELD: '灵田',
  CULTIVATION: '闭关',
  ARTIFACT: '法宝',
  WARMING: '温养',
  DEEP: '深度'
}

export const realmOrder: Record<string, number> = {
  QI_REFINING: 0,
  FOUNDATION: 1,
  GOLDEN_CORE: 2,
  NASCHANT_SOUL: 3
}

const readCode = (value: OptionalCode) => String(value || '').trim()

const isCodeLike = (value: string) => /^[A-Z0-9_]+$/.test(value) || value.includes('_')

const fromMap = (value: OptionalCode, labels: Record<string, string>, fallback: string) => {
  const code = readCode(value)
  if (!code) {
    return fallback
  }
  return labels[code] || labels[code.toUpperCase()] || (isCodeLike(code) ? fallback : code)
}

export const formatCode = (code: OptionalCode, fallback = '未命名条目') => {
  const value = readCode(code)
  if (!value) {
    return fallback
  }
  const direct = runtimeCodeLabels[value] || runtimeCodeLabels[value.toUpperCase()] || knownCodeLabels[value] || knownCodeLabels[value.toUpperCase()]
  if (direct) {
    return direct
  }
  const tokens = value.toUpperCase().split(/[_\s-]+/).filter(Boolean)
  if (tokens.length > 1 && tokens.every((token) => tokenLabels[token])) {
    return tokens.map((token) => tokenLabels[token]).join('')
  }
  return isCodeLike(value) ? fallback : value
}

export const formatRealm = (realm: OptionalCode) => fromMap(realm, realmLabels, '未知境界')

export const formatRealmWithLevel = (realm: OptionalCode, level: number | null | undefined) => {
  const suffix = typeof level === 'number' && level > 0 ? ` ${level} 层` : ''
  return `${formatRealm(realm)}${suffix}`
}

export const formatSpiritRoot = (root: OptionalCode) => fromMap(root, spiritRootLabels, '未知灵根')
export const formatRarity = (rarity: OptionalCode) => fromMap(rarity, rarityLabels, '未知品阶')
export const formatItemType = (type: OptionalCode) => fromMap(type, itemTypeLabels, '未知类型')
export const formatElement = (element: OptionalCode) => fromMap(element, elementLabels, '未知')
export const formatSkillPath = (path: OptionalCode) => fromMap(path, skillPathLabels, '未知流派')
export const formatSkillType = (type: OptionalCode) => fromMap(type, skillTypeLabels, '未知类型')
export const formatTaskType = (type: OptionalCode) => fromMap(type, taskTypeLabels, '未知任务')
export const formatStatus = (status: OptionalCode) => fromMap(status, statusLabels, '未知状态')
export const formatSourceType = (type: OptionalCode) => fromMap(type, sourceTypeLabels, '未知来源')
export const formatSystemLabel = (system: OptionalCode) => {
  const value = readCode(system)
  if (!value) return '未知系统'
  return systemLabels[value] || systemLabels[value.toUpperCase()] || formatCode(value, value)
}
export const formatEventType = (type: OptionalCode) => fromMap(type, eventTypeLabels, '未知事件')
export const formatRegionType = (type: OptionalCode) => fromMap(type, regionTypeLabels, '未知区域')
export const formatSlotType = (type: OptionalCode) => fromMap(type, slotTypeLabels, '未知槽位')
export const formatFacilityType = (type: OptionalCode) => fromMap(type, facilityTypeLabels, '未知设施')
export const formatAchievementType = (type: OptionalCode) => fromMap(type, achievementTypeLabels, '未知成就')
export const formatBattleType = (type: OptionalCode) => fromMap(type, battleTypeLabels, '战斗')
export const formatEffectType = (type: OptionalCode) => fromMap(type, effectTypeLabels, '状态效果')

/** 持续状态的具体效果描述，用于悬停提示；未记载时返回兜底文案。 */
export const formatStatusEffectDescription = (code: OptionalCode) => {
  const key = readCode(code)
  return statusEffectDescriptions[key] || statusEffectDescriptions[key.toUpperCase()] || '该状态的具体效果暂未记载。'
}
export const formatItemCode = (code: OptionalCode) => formatCode(code, '未知物品')

export const formatDetailKey = (key: OptionalCode) => {
  const value = readCode(key)
  return detailKeyLabels[value] || detailKeyLabels[value.toUpperCase()] || formatCode(value, '明细')
}

export const formatDetailValue = (key: OptionalCode, raw: unknown) => {
  if (raw === null || raw === undefined || raw === '') return '无'
  const keyText = readCode(key)
  const lowerKey = keyText.toLowerCase()
  if (typeof raw === 'boolean') return raw ? '是' : '否'
  if (typeof raw === 'number') return String(raw)
  const value = String(raw)
  if (lowerKey.includes('realm')) return formatRealm(value)
  if (lowerKey.includes('status')) return formatStatus(value)
  if (lowerKey === 'sourceid') return formatCode(value, '系统记录')
  if (lowerKey.includes('sourcetype')) return formatSourceType(value)
  if (lowerKey.includes('terrain')) return fromMap(value, terrainTypeLabels, '未知地形')
  if (lowerKey.includes('speciallocation')) return fromMap(value, specialLocationLabels, '未知地点')
  if (lowerKey.includes('event')) return formatEventType(value)
  if (lowerKey.includes('choice')) return formatCode(value, '已决断')
  if (lowerKey.includes('item') || lowerKey.includes('reward')) return formatItemCode(value)
  if (lowerKey.includes('effect')) return formatTaskType(value)
  if (lowerKey === 'taskcode' || lowerKey === 'task_code') return formatCode(value, '未知任务')
  if (lowerKey.includes('achievement')) return formatCode(value, '未知成就')
  if (lowerKey.includes('action')) return fromMap(value, actionTypeLabels, '未知行动')
  if (lowerKey.includes('task')) return formatTaskType(value)
  if (lowerKey.includes('battle')) return formatBattleType(value)
  if (lowerKey.includes('title')) return formatCode(value, '未知称号')
  if (lowerKey.includes('npc')) return formatCode(value, '未知对手')
  if (lowerKey.includes('skill')) return formatCode(value, '未知功法')
  if (value === 'true') return '是'
  if (value === 'false') return '否'
  return formatCode(value, value)
}

export const formatRewardJson = (rewardJson: string, emptyText = '无额外奖励') => {
  try {
    const reward = JSON.parse(rewardJson || '{}') as {
      exp?: number
      spiritStone?: number
      items?: Array<{ code?: string; quantity?: number }>
    }
    const parts: string[] = []
    if (Number(reward.exp || 0) > 0) {
      parts.push(`修为 +${reward.exp}`)
    }
    if (Number(reward.spiritStone || 0) > 0) {
      parts.push(`灵石 +${reward.spiritStone}`)
    }
    if (Array.isArray(reward.items)) {
      parts.push(...reward.items.map((item) => `${formatItemCode(item.code)} x${item.quantity || 1}`))
    }
    return parts.length ? parts.join(' / ') : emptyText
  } catch {
    return '奖励待辨'
  }
}

export const formatRewardLines = (rewardJson: string | null, emptyText = '无奖励明细') => {
  if (!rewardJson) {
    return [emptyText]
  }
  const text = formatRewardJson(rewardJson, emptyText)
  return text.split(' / ').filter(Boolean)
}

export interface ItemCatalogSource {
  sourceType: string
  label: string
  detail: string
  routeTarget: string
}

export const formatSources = (sources: ItemCatalogSource[] | null | undefined, emptyText = '来源未明'): string => {
  if (!sources || sources.length === 0) {
    return emptyText
  }
  return sources.map(s => s.label).join('、')
}
