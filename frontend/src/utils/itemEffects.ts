import { formatCode, formatEffectType } from './format'

export type ItemEffectTone = 'plain' | 'good' | 'warning' | 'power'

export interface ItemEffectChip {
  label: string
  tone: ItemEffectTone
}

const slotLabels: Record<string, string> = {
  WEAPON: '武器',
  ARMOR: '法袍',
  TALISMAN: '护符',
  BOOTS: '步履'
}

const battleSupplyLabels: Record<string, string> = {
  RETREAT_GUARD: '斗法撤退护符'
}

const numberValue = (value: unknown) => typeof value === 'number' && Number.isFinite(value) ? value : null
const stringValue = (value: unknown) => typeof value === 'string' ? value : ''

const parseEffectJson = (effectJson: string | null | undefined) => {
  try {
    return JSON.parse(effectJson || '{}') as Record<string, unknown>
  } catch {
    return null
  }
}

export const itemEffectChips = (
  effectJson: string | null | undefined,
  itemType: string | null | undefined,
  pillToxinPerUse = 0,
  itemCode?: string | null
): ItemEffectChip[] => {
  const parsed = parseEffectJson(effectJson)
  if (!parsed) return [{ label: '效果待辨', tone: 'warning' }]

  const chips: ItemEffectChip[] = []
  const effects = Array.isArray(parsed.effects) ? parsed.effects : []
  for (const rawEffect of effects) {
    if (!rawEffect || typeof rawEffect !== 'object') continue
    const effect = rawEffect as Record<string, unknown>
    const type = stringValue(effect.type)
    const value = numberValue(effect.value)
    if (type === 'HEAL_HP' && value != null) chips.push({ label: `气血 +${value}%`, tone: 'good' })
    else if (type === 'RESTORE_MP' && value != null) chips.push({ label: `灵力 +${value}%`, tone: 'good' })
    else if (type === 'ADD_EXP' && value != null) chips.push({ label: `修为 +${value}`, tone: 'power' })
    else if (type === 'CLEAR_PILL_TOXIN') chips.push({ label: '清丹毒', tone: 'warning' })
    else if (type === 'REDUCE_PILL_TOXIN' && value != null) chips.push({ label: `化丹毒 ${value} 层`, tone: 'warning' })
    else if (type === 'UNLOCK_SKILL') {
      const skillCode = stringValue(effect.skillCode) || stringValue(effect.skill) || stringValue(effect.code) || manualSkillCode(itemCode)
      const skillName = skillCode ? formatCode(skillCode, '') : ''
      chips.push({ label: skillName ? `领悟功法：${skillName}` : '领悟功法', tone: 'power' })
    }
    else if (type) chips.push({ label: formatEffectType(type), tone: 'plain' })
  }

  const slot = stringValue(parsed.slot)
  if (slot) chips.push({ label: slotLabels[slot] || slot, tone: 'plain' })

  const statFields: Array<[string, string, ItemEffectTone]> = [
    ['hp', '气血', 'good'],
    ['mp', '灵力', 'good'],
    ['attack', '攻击', 'power'],
    ['defense', '防御', 'good']
  ]
  for (const [field, label, tone] of statFields) {
    const value = numberValue(parsed[field])
    if (value != null && value > 0) chips.push({ label: `${label} +${value}`, tone })
  }

  const battleSupply = stringValue(parsed.battleSupply)
  if (battleSupply) chips.push({ label: battleSupplyLabels[battleSupply] || battleSupply, tone: 'warning' })

  if (itemType === 'PILL' && pillToxinPerUse > 0) {
    chips.push({ label: `丹毒 +${pillToxinPerUse}`, tone: 'warning' })
  }

  if (chips.length === 0) {
    return [{ label: itemType === 'MATERIAL' ? '无直接效果' : '效果未明', tone: 'plain' }]
  }
  return chips
}

const manualSkillCode = (itemCode: string | null | undefined) => {
  const code = stringValue(itemCode)
  return code.startsWith('SKILL_MANUAL_') ? code.slice('SKILL_MANUAL_'.length) : ''
}
