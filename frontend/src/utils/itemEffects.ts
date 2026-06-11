import { formatCode } from './format'
import type { EffectPreviewItem } from '../types/item'

export type ItemEffectTone = 'plain' | 'good' | 'warning' | 'power'

export interface ItemEffectChip {
  label: string
  tone: ItemEffectTone
}

const toneForEffectType = (effectType: string): ItemEffectTone => {
  switch (effectType) {
    case 'HEAL_HP':
    case 'RESTORE_MP':
      return 'good'
    case 'ADD_EXP':
    case 'UNLOCK_SKILL':
      return 'power'
    case 'CLEAR_PILL_TOXIN':
    case 'REDUCE_PILL_TOXIN':
    case 'BATTLE_SUPPLY':
      return 'warning'
    case 'STAT_BONUS':
      return 'good'
    default:
      return 'plain'
  }
}

export const itemEffectChips = (
  effectPreview: EffectPreviewItem[] | null | undefined,
  itemType: string | null | undefined,
  pillToxinPerUse = 0,
  itemCode?: string | null
): ItemEffectChip[] => {
  const chips: ItemEffectChip[] = []
  
  if (effectPreview && effectPreview.length > 0) {
    for (const preview of effectPreview) {
      let label = preview.label
      if (preview.effectType === 'UNLOCK_SKILL' && itemCode?.startsWith('SKILL_MANUAL_')) {
        const skillCode = itemCode.slice('SKILL_MANUAL_'.length)
        const skillName = formatCode(skillCode, '')
        if (skillName) label = `领悟功法：${skillName}`
      }
      chips.push({
        label,
        tone: toneForEffectType(preview.effectType)
      })
    }
  }

  if (itemType === 'PILL' && pillToxinPerUse > 0) {
    chips.push({ label: `丹毒 +${pillToxinPerUse}`, tone: 'warning' })
  }

  if (chips.length === 0) {
    return [{ label: itemType === 'MATERIAL' ? '无直接效果' : '效果未明', tone: 'plain' }]
  }

  return chips
}
