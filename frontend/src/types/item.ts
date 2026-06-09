import type { ItemCatalogSource } from '../services/api'

export interface ItemDetail {
  itemTemplateId?: number
  templateId?: number
  code: string
  name: string
  itemType: string
  rarity: string
  realmRequired?: string
  sources?: ItemCatalogSource[]
  description?: string
  effectJson?: string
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
