<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { api, type InventoryItem, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatEffectType, formatItemType, formatRarity, formatRealm, formatRealmWithLevel } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Tabs from '../components/Tabs.vue'
import Modal from '../components/Modal.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'

const items = ref<InventoryItem[]>([])
const playerStore = usePlayerStore()
const player = playerStore.player
const activeType = ref('ALL')
const messages = ref<string[]>([])
const error = ref('')
const pendingSale = ref<InventoryItem | null>(null)
const loading = ref(true)
const actingItemId = ref<number | null>(null)

const tabs = [
  { key: 'ALL', label: '全部储物' },
  { key: 'PILL', label: '丹药' },
  { key: 'MATERIAL', label: '材料' },
  { key: 'EQUIPMENT', label: '法器' }
]

interface ParsedItemEffect { type: string; label: string }
interface EquipmentStats { slot: string; hp: number; mp: number; attack: number; defense: number; score: number }

const filteredItems = computed(() => {
  if (activeType.value === 'ALL') return items.value
  return items.value.filter((item) => item.itemType === activeType.value)
})

const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const equippedTemplateIds = computed(() => new Set((player.value?.equipment || []).map((item) => item.itemTemplateId)))
const realmOrder: Record<string, number> = { QI_REFINING: 0, FOUNDATION: 1, GOLDEN_CORE: 2, NASCHANT_SOUL: 3 }

const realmLabel = (realm: string) => formatRealm(realm)

const meetsRealmRequirement = (item: InventoryItem) => {
  const playerRealm = player.value?.realm || 'QI_REFINING'
  return (realmOrder[playerRealm] ?? 0) >= (realmOrder[item.realmRequired] ?? 0)
}

const useDisabledReason = (item: InventoryItem) => {
  if (actingItemId.value === item.itemId) return '处理中'
  if (inCultivation.value) return '闭关中'
  if (item.itemType !== 'PILL') return '不可用'
  if (!meetsRealmRequirement(item)) return `需${realmLabel(item.realmRequired)}`
  return ''
}

const equipDisabledReason = (item: InventoryItem) => {
  if (actingItemId.value === item.itemId) return '处理中'
  if (inCultivation.value) return '闭关中不能穿戴'
  if (equippedTemplateIds.value.has(item.templateId)) return '已穿戴'
  return ''
}

const sellDisabledReason = (item: InventoryItem) => {
  if (actingItemId.value === item.itemId) return '处理中'
  if (inCultivation.value) return '闭关中不能出售'
  return ''
}

const autoEquipDisabledReason = computed(() => {
  if (loading.value) return '储物袋加载中'
  if (inCultivation.value) return '闭关中不能换装'
  if (!items.value.some((item) => item.itemType === 'EQUIPMENT')) return '暂无可穿戴法器'
  return ''
})

const itemEffects = (item: InventoryItem): ParsedItemEffect[] => {
  const effects: ParsedItemEffect[] = []
  try {
    const parsed = JSON.parse(item.effectJson) as any
    if (item.itemType === 'EQUIPMENT') {
      if (parsed.attack) effects.push({ type: 'EQUIP_ATTACK', label: `攻 +${parsed.attack}` })
      if (parsed.defense) effects.push({ type: 'EQUIP_DEFENSE', label: `防 +${parsed.defense}` })
      if (parsed.hp) effects.push({ type: 'EQUIP_HP', label: `血 +${parsed.hp}` })
      if (parsed.mp) effects.push({ type: 'EQUIP_MP', label: `灵 +${parsed.mp}` })
      return effects.length > 0 ? effects : [{ type: 'NONE', label: '未鉴定' }]
    }
    for (const effect of parsed.effects || []) {
      const value = effect.value || 0
      switch (effect.type) {
        case 'HEAL_HP': effects.push({ type: 'HEAL_HP', label: `气血 +${value}` }); break
        case 'RESTORE_MP': effects.push({ type: 'RESTORE_MP', label: `灵力 +${value}` }); break
        case 'ADD_EXP': effects.push({ type: 'ADD_EXP', label: `修为 +${value}` }); break
        case 'CLEAR_PILL_TOXIN': effects.push({ type: 'CLEAR_PILL_TOXIN', label: '清丹毒' }); break
        case 'REDUCE_PILL_TOXIN': effects.push({ type: 'REDUCE_PILL_TOXIN', label: `化丹毒 ${value} 层` }); break
        default: if (effect.type) effects.push({ type: effect.type, label: formatEffectType(effect.type) })
      }
    }
  } catch { effects.push({ type: 'INVALID', label: '异常' }) }
  if (item.itemType === 'PILL' && !effects.some((e) => e.type.includes('PILL_TOXIN'))) effects.push({ type: 'SIDE_EFFECT', label: '丹毒 +1' })
  return effects.length > 0 ? effects : [{ type: 'NONE', label: '无效果' }]
}

const equipmentStats = (effectJson: string): EquipmentStats | null => {
  try {
    const parsed = JSON.parse(effectJson) as any
    const hp = parsed.hp || 0, mp = parsed.mp || 0, attack = parsed.attack || 0, defense = parsed.defense || 0
    return { slot: parsed.slot || '', hp, mp, attack, defense, score: attack * 8 + defense * 6 + hp * 2 + mp * 2 }
  } catch { return null }
}

const equipmentComparison = (item: InventoryItem) => {
  if (item.itemType !== 'EQUIPMENT' || !player.value) return null
  const next = equipmentStats(item.effectJson)
  if (!next) return null
  const current = player.value.equipment.find((eq) => eq.slot === next.slot)
  const currentStats = current
    ? { hp: current.hpBonus, mp: current.mpBonus, attack: current.attackBonus, defense: current.defenseBonus, score: current.attackBonus * 8 + current.defenseBonus * 6 + current.hpBonus * 2 + current.mpBonus * 2 }
    : { hp: 0, mp: 0, attack: 0, defense: 0, score: 0 }
  return {
    slot: next.slot, currentName: current?.name || '未穿戴',
    hp: next.hp - currentStats.hp, mp: next.mp - currentStats.mp,
    attack: next.attack - currentStats.attack, defense: next.defense - currentStats.defense, score: next.score - currentStats.score
  }
}

const signed = (val: number) => val > 0 ? `+${val}` : String(val)

const slotLabel = (slot: string) => {
  const labels: Record<string, string> = { WEAPON: '法器', ARMOR: '护甲', TALISMAN: '护符', BOOTS: '步履' }
  return labels[slot] || slot
}

const load = async () => {
  error.value = ''
  loading.value = true
  try {
    const [profile, inventory] = await Promise.all([playerStore.refreshPlayer(), api.inventory()])
    playerStore.setPlayer(profile)
    items.value = inventory
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  } finally {
    loading.value = false
  }
}

const useItem = async (item: InventoryItem) => {
  actingItemId.value = item.itemId
  try {
    const result = await api.useItem(item.templateId, 1)
    playerStore.setPlayer(result.player)
    items.value = result.items
    messages.value.unshift(...result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '使用失败')
  } finally {
    actingItemId.value = null
  }
}

const equipItem = async (item: InventoryItem) => {
  actingItemId.value = item.itemId
  try {
    playerStore.setPlayer(await api.equipItem(item.templateId))
    items.value = await api.inventory()
    messages.value.unshift(`已穿戴 ${item.name}`)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '穿戴失败')
  } finally {
    actingItemId.value = null
  }
}

const autoEquip = async () => {
  actingItemId.value = -1
  try {
    playerStore.setPlayer(await api.autoEquip())
    items.value = await api.inventory()
    messages.value.unshift('已自动穿戴评分更高的装备')
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '自动穿戴失败')
  } finally {
    actingItemId.value = null
  }
}

const sellItem = async (item: InventoryItem) => {
  actingItemId.value = item.itemId
  try {
    const result = await api.sellItem(item.templateId, 1)
    playerStore.setPlayer(result.player)
    items.value = result.items
    messages.value.unshift(...result.messages)
    pendingSale.value = null
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '出售失败')
  } finally {
    actingItemId.value = null
  }
}

const itemTooltip = (item: InventoryItem) => {
  return `${item.description}\n限制：${realmLabel(item.realmRequired)}\n来源：${item.sourceText}`
}

const handleInventoryUpdated = () => {
  void load()
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:inventory-updated', handleInventoryUpdated)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:inventory-updated', handleInventoryUpdated)
})
</script>

<template>
  <SplitLayout :error="error" narrow-title="修士状态">
    <template #aside>

        <div v-if="player" class="flex-col gap-2">
          <InfoRow label="战力" :value="player.powerScore" value-color="var(--color-warning)" />
          <InfoRow label="气血" :value="`${player.hp} / ${player.maxHp}`" />
          <InfoRow label="灵力" :value="`${player.mp} / ${player.maxMp}`" />
          <InfoRow label="灵石" :value="player.spiritStone" />
        </div>

        <h3 class="text-label" style="margin-top: 16px;">储物日志</h3>
        <div class="scroll-area text-flow">
          <div v-for="(msg, index) in messages" :key="index" class="text-row" style="font-size: 13px; opacity: 0.8;">
            <span class="text-label">·</span>
            <span>{{ msg }}</span>
          </div>
        </div>
      </template>

      <template #default>
        <div class="flex-row items-center justify-between" style="margin-bottom: 16px;">
          <Tabs :tabs="tabs" v-model="activeType" :border="false" style="margin-bottom: 0;" />
          <button class="btn btn-ghost btn-small" :disabled="Boolean(autoEquipDisabledReason)" :title="autoEquipDisabledReason" @click="autoEquip">
            {{ actingItemId === -1 ? '换装中' : '一键换装' }}
          </button>
        </div>

        <hr style="margin-top: 0;" />

        <div class="scroll-area text-flow">
          <div v-if="loading" class="state-panel">
            <strong>正在整理储物袋</strong>
            <span>读取物品、装备和可用状态。</span>
          </div>

          <ListItem v-for="item in filteredItems" v-else :key="item.itemId" style="margin-bottom: 12px;">
            <div class="flex-row items-center gap-4" style="flex: 1;">
              <!-- 数量与名称 -->
              <div class="flex-col gap-1" style="min-width: 180px;">
                <div class="text-row items-center">
                  <span class="text-label" style="width: 32px; text-align: right; margin-right: 8px;">x{{ item.quantity }}</span>
                  <span class="text-value has-tooltip" v-tooltip="itemTooltip(item)">{{ item.name }}</span>
                  <span class="tag" style="margin-left: 8px;">{{ formatRarity(item.rarity) }}</span>
                </div>
              </div>

              <!-- 效果摘要 -->
              <div class="flex-row gap-2 flex-wrap" style="flex: 1;">
                <span v-for="effect in itemEffects(item)" :key="effect.type + effect.label" class="tag" style="background: transparent; border: 1px solid var(--color-border); color: var(--color-text);">
                  {{ effect.label }}
                </span>

                <!-- 装备对比提示 -->
                <span v-if="equipmentComparison(item)" class="tag" :class="equipmentComparison(item)!.score > 0 ? 'tag-success' : 'tag-danger'" style="margin-left: auto;">
                  评分对比: {{ signed(equipmentComparison(item)!.score) }}
                </span>
              </div>

              <!-- 交互按钮 -->
              <div class="flex-row gap-2">
                <button v-if="item.itemType === 'EQUIPMENT'" class="btn btn-small btn-primary"
                        :disabled="Boolean(equipDisabledReason(item))"
                        :title="equipDisabledReason(item)"
                        @click="equipItem(item)">
                  {{ equipDisabledReason(item) || '穿戴' }}
                </button>
                <button v-if="item.itemType === 'EQUIPMENT'" class="btn btn-small btn-danger"
                        :disabled="Boolean(sellDisabledReason(item))"
                        :title="sellDisabledReason(item)"
                        @click="pendingSale = item">出售</button>
                <button v-if="item.itemType === 'PILL'" class="btn btn-small btn-ghost"
                        :disabled="Boolean(useDisabledReason(item))"
                        :title="useDisabledReason(item)"
                        @click="useItem(item)">
                  {{ useDisabledReason(item) || '使用' }}
                </button>
              </div>
            </div>
          </ListItem>

          <div v-if="!loading && filteredItems.length === 0" class="state-panel">
            <strong>{{ activeType === 'ALL' ? '储物袋空空如也' : '当前分类暂无物品' }}</strong>
            <span>可通过探索、战斗、坊市交易或宗门兑换获得物品。</span>
          </div>
        </div>
      </template>
  </SplitLayout>

  <!-- 弹窗：出售确认 -->
  <Modal v-if="pendingSale" :show="true" @update:show="pendingSale = null" title="出售法器">
    <span class="text-label">将要出售：{{ pendingSale.name }}（品质：{{ formatRarity(pendingSale.rarity) }}）</span>

    <div v-if="equipmentComparison(pendingSale)" class="flex-col gap-2" style="margin-top: 16px;">
      <InfoRow label="对比当前" :value="equipmentComparison(pendingSale)!.currentName" />
      <InfoRow label="评分差值" :value="signed(equipmentComparison(pendingSale)!.score)" />
      <InfoRow label="攻防差异" :value="`攻 ${signed(equipmentComparison(pendingSale)!.attack)} / 防 ${signed(equipmentComparison(pendingSale)!.defense)}`" />
    </div>

    <template #footer>
      <button class="btn btn-ghost" @click="pendingSale = null">再想想</button>
      <button class="btn btn-danger" :disabled="Boolean(sellDisabledReason(pendingSale!))" :title="sellDisabledReason(pendingSale!)" @click="sellItem(pendingSale!)">
        {{ actingItemId === pendingSale.itemId ? '出售中' : '确认出售 1 件' }}
      </button>
    </template>
  </Modal>
</template>
