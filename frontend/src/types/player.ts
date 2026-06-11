import type { EffectPreviewItem } from './item'

// 玩家相关类型定义
import { ApiId } from './common'

import { ItemCatalogSource } from '../services/api'

export interface Skill {
  id: number
  code: string
  name: string
  type: string
  pathType: string
  element: string
  realmRequired: string
  damage: number
  mpCost: number
  cooldown: number
  description: string
  upgradeCostJson: string
  passiveSummary: string
  nextLevelSummary: string
  level: number
  equipped: boolean
  learned: boolean
  upgradeExpCost: number
  upgradeSpiritStoneCost: number
  manualCode: string
  acquisitionSummary: string
  acquisitionSources: ItemCatalogSource[]
}

export interface Equipment {
  id: string
  slot: string
  itemTemplateId: number
  code: string
  name: string
  rarity: string
  realmRequired: string
  level: number
  durability: number
  maxDurability: number
  hpBonus: number
  mpBonus: number
  attackBonus: number
  defenseBonus: number
  upgradeSpiritStoneCost: number
  description: string
  affixJson: string
  effectPreview: EffectPreviewItem[]
}

export interface StatusEffect {
  code: string
  name: string
  type: string
  stackCount: number
  effectValue: number
  expiresAt: string | null
}

export interface SpiritRootEffect {
  code: string
  name: string
  hpBonus: number
  mpBonus: number
  attackBonus: number
  defenseBonus: number
  cultivationRatePercent: number
  breakthroughRatePercent: number
  hpPercentBonus: number
  mpPercentBonus: number
  attackPercentBonus: number
  defensePercentBonus: number
  elementDamagePercent: number
  professionBonusPercent: number
  exploreBonusPercent: number
  affinityElements: string[]
  effectTexts: string[]
}

export interface PlayerProfile {
  id: number
  username: string
  role: 'PLAYER' | 'ADMIN' | string
  nickname: string
  spiritRoot: string
  spiritRootEffect: SpiritRootEffect
  realm: string
  realmLevel: number
  exp: number
  nextBreakthroughExp: number
  hp: number
  maxHp: number
  mp: number
  maxMp: number
  attack: number
  defense: number
  powerScore: number
  spiritStone: number
  currentRegionId: ApiId
  cultivationStatus: string
  cultivationStartedAt: string | null
  skills: Skill[]
  statusEffects: StatusEffect[]
  equipment: Equipment[]
}

export interface PlayerInspect {
  playerId: number
  nickname: string
  spiritRoot: string
  realm: string
  realmLevel: number
  hp: number
  maxHp: number
  mp: number
  maxMp: number
  attack: number
  defense: number
  powerScore: number
  equipment: Equipment[]
}

export interface SpiritRootRequirement {
  code: string
  name: string
  itemTemplateId: ApiId
  required: number
  owned: number
  sufficient: boolean
  sources: ItemCatalogSource[]
}

export interface SpiritRootOption {
  targetRoot: string
  targetName: string
  effect: SpiritRootEffect
  minRealm: string
  minRealmLevel: number
  spiritStoneCost: number
  cooldownHours: number
  cooldownReadyAt: string | null
  realmSufficient: boolean
  cooldownReady: boolean
  canChange: boolean
  disabledReason: string
  requirements: SpiritRootRequirement[]
}

export interface SpiritRootOptions {
  currentRoot: string
  currentRootName: string
  options: SpiritRootOption[]
}

export interface SpiritRootChangeResult {
  fromRoot: string
  fromRootName: string
  toRoot: string
  toRootName: string
  message: string
  consumed: string[]
  profile: PlayerProfile
}

export interface SpiritRootHistory {
  id: ApiId
  fromRoot: string
  fromRootName: string
  toRoot: string
  toRootName: string
  costJson: string
  status: string
  createdAt: string
}

export interface Title {
  code: string
  name: string
  rarity: string
  attrJson: string
  sources: ItemCatalogSource[]
  acquired: boolean
  equipped: boolean
  acquiredAt: string | null
}

export interface Achievement {
  code: string
  name: string
  achievementType: string
  progress: number
  targetCount: number
  completed: boolean
  rewardJson: string
  title: Title | null
  completedAt: string | null
}

export interface AuthResponse {
  token: string
  player: PlayerProfile
}
