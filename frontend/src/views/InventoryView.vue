<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type InventoryItem, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatEffectType, formatItemType, formatRarity, formatRealm, formatRealmWithLevel } from '../utils/format'

const items = ref<InventoryItem[]>([])
const playerStore = usePlayerStore()
const player = playerStore.player
const activeType = ref('ALL')
const messages = ref<string[]>([])
const error = ref('')
const pendingSale = ref<InventoryItem | null>(null)

const tabs = [
  { key: 'ALL', label: '全部' },
  { key: 'PILL', label: '丹药' },
  { key: 'MATERIAL', label: '材料' },
  { key: 'EQUIPMENT', label: '装备' }
]

interface ParsedItemEffect {
  type: string
  label: string
}

interface EquipmentStats {
  slot: string
  hp: number
  mp: number
  attack: number
  defense: number
  score: number
}

const filteredItems = computed(() => {
  if (activeType.value === 'ALL') {
    return items.value
  }
  return items.value.filter((item) => item.itemType === activeType.value)
})
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const equippedTemplateIds = computed(() => new Set((player.value?.equipment || []).map((item) => item.itemTemplateId)))
const realmOrder: Record<string, number> = {
  QI_REFINING: 0,
  FOUNDATION: 1,
  GOLDEN_CORE: 2,
  NASCHANT_SOUL: 3
}

const realmLabel = (realm: string) => {
  return formatRealm(realm)
}

const meetsRealmRequirement = (item: InventoryItem) => {
  const playerRealm = player.value?.realm || 'QI_REFINING'
  return (realmOrder[playerRealm] ?? 0) >= (realmOrder[item.realmRequired] ?? 0)
}

const useDisabledReason = (item: InventoryItem) => {
  if (inCultivation.value) {
    return '闭关中不能使用物品'
  }
  if (item.itemType !== 'PILL') {
    return '该物品暂不能直接使用'
  }
  if (!meetsRealmRequirement(item)) {
    return `需要${realmLabel(item.realmRequired)}境界`
  }
  return ''
}

const itemEffects = (item: InventoryItem): ParsedItemEffect[] => {
  const effects: ParsedItemEffect[] = []
  try {
    const parsed = JSON.parse(item.effectJson) as { effects?: Array<{ type?: string; value?: number }>; slot?: string; hp?: number; mp?: number; attack?: number; defense?: number }
    if (item.itemType === 'EQUIPMENT') {
      if (parsed.attack) effects.push({ type: 'EQUIP_ATTACK', label: `攻击 +${parsed.attack}` })
      if (parsed.defense) effects.push({ type: 'EQUIP_DEFENSE', label: `防御 +${parsed.defense}` })
      if (parsed.hp) effects.push({ type: 'EQUIP_HP', label: `气血上限 +${parsed.hp}` })
      if (parsed.mp) effects.push({ type: 'EQUIP_MP', label: `灵力上限 +${parsed.mp}` })
      return effects.length > 0 ? effects : [{ type: 'NONE', label: '装备属性待鉴定' }]
    }
    for (const effect of parsed.effects || []) {
      const value = effect.value || 0
      switch (effect.type) {
        case 'HEAL_HP':
          effects.push({ type: 'HEAL_HP', label: `气血 +${value}` })
          break
        case 'RESTORE_MP':
          effects.push({ type: 'RESTORE_MP', label: `灵力 +${value}` })
          break
        case 'ADD_EXP':
          effects.push({ type: 'ADD_EXP', label: `修为 +${value}` })
          break
        case 'CLEAR_PILL_TOXIN':
          effects.push({ type: 'CLEAR_PILL_TOXIN', label: '清除丹毒' })
          break
        case 'REDUCE_PILL_TOXIN':
          effects.push({ type: 'REDUCE_PILL_TOXIN', label: `化解丹毒 ${value} 层` })
          break
        default:
          if (effect.type) {
            effects.push({ type: effect.type, label: formatEffectType(effect.type) })
          }
      }
    }
  } catch {
    effects.push({ type: 'INVALID', label: '效果配置异常' })
  }
  if (item.itemType === 'PILL' && !effects.some((effect) => effect.type.includes('PILL_TOXIN'))) {
    effects.push({ type: 'SIDE_EFFECT', label: '副作用：丹毒 +1' })
  }
  return effects.length > 0 ? effects : [{ type: 'NONE', label: '暂无直接效果' }]
}

const equipmentStats = (effectJson: string): EquipmentStats | null => {
  try {
    const parsed = JSON.parse(effectJson) as { slot?: string; hp?: number; mp?: number; attack?: number; defense?: number }
    const hp = parsed.hp || 0
    const mp = parsed.mp || 0
    const attack = parsed.attack || 0
    const defense = parsed.defense || 0
    return {
      slot: parsed.slot || '',
      hp,
      mp,
      attack,
      defense,
      score: attack * 8 + defense * 6 + hp * 2 + mp * 2
    }
  } catch {
    return null
  }
}

const equipmentComparison = (item: InventoryItem) => {
  if (item.itemType !== 'EQUIPMENT' || !player.value) {
    return null
  }
  const next = equipmentStats(item.effectJson)
  if (!next) {
    return null
  }
  const current = player.value.equipment.find((equipment) => equipment.slot === next.slot)
  const currentStats = current
    ? {
        hp: current.hpBonus,
        mp: current.mpBonus,
        attack: current.attackBonus,
        defense: current.defenseBonus,
        score: current.attackBonus * 8 + current.defenseBonus * 6 + current.hpBonus * 2 + current.mpBonus * 2
      }
    : { hp: 0, mp: 0, attack: 0, defense: 0, score: 0 }
  return {
    slot: next.slot,
    currentName: current?.name || '未穿戴',
    hp: next.hp - currentStats.hp,
    mp: next.mp - currentStats.mp,
    attack: next.attack - currentStats.attack,
    defense: next.defense - currentStats.defense,
    score: next.score - currentStats.score
  }
}

const signed = (value: number) => {
  if (value > 0) {
    return `+${value}`
  }
  return String(value)
}

const effectClass = (type: string) => ({
  heal: type === 'HEAL_HP',
  mana: type === 'RESTORE_MP',
  exp: type === 'ADD_EXP',
  equip: type.startsWith('EQUIP_'),
  cleanse: type.includes('PILL_TOXIN'),
  warning: type === 'SIDE_EFFECT',
  muted: type === 'NONE'
})

const slotLabel = (slot: string) => {
  const labels: Record<string, string> = {
    WEAPON: '法器',
    ARMOR: '护甲',
    TALISMAN: '护符',
    BOOTS: '步履'
  }
  return labels[slot] || slot
}

const formatEffectExpire = (expiresAt: string | null) => {
  if (!expiresAt) {
    return '常驻'
  }
  const remain = Math.max(0, new Date(expiresAt).getTime() - Date.now())
  const hours = Math.floor(remain / 3_600_000)
  const minutes = Math.ceil((remain % 3_600_000) / 60_000)
  if (hours <= 0) {
    return `${minutes} 分钟后消散`
  }
  return `${hours} 小时 ${minutes} 分钟后消散`
}

const load = async () => {
  error.value = ''
  try {
    const [profile, inventory] = await Promise.all([playerStore.refreshPlayer(), api.inventory()])
    playerStore.setPlayer(profile)
    items.value = inventory
  } catch (err) {
    error.value = err instanceof Error ? err.message : '背包加载失败'
  }
}

const useItem = async (item: InventoryItem) => {
  try {
    const result = await api.useItem(item.templateId, 1)
    playerStore.setPlayer(result.player)
    items.value = result.items
    messages.value.unshift(...result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '使用失败')
  }
}

const equipItem = async (item: InventoryItem) => {
  try {
    playerStore.setPlayer(await api.equipItem(item.templateId))
    items.value = await api.inventory()
    messages.value.unshift(`已穿戴 ${item.name}`)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '穿戴失败')
  }
}

const autoEquip = async () => {
  try {
    playerStore.setPlayer(await api.autoEquip())
    items.value = await api.inventory()
    messages.value.unshift('已自动穿戴当前背包中评分更高的装备')
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '自动穿戴失败')
  }
}

const sellItem = async (item: InventoryItem) => {
  try {
    const result = await api.sellItem(item.templateId, 1)
    playerStore.setPlayer(result.player)
    items.value = result.items
    messages.value.unshift(...result.messages)
    pendingSale.value = null
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '出售失败')
  }
}

const saleSummary = computed(() => {
  if (!pendingSale.value) {
    return ''
  }
  const quantityHint = pendingSale.value.quantity > 1 ? `背包中共有 ${pendingSale.value.quantity} 件，本次只出售 1 件。` : '本次将出售 1 件。'
  return `${quantityHint} 已穿戴装备不会出现在出售确认中。`
})

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>背包</strong>
    <span>{{ error || '丹药可直接使用，材料会在后续炼丹、打造系统中继续扩展。' }}</span>
  </section>

  <section class="work-grid inventory-layout">
    <article class="board-panel">
      <div class="panel-title">
        <h2>物品列表</h2>
        <span>{{ filteredItems.length }} 件</span>
      </div>

      <div class="tab-row">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          type="button"
          :class="{ active: activeType === tab.key }"
          @click="activeType = tab.key"
        >
          {{ tab.label }}
        </button>
        <button type="button" :disabled="inCultivation" :title="inCultivation ? '闭关中不能整理装备' : ''" @click="autoEquip">
          自动穿戴
        </button>
      </div>

      <div class="item-grid">
        <article v-for="item in filteredItems" :key="item.itemId" class="item-card">
          <div>
            <div class="item-tags">
              <span class="rarity-tag">{{ formatRarity(item.rarity) }}</span>
              <span class="realm-tag">{{ realmLabel(item.realmRequired) }}</span>
            </div>
            <h3>{{ item.name }}</h3>
            <p>{{ item.description }}</p>
          </div>
          <div class="effect-chip-list">
            <span v-for="effect in itemEffects(item)" :key="effect.type + effect.label" :class="effectClass(effect.type)">
              {{ effect.label }}
            </span>
            <span v-if="item.itemType === 'PILL'" class="limit">限制：{{ realmLabel(item.realmRequired) }}起</span>
            <span v-if="item.itemType === 'PILL' && !meetsRealmRequirement(item)" class="warning">境界不足</span>
          </div>
          <dl>
            <div>
              <dt>数量</dt>
              <dd>{{ item.quantity }}</dd>
            </div>
            <div>
              <dt>类型</dt>
              <dd>{{ formatItemType(item.itemType) }}</dd>
            </div>
            <div>
              <dt>来源</dt>
              <dd>{{ item.sourceText }}</dd>
            </div>
          </dl>
          <div v-if="equipmentComparison(item)" class="equipment-compare">
            <strong>{{ slotLabel(equipmentComparison(item)!.slot) }} · 对比 {{ equipmentComparison(item)!.currentName }}</strong>
            <span>评分 {{ signed(equipmentComparison(item)!.score) }}</span>
            <span>攻 {{ signed(equipmentComparison(item)!.attack) }} / 防 {{ signed(equipmentComparison(item)!.defense) }}</span>
            <span>气血 {{ signed(equipmentComparison(item)!.hp) }} / 灵力 {{ signed(equipmentComparison(item)!.mp) }}</span>
          </div>
          <button
            v-if="item.itemType === 'EQUIPMENT'"
            type="button"
            :disabled="inCultivation || equippedTemplateIds.has(item.templateId)"
            :title="inCultivation ? '闭关中不能穿戴装备' : equippedTemplateIds.has(item.templateId) ? '已穿戴' : ''"
            @click="equipItem(item)"
          >
            {{ equippedTemplateIds.has(item.templateId) ? '已穿戴' : '穿戴' }}
          </button>
          <button
            v-if="item.itemType === 'EQUIPMENT'"
            type="button"
            class="secondary-action"
            :disabled="inCultivation"
            :title="inCultivation ? '闭关中不能出售装备' : ''"
            @click="pendingSale = item"
          >
            出售
          </button>
          <button v-else type="button" :disabled="Boolean(useDisabledReason(item))" :title="useDisabledReason(item)" @click="useItem(item)">
            {{ useDisabledReason(item) || '使用' }}
          </button>
        </article>
      </div>
    </article>

    <aside class="activity-panel">
      <div class="panel-title">
        <h2>角色状态</h2>
        <span>{{ player ? formatRealmWithLevel(player.realm, player.realmLevel) : '未加载' }}</span>
      </div>
      <div v-if="player" class="resource-list">
        <div><span>气血</span><strong>{{ player.hp }} / {{ player.maxHp }}</strong></div>
        <div><span>灵力</span><strong>{{ player.mp }} / {{ player.maxMp }}</strong></div>
        <div><span>攻击</span><strong>{{ player.attack }}</strong></div>
        <div><span>防御</span><strong>{{ player.defense }}</strong></div>
        <div><span>战力</span><strong>{{ player.powerScore }}</strong></div>
        <div><span>修为</span><strong>{{ player.exp }}</strong></div>
        <div><span>灵石</span><strong>{{ player.spiritStone }}</strong></div>
      </div>
      <ol v-if="player?.equipment.length" class="message-list compact status-effect-list">
        <li v-for="equipment in player.equipment" :key="equipment.id">
          <strong>{{ slotLabel(equipment.slot) }} · {{ equipment.name }}</strong>
          <span>攻 +{{ equipment.attackBonus }} / 防 +{{ equipment.defenseBonus }} / 气血 +{{ equipment.hpBonus }} / 灵力 +{{ equipment.mpBonus }}</span>
        </li>
      </ol>
      <ol v-if="player?.statusEffects.length" class="message-list compact status-effect-list">
        <li v-for="effect in player.statusEffects" :key="effect.code">
          <strong>{{ effect.name }} x{{ effect.stackCount }}</strong>
          <span>{{ formatEffectType(effect.type) }} · {{ formatEffectExpire(effect.expiresAt) }}</span>
        </li>
      </ol>
      <ol class="message-list">
        <li v-for="message in messages" :key="message">{{ message }}</li>
      </ol>
    </aside>
  </section>

  <div v-if="pendingSale" class="modal-backdrop" @click.self="pendingSale = null">
    <article class="modal-panel">
      <div class="panel-title">
        <h2>确认出售</h2>
        <span>{{ formatRarity(pendingSale.rarity) }}</span>
      </div>
      <p class="modal-copy">确认出售 {{ pendingSale.name }}？{{ saleSummary }}</p>
      <div v-if="equipmentComparison(pendingSale)" class="equipment-compare">
        <strong>{{ slotLabel(equipmentComparison(pendingSale)!.slot) }} · 对比 {{ equipmentComparison(pendingSale)!.currentName }}</strong>
        <span>评分 {{ signed(equipmentComparison(pendingSale)!.score) }}</span>
        <span>攻 {{ signed(equipmentComparison(pendingSale)!.attack) }} / 防 {{ signed(equipmentComparison(pendingSale)!.defense) }}</span>
        <span>气血 {{ signed(equipmentComparison(pendingSale)!.hp) }} / 灵力 {{ signed(equipmentComparison(pendingSale)!.mp) }}</span>
      </div>
      <div class="inline-actions modal-actions">
        <button type="button" class="link-button" @click="pendingSale = null">取消</button>
        <button type="button" class="small-button danger-action" :disabled="inCultivation" @click="sellItem(pendingSale)">确认出售 1 件</button>
      </div>
    </article>
  </div>
</template>
