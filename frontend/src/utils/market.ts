import type { InventoryItem, MarketBuyOrder, MarketListing, MarketPriceSignal } from '../services/api'
import type { MaterialIntent } from './materialIntent'
import { realmOrder } from './format'

export type MarketIntentFilter = 'ALL' | 'SUPPLY' | 'ALCHEMY' | 'SKILL' | 'BREAKTHROUGH' | 'SECT_BUILD'

export const marketIntentFilters: Array<{ key: MarketIntentFilter; label: string; description: string }> = [
  { key: 'ALL', label: '全部', description: '不限制交易用途，快速浏览坊市全量机会。' },
  { key: 'SUPPLY', label: '补给', description: '优先处理探索、秘境和斗法会直接消耗的丹药。' },
  { key: 'ALCHEMY', label: '炼制', description: '围绕副业炼制材料和丹药缺口筛选。' },
  { key: 'SKILL', label: '功法', description: '围绕功法玉简的学习、倒卖和补齐构筑筛选。' },
  { key: 'BREAKTHROUGH', label: '破境', description: '只看有助于冲关、稀有材料和高阶丹药的交易。' },
  { key: 'SECT_BUILD', label: '宗门', description: '关注宗门建设和资源点经营相关材料。' }
]

export const normalizeBuyOrderIntent = (intentType: string) => {
  if (['ALCHEMY', 'SECT_BUILD', 'BREAKTHROUGH', 'SKILL', 'SPECULATION', 'GENERAL'].includes(intentType)) return intentType
  if (intentType === 'SUPPLY') return 'BREAKTHROUGH'
  return 'ALCHEMY'
}

export const marketIntentLabel = (value: string) => {
  const labels: Record<string, string> = {
    ALCHEMY: '炼丹缺口',
    SECT_BUILD: '宗门建设',
    BREAKTHROUGH: '破境准备',
    SKILL: '功法补齐',
    SPECULATION: '行情投机',
    GENERAL: '普通求购'
  }
  return labels[value] || labels.GENERAL
}

export const estimateMarketUnitPrice = (item: InventoryItem) => {
  const base = item.itemType === 'PILL' ? 35 : item.itemType === 'SKILL_MANUAL' ? 80 : 18
  const rarity = item.rarity === 'UNCOMMON' ? 2 : item.rarity === 'RARE' ? 4 : item.rarity === 'EPIC' ? 8 : item.rarity === 'LEGENDARY' ? 16 : 1
  // 境界系数 = 境界序号+1（复用 format 的 realmOrder 单一来源，加新境界自动适配）。
  const realm = (realmOrder[item.realmRequired] ?? 0) + 1
  return base * rarity * realm
}

export const matchesMarketMaterialTarget = (
  item: Pick<MarketListing | MarketBuyOrder, 'code' | 'name'>,
  intent: MaterialIntent | null
) => {
  if (!intent) return true
  const codeMatched = Boolean(intent.material && item.code === intent.material)
  const nameMatched = Boolean(intent.materialName && (item.name === intent.materialName || item.name.includes(intent.materialName)))
  return codeMatched || nameMatched
}

export const matchesMarketIntent = (
  item: MarketListing | MarketBuyOrder,
  activeIntent: string,
  signalFor: (itemTemplateId: number) => MarketPriceSignal | null
) => {
  if (activeIntent === 'ALL') return true
  if (activeIntent === 'SUPPLY') return item.itemType === 'PILL'
  if (activeIntent === 'SKILL') return item.itemType === 'SKILL_MANUAL' || ('intentType' in item && item.intentType === 'SKILL')
  if ('intentType' in item) return item.intentType === activeIntent
  const signal = signalFor(item.itemTemplateId)
  if (activeIntent === 'ALCHEMY') return item.itemType === 'MATERIAL' || item.itemType === 'PILL'
  if (activeIntent === 'BREAKTHROUGH') return item.rarity !== 'COMMON' || signal?.signalText.includes('破境')
  if (activeIntent === 'SECT_BUILD') return signal?.signalText.includes('宗门') || item.itemType === 'MATERIAL'
  return true
}

export const priceText = (value: number | null | undefined) => value ? `${value}` : '-'
export const spiritStoneText = (value: number | null | undefined) => value ? `${value} 灵石` : '暂无'

export const marketSignalBadge = (signal: MarketPriceSignal) => {
  if (signal.signalText !== '参考估值') return signal.signalText
  if (signal.minListingUnitPrice !== null && signal.maxBuyOrderUnitPrice !== null) return '供需并存'
  if (signal.minListingUnitPrice !== null) return '仅有在售'
  if (signal.maxBuyOrderUnitPrice !== null) return '仅有求购'
  return '参考估值'
}

export const marketPriceSignalLine = (signal: MarketPriceSignal | null) => {
  if (!signal) return '行情读取中'
  return `卖 ${priceText(signal.minListingUnitPrice)} · 求 ${priceText(signal.maxBuyOrderUnitPrice)} · 成 ${priceText(signal.latestTradeUnitPrice)}`
}
