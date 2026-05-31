import type { LocationQuery, LocationQueryRaw } from 'vue-router'

export type MaterialIntentType = 'profession-material' | 'breakthrough-material'

export interface MaterialIntent {
  type: MaterialIntentType
  material: string
  materialName: string
  recipe: string
  recipeName: string
  source: string
  originLabel: string
  intentType: 'ALCHEMY' | 'BREAKTHROUGH'
  fallbackText: string
  quantity: number
}

const queryValue = (value: LocationQuery[string]) => typeof value === 'string' ? value : ''

const isMaterialIntentType = (value: string): value is MaterialIntentType => {
  return value === 'profession-material' || value === 'breakthrough-material'
}

export const buildMaterialIntentQuery = (intent: {
  type: MaterialIntentType
  material: string
  materialName: string
  recipe?: string
  recipeName?: string
  source?: string
  need?: number
}): LocationQueryRaw => ({
  intent: intent.type,
  material: intent.material,
  materialName: intent.materialName,
  recipe: intent.recipe || '',
  recipeName: intent.recipeName || '',
  source: intent.source || '',
  need: intent.need ? String(Math.max(1, intent.need)) : ''
})

export const readMaterialIntent = (query: LocationQuery): MaterialIntent | null => {
  const type = queryValue(query.intent)
  if (!isMaterialIntentType(type)) return null
  const materialName = queryValue(query.materialName)
  const material = queryValue(query.material)
  if (!materialName && !material) return null
  const need = Number.parseInt(queryValue(query.need), 10)
  const isBreakthrough = type === 'breakthrough-material'
  return {
    type,
    material,
    materialName: materialName || material,
    recipe: queryValue(query.recipe),
    recipeName: queryValue(query.recipeName),
    source: queryValue(query.source),
    originLabel: isBreakthrough ? '来自破境缺口' : '来自副业缺口',
    intentType: isBreakthrough ? 'BREAKTHROUGH' : 'ALCHEMY',
    fallbackText: isBreakthrough ? '补齐破境材料' : '用于当前选中配方',
    quantity: Number.isFinite(need) ? Math.max(1, need) : 1
  }
}
