<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { api, type InventoryItem } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { addXiuxianEventListener, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatEffectType, formatItemType, formatRarity, formatRealm, formatSources } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import InfoRow from '../components/InfoRow.vue'
import CompactLog from '../components/CompactLog.vue'
import PrimaryActionPanel from '../components/PrimaryActionPanel.vue'
import SkeletonBlock from '../components/SkeletonBlock.vue'

const items = ref<InventoryItem[]>([])
const playerStore = usePlayerStore()
const player = playerStore.player
const router = useRouter()
const activeType = ref('ALL')
const messages = ref<string[]>([])
const error = ref('')
const pendingSale = ref<InventoryItem | null>(null)
const loading = ref(true)
const actingItemId = ref<number | null>(null)

const inventoryModes = [
  { key: 'ALL', label: '全部收获', description: '先看整备台给出的去向，再处理列表里的具体物品。' },
  { key: 'READY', label: '战斗可用', description: '丹药优先服务斗法、秘境、探索和破境前恢复；功法书用于补齐构筑。' },
  { key: 'CRAFT', label: '炼制材料', description: '材料进入副业，也可以对照坊市求购和宗门建设需求。' },
  { key: 'TRADE', label: '可交易', description: '多余丹药、材料和功法书进入坊市，换成灵石或补齐缺口。' },
  { key: 'GEAR', label: '法器整备', description: '先换装提升战力，低评分法器再考虑出售。' }
]

const tradeableTypes = new Set(['PILL', 'MATERIAL', 'SKILL_MANUAL'])
const usableTypes = new Set(['PILL', 'SKILL_MANUAL'])

interface ParsedItemEffect { type: string; label: string }
interface EquipmentStats { slot: string; hp: number; mp: number; attack: number; defense: number; score: number }

const filteredItems = computed(() => {
  if (activeType.value === 'ALL') return items.value
  if (activeType.value === 'READY') return items.value.filter((item) => usableTypes.has(item.itemType))
  if (activeType.value === 'CRAFT') return items.value.filter((item) => item.itemType === 'MATERIAL')
  if (activeType.value === 'TRADE') return items.value.filter((item) => tradeableTypes.has(item.itemType))
  if (activeType.value === 'GEAR') return items.value.filter((item) => item.itemType === 'EQUIPMENT')
  return items.value
})

const pillCount = computed(() => items.value.filter((item) => item.itemType === 'PILL').reduce((sum, item) => sum + item.quantity, 0))
const materialCount = computed(() => items.value.filter((item) => item.itemType === 'MATERIAL').reduce((sum, item) => sum + item.quantity, 0))
const equipmentCount = computed(() => items.value.filter((item) => item.itemType === 'EQUIPMENT').reduce((sum, item) => sum + item.quantity, 0))
const manualCount = computed(() => items.value.filter((item) => item.itemType === 'SKILL_MANUAL').reduce((sum, item) => sum + item.quantity, 0))
const tradeableCount = computed(() => items.value.filter((item) => tradeableTypes.has(item.itemType) && item.quantity > 0).length)
const upgradeEquipmentCount = computed(() => items.value.filter((item) => (equipmentComparison(item)?.score || 0) > 0).length)

const activeInventoryMode = computed(() => inventoryModes.find((mode) => mode.key === activeType.value) || inventoryModes[0])

const inventoryFlowChips = computed(() => [
  primaryPreparation.value.label,
  `丹药 ${pillCount.value}`,
  `材料 ${materialCount.value}`,
  `功法书 ${manualCount.value}`,
  `法器 ${equipmentCount.value}`
])

const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const hpRatio = computed(() => player.value && player.value.maxHp > 0 ? player.value.hp / player.value.maxHp : 1)
const mpRatio = computed(() => player.value && player.value.maxMp > 0 ? player.value.mp / player.value.maxMp : 1)
const needsRecovery = computed(() => hpRatio.value < 0.55 || mpRatio.value < 0.55)
const equippedTemplateIds = computed(() => new Set((player.value?.equipment || []).map((item) => item.itemTemplateId)))
const realmOrder: Record<string, number> = { QI_REFINING: 0, FOUNDATION: 1, GOLDEN_CORE: 2, NASCHANT_SOUL: 3 }

const primaryPreparation = computed(() => {
  if (inCultivation.value) {
    return {
      label: '行动锁定',
      title: '闭关中先回洞府',
      description: '闭关状态下不能服丹、换装或出售。先回洞府出关，再处理收获。',
      action: '回洞府',
      route: '/',
      mode: 'ALL',
      command: 'route'
    }
  }
  if (upgradeEquipmentCount.value > 0) {
    return {
      label: '法器优先',
      title: `${upgradeEquipmentCount.value} 件法器可提升战力`,
      description: '探索和斗法后的法器先转成战力，再决定是否进入下一场战斗。',
      action: actingItemId.value === -1 ? '换装中' : '一键换装',
      route: '/character',
      mode: 'GEAR',
      command: 'auto-equip'
    }
  }
  if (needsRecovery.value && pillCount.value > 0) {
    return {
      label: '状态恢复',
      title: '先用丹药补齐气血灵力',
      description: '当前状态偏低，先筛出丹药处理，再回世界选择敌踪、核心或资源地标。',
      action: '筛选丹药',
      route: '/world?intent=PREPARE',
      mode: 'READY',
      command: 'filter'
    }
  }
  if (materialCount.value > 0) {
    return {
      label: '材料转化',
      title: `${materialCount.value} 件材料待炼制`,
      description: '材料不应停在背包里，优先转成丹药、符箓或其它下一轮补给。',
      action: '去副业',
      route: '/professions',
      mode: 'CRAFT',
      command: 'route'
    }
  }
  if (manualCount.value > 0) {
    return {
      label: '功法补齐',
      title: `${manualCount.value} 本功法书可处理`,
      description: '功法书使用后可习得对应功法，重复或暂时不用的玉简可以进入坊市流通。',
      action: '筛选功法书',
      route: '/skills',
      mode: 'READY',
      command: 'filter'
    }
  }
  if (tradeableCount.value > 0) {
    return {
      label: '可交易',
      title: `${tradeableCount.value} 类物品可流转`,
      description: '多余丹药、材料和功法书可以去坊市换灵石，或反向补齐破境、炼制和构筑缺口。',
      action: '看行情',
      route: '/market',
      mode: 'TRADE',
      command: 'route'
    }
  }
  return {
    label: '继续获取',
    title: '背包没有明确瓶颈',
    description: '当前整备压力不高，可以回世界选择地标，继续探索、斗法或秘境。',
    action: '回世界',
    route: '/world',
    mode: 'ALL',
    command: 'route'
  }
})

const realmLabel = (realm: string) => formatRealm(realm)

const meetsRealmRequirement = (item: InventoryItem) => {
  const playerRealm = player.value?.realm || 'QI_REFINING'
  return (realmOrder[playerRealm] ?? 0) >= (realmOrder[item.realmRequired] ?? 0)
}

const useDisabledReason = (item: InventoryItem) => {
  if (actingItemId.value === item.itemId) return '处理中'
  if (inCultivation.value) return '闭关中'
  if (!usableTypes.has(item.itemType)) return '不可用'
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
        case 'HEAL_HP': effects.push({ type: 'HEAL_HP', label: `气血 +${value}%` }); break
        case 'RESTORE_MP': effects.push({ type: 'RESTORE_MP', label: `灵力 +${value}%` }); break
        case 'ADD_EXP': effects.push({ type: 'ADD_EXP', label: `修为 +${value}` }); break
        case 'CLEAR_PILL_TOXIN': effects.push({ type: 'CLEAR_PILL_TOXIN', label: '清丹毒' }); break
        case 'REDUCE_PILL_TOXIN': effects.push({ type: 'REDUCE_PILL_TOXIN', label: `化丹毒 ${value} 层` }); break
        case 'UNLOCK_SKILL': effects.push({ type: 'UNLOCK_SKILL', label: '领悟功法' }); break
        default: if (effect.type) effects.push({ type: effect.type, label: formatEffectType(effect.type) })
      }
    }
  } catch { effects.push({ type: 'INVALID', label: '异常' }) }
  if (item.itemType === 'PILL' && !effects.some((e) => e.type.includes('PILL_TOXIN'))) {
    const toxin = item.pillToxinPerUse ?? 0
    effects.push(toxin > 0
      ? { type: 'SIDE_EFFECT', label: `丹毒 +${toxin}` }
      : { type: 'SIDE_EFFECT', label: '无丹毒' })
  }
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

const itemToneClass = (item: InventoryItem) => `inventory-item-card--${item.itemType.toLowerCase()}`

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

const handlePrimaryPreparation = async () => {
  const command = primaryPreparation.value
  if (command.command === 'auto-equip') {
    await autoEquip()
    return
  }
  if (command.command === 'filter') {
    activeType.value = command.mode
    return
  }
  await router.push(command.route)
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
  return `${item.description}\n限制：${realmLabel(item.realmRequired)}\n来源：${formatSources(item.sources)}`
}

const handleInventoryUpdated = () => {
  void load()
}

onMounted(() => {
  load()
  addXiuxianEventListener(xiuxianEvents.inventoryUpdated, handleInventoryUpdated)
})

onUnmounted(() => {
  removeXiuxianEventListener(xiuxianEvents.inventoryUpdated, handleInventoryUpdated)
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

        <div class="inventory-flow-card">
          <span class="text-label">储物概览</span>
          <strong>{{ items.length }} 类物品</strong>
          <small>丹药进战斗，功法书补构筑，材料进副业或坊市，法器先换装再处理。</small>
          <div class="inventory-flow-card__stats">
            <span>丹药 {{ pillCount }}</span>
            <span>材料 {{ materialCount }}</span>
            <span>功法书 {{ manualCount }}</span>
            <span>法器 {{ equipmentCount }}</span>
          </div>
        </div>

        <CompactLog title="储物日志" :messages="messages" empty-text="暂无储物记录。" />
      </template>

      <template #default>
        <PrimaryActionPanel
          eyebrow="整备主行动"
          :title="primaryPreparation.title"
          :description="primaryPreparation.description"
          :chips="inventoryFlowChips"
          :primary-action="primaryPreparation.action"
          :busy="actingItemId === -1"
          :disabled="primaryPreparation.command === 'auto-equip' && Boolean(autoEquipDisabledReason)"
          @primary="handlePrimaryPreparation">
          <template #actions>
            <button v-if="primaryPreparation.command !== 'auto-equip' && upgradeEquipmentCount > 0" class="btn btn-ghost" type="button" :disabled="Boolean(autoEquipDisabledReason)" :title="autoEquipDisabledReason" @click="autoEquip">
              {{ actingItemId === -1 ? '换装中' : upgradeEquipmentCount > 0 ? `一键换装(${upgradeEquipmentCount})` : '一键换装' }}
            </button>
          </template>
        </PrimaryActionPanel>

        <div class="inventory-intent-strip">
          <div>
            <span class="text-label">处理视角</span>
            <strong>{{ activeInventoryMode.label }} · {{ filteredItems.length }} 类</strong>
            <small>{{ activeInventoryMode.description }}</small>
          </div>
          <label class="inventory-mode-select">
            <span class="text-label">切换</span>
            <select v-model="activeType" aria-label="切换储物处理视角">
              <option v-for="mode in inventoryModes" :key="mode.key" :value="mode.key">{{ mode.label }}</option>
            </select>
          </label>
        </div>

        <hr />

        <div class="scroll-area inventory-card-scroll">
          <div v-if="loading" class="loading-skeleton" aria-busy="true" aria-label="储物袋数据加载中">
            <SkeletonBlock height="28px" width="32%" />
            <div class="loading-skeleton__grid" style="--skeleton-columns: 3">
              <SkeletonBlock height="132px" />
              <SkeletonBlock height="132px" />
              <SkeletonBlock height="132px" />
            </div>
            <div class="loading-skeleton__grid" style="--skeleton-columns: 2">
              <SkeletonBlock height="96px" />
              <SkeletonBlock height="96px" />
            </div>
          </div>

          <template v-else>
            <div v-if="filteredItems.length" class="inventory-card-grid">
              <article v-for="item in filteredItems" :key="item.itemId" class="inventory-item-card" :class="itemToneClass(item)">
                <div class="inventory-card-head">
                  <span class="inventory-item-count">x{{ item.quantity }}</span>
                  <div class="inventory-card-title">
                    <strong class="has-tooltip" v-tooltip="itemTooltip(item)">{{ item.name }}</strong>
                    <small>{{ formatItemType(item.itemType) }} · {{ formatRarity(item.rarity) }}</small>
                  </div>
                </div>

                <div class="inventory-card-source">{{ formatSources(item.sources) }}</div>

                <div class="inventory-item-effects">
                  <span v-for="effect in itemEffects(item)" :key="effect.type + effect.label" class="inventory-effect-chip">
                    {{ effect.label }}
                  </span>
                  <span v-if="equipmentComparison(item)" class="tag" :class="equipmentComparison(item)!.score > 0 ? 'tag-success' : 'tag-danger'">
                    评分 {{ signed(equipmentComparison(item)!.score) }}
                  </span>
                </div>

                <div class="inventory-card-actions">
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
                  <button v-if="usableTypes.has(item.itemType)" class="btn btn-small btn-ghost"
                          :disabled="Boolean(useDisabledReason(item))"
                          :title="useDisabledReason(item)"
                          @click="useItem(item)">
                    {{ useDisabledReason(item) || '使用' }}
                  </button>
                  <RouterLink v-if="item.itemType === 'PILL'" class="btn btn-small btn-ghost" to="/world?intent=PREPARE">整备</RouterLink>
                  <RouterLink v-if="tradeableTypes.has(item.itemType)" class="btn btn-small btn-ghost" to="/market">行情</RouterLink>
                  <RouterLink v-if="item.itemType === 'MATERIAL'" class="btn btn-small btn-primary" to="/professions">炼制</RouterLink>
                </div>
              </article>
            </div>

            <div v-else class="state-panel">
              <strong>{{ activeType === 'ALL' ? '储物袋空空如也' : '当前分类暂无物品' }}</strong>
              <span>可通过探索、战斗、坊市交易或宗门兑换获得物品。</span>
            </div>
          </template>
        </div>
      </template>
  </SplitLayout>

  <!-- 弹窗：出售确认 -->
  <Modal v-if="pendingSale" :show="true" @update:show="pendingSale = null" title="出售法器">
    <span class="text-label">出售：{{ pendingSale.name }} · {{ formatRarity(pendingSale.rarity) }}</span>

    <div v-if="equipmentComparison(pendingSale)" class="flex-col gap-2">
      <InfoRow label="对比当前" :value="equipmentComparison(pendingSale)!.currentName" />
      <InfoRow label="评分差值" :value="signed(equipmentComparison(pendingSale)!.score)" />
      <InfoRow label="攻防差异" :value="`攻 ${signed(equipmentComparison(pendingSale)!.attack)} / 防 ${signed(equipmentComparison(pendingSale)!.defense)}`" />
    </div>

    <template #footer>
      <button class="btn btn-ghost" @click="pendingSale = null">再想想</button>
      <button class="btn btn-danger" :disabled="Boolean(sellDisabledReason(pendingSale!))" :title="sellDisabledReason(pendingSale!)" @click="sellItem(pendingSale!)">
        {{ actingItemId === pendingSale.itemId ? '出售中' : '确认出售' }}
      </button>
    </template>
  </Modal>
</template>

<style scoped>
.inventory-intent-strip {
  gap: 8px;
  margin-bottom: 8px;
  padding: 7px 9px;
}

.inventory-intent-strip div {
  gap: 1px;
}

.inventory-intent-strip .text-label {
  font-size: 10px;
}

.inventory-intent-strip strong {
  font-size: 13px;
  line-height: 1.25;
}

.inventory-intent-strip small {
  font-size: 11px;
  line-height: 1.3;
}

.inventory-mode-select {
  gap: 3px;
}

.inventory-mode-select select {
  min-height: 30px;
  padding-block: 4px;
  font-size: 12px;
}

.inventory-card-scroll {
  min-height: 0;
}

.inventory-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(190px, 1fr));
  gap: 8px;
  align-items: stretch;
}

.inventory-item-card {
  display: grid;
  grid-template-rows: auto auto minmax(30px, 1fr) auto;
  gap: 7px;
  min-width: 0;
  min-height: 132px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 4%, transparent), transparent 56%),
    var(--color-surface);
}

.inventory-item-card--pill {
  border-color: color-mix(in srgb, var(--color-success) 30%, var(--color-border));
}

.inventory-item-card--material {
  border-color: color-mix(in srgb, var(--color-warning) 36%, var(--color-border));
}

.inventory-item-card--equipment {
  border-color: color-mix(in srgb, var(--color-primary) 36%, var(--color-border));
}

.inventory-card-head {
  display: grid;
  grid-template-columns: 38px minmax(0, 1fr);
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.inventory-card-title {
  display: grid;
  min-width: 0;
  gap: 1px;
}

.inventory-card-title strong,
.inventory-card-title small,
.inventory-card-source {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.inventory-card-title strong {
  color: var(--color-text);
  font-size: 13px;
  font-weight: 700;
  line-height: 1.25;
}

.inventory-card-title small,
.inventory-card-source {
  color: var(--color-muted);
  font-size: 11px;
  line-height: 1.35;
}

.inventory-item-count {
  min-height: 30px;
  font-size: 11px;
}

.inventory-item-effects {
  align-content: start;
  gap: 4px;
  min-width: 0;
}

.inventory-effect-chip {
  max-width: 100%;
  padding: 3px 6px;
  font-size: 11px;
  line-height: 1.2;
}

.inventory-card-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  min-width: 0;
}

.inventory-card-actions :deep(.btn) {
  min-height: 26px;
  padding: 4px 8px;
  font-size: 12px;
  line-height: 1.2;
}

@media (max-width: 720px) {
  .inventory-card-grid {
    grid-template-columns: repeat(auto-fill, minmax(156px, 1fr));
  }

  .inventory-item-card {
    min-height: 126px;
  }
}
</style>
