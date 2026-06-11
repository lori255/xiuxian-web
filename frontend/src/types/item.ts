import type { ItemCatalogSource, ItemSource, ItemUsage } from '../services/api'

export interface EffectPreviewItem {
  effectType: string
  statKey: string | null
  targetCode: string | null
  value: number
  percent: boolean
  label: string
}

export interface ItemDetail {
  id?: number | string
  itemTemplateId?: number
  templateId?: number
  code: string
  name: string
  type?: string
  typeName?: string
  itemType: string
  rarity: string
  rarityName?: string
  realmRequired?: string
  realmName?: string
  sources?: ItemCatalogSource[]
  detailSources?: ItemSource[]
  usages?: ItemUsage[]
  description?: string
  effectPreview?: EffectPreviewItem[]
  effectText?: string
  pillToxinPerUse?: number
  quantity?: number
  estimateUnitPrice?: number
  maxUnitPrice?: number
  buyPrice?: number
  sellPrice?: number
  unitPrice?: number
  totalPrice?: number
  costContribution?: number
}
