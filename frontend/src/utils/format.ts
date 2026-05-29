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
  MIXED: '四属性灵根',
  WOOD: '木灵根',
  FIRE: '火灵根',
  THUNDER: '雷灵根',
  METAL: '金灵根',
  WATER: '水灵根',
  EARTH: '土灵根'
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
  BEAST: '兽',
  MIXED: '混元'
}

const skillPathLabels: Record<string, string> = {
  COMBAT: '斗法',
  HEAL: '疗愈',
  DEFENSE: '护身',
  TUNA: '吐纳',
  BODY: '炼体',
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
  GOAL: '目标'
}

const eventTypeLabels: Record<string, string> = {
  WORLD_STATE: '天象',
  BREAKTHROUGH_SUCCESS: '破境',
  BREAKTHROUGH_FAILED: '冲关受阻',
  BATTLE_WIN: '战胜',
  BATTLE_LOSE: '败退',
  EXPLORE_SUCCESS: '探索有成',
  EXPLORE_FAILED: '探索受阻',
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
  ADD_EXP: '增长修为'
}

const detailKeyLabels: Record<string, string> = {
  action: '行为',
  actionType: '行为',
  achievement: '成就',
  battleType: '战斗类型',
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
  skillId: '功法',
  sourceId: '来源',
  sourceType: '来源类型',
  success: '结果',
  taskCode: '任务',
  title: '称号',
  toLevel: '新层数',
  toRealm: '新境界'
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
  IRONWOOD_SWORD: '铁木剑',
  SPIRIT_VINE_ROBE: '青藤法袍',
  MIST_JADE_CHARM: '雾玉护符',
  STONE_SKIN_BOOTS: '石皮步履',
  RUIN_EDGE_SWORD: '残碑剑',
  DAILY_EXPLORE_1: '完成一次区域探索',
  DAILY_BATTLE_1: '赢得一次 NPC 战斗',
  DAILY_USE_PILL_1: '服用一次丹药',
  DAILY_SKILL_1: '学习或升级一次功法',
  SECT_FIELD_DUTY: '照看宗门灵田',
  SECT_PATROL_MIST: '巡查迷雾林边界',
  SECT_DONATE_STONES: '上缴灵石供奉',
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
  FIRST_EXPLORE: '初入山门',
  FIRST_BATTLE_WIN: '初斩妖邪',
  FIRST_PILL_USE: '丹火初试',
  FIRST_BREAKTHROUGH_ATTEMPT: '叩问关隘',
  FIRST_SKILL_STUDY: '初窥功法',
  FIRST_EQUIP_ITEM: '披挂上阵',
  FIRST_EQUIPMENT_UPGRADE: '炉火初鸣',
  SECT_CONTRIBUTION_50: '宗门有功',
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
export const formatEventType = (type: OptionalCode) => fromMap(type, eventTypeLabels, '未知事件')
export const formatRegionType = (type: OptionalCode) => fromMap(type, regionTypeLabels, '未知区域')
export const formatSlotType = (type: OptionalCode) => fromMap(type, slotTypeLabels, '未知槽位')
export const formatFacilityType = (type: OptionalCode) => fromMap(type, facilityTypeLabels, '未知设施')
export const formatAchievementType = (type: OptionalCode) => fromMap(type, achievementTypeLabels, '未知成就')
export const formatBattleType = (type: OptionalCode) => fromMap(type, battleTypeLabels, '战斗')
export const formatEffectType = (type: OptionalCode) => fromMap(type, effectTypeLabels, '状态效果')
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
  if (lowerKey.includes('event')) return formatEventType(value)
  if (lowerKey.includes('choice')) return formatCode(value, '已决断')
  if (lowerKey.includes('item') || lowerKey.includes('reward')) return formatItemCode(value)
  if (lowerKey === 'taskcode' || lowerKey === 'task_code') return formatCode(value, '未知任务')
  if (lowerKey.includes('achievement')) return formatCode(value, '未知成就')
  if (lowerKey.includes('action') || lowerKey.includes('task')) return formatTaskType(value)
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
