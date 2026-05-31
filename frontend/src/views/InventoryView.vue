<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { api, type InventoryItem } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatEffectType, formatItemType, formatRarity, formatRealm, formatRealmWithLevel } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'
import CompactLog from '../components/CompactLog.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'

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
  { key: 'READY', label: '战斗可用', description: '丹药优先服务斗法、秘境、探索和破境前恢复。' },
  { key: 'CRAFT', label: '炼制材料', description: '材料进入副业，也可以对照坊市求购和宗门建设需求。' },
  { key: 'TRADE', label: '坊市回流', description: '多余丹药和材料进入坊市，换成灵石或补齐缺口。' },
  { key: 'GEAR', label: '法器整备', description: '先换装提升战力，低评分法器再考虑出售。' }
]

interface ParsedItemEffect { type: string; label: string }
interface EquipmentStats { slot: string; hp: number; mp: number; attack: number; defense: number; score: number }

const filteredItems = computed(() => {
  if (activeType.value === 'ALL') return items.value
  if (activeType.value === 'READY') return items.value.filter((item) => item.itemType === 'PILL')
  if (activeType.value === 'CRAFT') return items.value.filter((item) => item.itemType === 'MATERIAL')
  if (activeType.value === 'TRADE') return items.value.filter((item) => ['PILL', 'MATERIAL'].includes(item.itemType))
  if (activeType.value === 'GEAR') return items.value.filter((item) => item.itemType === 'EQUIPMENT')
  return items.value
})

const pillCount = computed(() => items.value.filter((item) => item.itemType === 'PILL').reduce((sum, item) => sum + item.quantity, 0))
const materialCount = computed(() => items.value.filter((item) => item.itemType === 'MATERIAL').reduce((sum, item) => sum + item.quantity, 0))
const equipmentCount = computed(() => items.value.filter((item) => item.itemType === 'EQUIPMENT').reduce((sum, item) => sum + item.quantity, 0))
const tradeableCount = computed(() => items.value.filter((item) => ['PILL', 'MATERIAL'].includes(item.itemType) && item.quantity > 0).length)
const upgradeEquipmentCount = computed(() => items.value.filter((item) => (equipmentComparison(item)?.score || 0) > 0).length)
const preparationSteps = computed(() => [
  {
    key: 'use',
    label: '立即使用',
    title: pillCount.value > 0 ? `丹药 ${pillCount.value} 件` : upgradeEquipmentCount.value > 0 ? `${upgradeEquipmentCount.value} 件法器可换` : '暂无可直接处理',
    description: pillCount.value > 0 ? '先筛出可用丹药，补状态后再回世界或斗法。' : upgradeEquipmentCount.value > 0 ? '法器先换装，战力提升后再判断是否继续斗法。' : '当前没有明显可立即使用的丹药或法器。',
    route: pillCount.value > 0 ? '/inventory' : upgradeEquipmentCount.value > 0 ? '/inventory' : '/world',
    action: pillCount.value > 0 ? '筛丹药' : upgradeEquipmentCount.value > 0 ? '看法器' : '回世界',
    mode: pillCount.value > 0 ? 'READY' : upgradeEquipmentCount.value > 0 ? 'GEAR' : 'ALL'
  },
  {
    key: 'trade',
    label: '坊市变现',
    title: tradeableCount.value > 0 ? `可流转 ${tradeableCount.value} 类` : '暂无可变现',
    description: tradeableCount.value > 0 ? '多余丹药和材料去坊市换灵石，或反向补齐破境、炼制缺口。' : '探索和战斗收获会在这里转成灵石。',
    route: tradeableCount.value > 0 ? '/market' : '/world',
    action: tradeableCount.value > 0 ? '去坊市' : '去获取',
    mode: 'TRADE'
  },
  {
    key: 'craft',
    label: '炼制补给',
    title: materialCount.value > 0 ? `材料 ${materialCount.value} 件` : '缺少材料',
    description: materialCount.value > 0 ? '材料优先转成丹药、符箓或副业产物，再进入下一轮探索和斗法。' : '从世界地标探索、斗法或坊市补齐材料。',
    route: materialCount.value > 0 ? '/professions' : '/world',
    action: materialCount.value > 0 ? '去副业' : '去游历',
    mode: 'CRAFT'
  },
  {
    key: 'world',
    label: '回到主线',
    title: '继续选择地标',
    description: '整备完成后回世界，继续探索、斗法、秘境或宗门资源线。',
    route: '/world',
    action: '回世界',
    mode: 'ALL'
  }
])

const activeInventoryMode = computed(() => inventoryModes.find((mode) => mode.key === activeType.value) || inventoryModes[0])

const inventoryFlowChips = computed(() => [
  primaryPreparation.value.label,
  `丹药 ${pillCount.value}`,
  `材料 ${materialCount.value}`,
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
      description: '当前状态偏低，先筛出丹药处理，再回到斗法、秘境或探索。',
      action: '筛选丹药',
      route: '/battle',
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
  if (tradeableCount.value > 0) {
    return {
      label: '坊市回流',
      title: `${tradeableCount.value} 类物品可流转`,
      description: '多余丹药和材料可以去坊市换灵石，或反向补齐破境、炼制缺口。',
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

const inventoryFlowStates = computed(() => [
  {
    label: '当前状态',
    title: player.value ? formatRealmWithLevel(player.value.realm, player.value.realmLevel) : '未载入',
    description: player.value ? `气血 ${player.value.hp}/${player.value.maxHp} · 灵力 ${player.value.mp}/${player.value.maxMp}` : '等待角色数据。'
  },
  {
    label: '下一站',
    title: primaryPreparation.value.action,
    description: `${activeInventoryMode.value.label} · ${filteredItems.value.length} 类物品`
  },
  {
    label: '回流出口',
    title: '用 / 换 / 炼 / 卖 / 回世界',
    description: '结果先在背包分流，再进入斗法、坊市、副业或世界。'
  }
])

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

const handlePreparationStep = async (step: { key: string; route: string; mode: string }) => {
  if (step.route === '/inventory') {
    activeType.value = step.mode
    return
  }
  await router.push(step.route)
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

        <div class="inventory-flow-card">
          <span class="text-label">收获回流</span>
          <strong>{{ items.length }} 类物品</strong>
          <small>丹药进战斗，材料进副业或坊市，法器先换装再处理。</small>
          <div class="inventory-flow-card__stats">
            <span>丹药 {{ pillCount }}</span>
            <span>材料 {{ materialCount }}</span>
            <span>法器 {{ equipmentCount }}</span>
          </div>
        </div>

        <CompactLog title="储物日志" :messages="messages" empty-text="暂无储物记录。" />
      </template>

      <template #default>
        <ModuleFlowPanel
          eyebrow="整备主行动"
          :title="primaryPreparation.title"
          :description="primaryPreparation.description"
          :chips="inventoryFlowChips"
          :states="inventoryFlowStates"
          :flows="preparationSteps"
          :primary-action="primaryPreparation.action"
          :busy="actingItemId === -1"
          :disabled="primaryPreparation.command === 'auto-equip' && Boolean(autoEquipDisabledReason)"
          @primary="handlePrimaryPreparation"
          @flow="handlePreparationStep">
          <template #actions>
            <MainlineQuickLinks
              small
              :primary-route="primaryPreparation.route"
              :routes="[primaryPreparation.route, '/world', '/battle', '/market', '/professions']"
              :labels="{ '/world': '回世界', '/battle': '去斗法', '/professions': '炼补给' }" />
            <button class="btn btn-ghost" type="button" :disabled="Boolean(autoEquipDisabledReason)" :title="autoEquipDisabledReason" @click="autoEquip">
              {{ actingItemId === -1 ? '换装中' : upgradeEquipmentCount > 0 ? `一键换装(${upgradeEquipmentCount})` : '一键换装' }}
            </button>
          </template>
        </ModuleFlowPanel>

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

        <hr style="margin-top: 0;" />

        <div class="scroll-area text-flow">
          <div v-if="loading" class="state-panel">
            <strong>正在整理储物袋</strong>
            <span>读取物品、装备和可用状态。</span>
          </div>

          <ListItem v-for="item in filteredItems" v-else :key="item.itemId" class="inventory-item-row">
            <div class="inventory-item-main">
              <div class="inventory-item-identity">
                <span class="inventory-item-count">x{{ item.quantity }}</span>
                <span>
                  <strong class="has-tooltip" v-tooltip="itemTooltip(item)">{{ item.name }}</strong>
                  <small>{{ formatItemType(item.itemType) }} · {{ formatRarity(item.rarity) }} · {{ item.sourceText || '来源未明' }}</small>
                </span>
              </div>

              <div class="inventory-item-effects">
                <span v-for="effect in itemEffects(item)" :key="effect.type + effect.label" class="inventory-effect-chip">
                  {{ effect.label }}
                </span>
                <span v-if="equipmentComparison(item)" class="tag" :class="equipmentComparison(item)!.score > 0 ? 'tag-success' : 'tag-danger'">
                  评分 {{ signed(equipmentComparison(item)!.score) }}
                </span>
              </div>

              <div class="inventory-item-actions">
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
                <RouterLink v-if="item.itemType === 'PILL'" class="btn btn-small btn-ghost" to="/battle">备战</RouterLink>
                <RouterLink v-if="item.itemType === 'PILL' || item.itemType === 'MATERIAL'" class="btn btn-small btn-ghost" to="/market">行情</RouterLink>
                <RouterLink v-if="item.itemType === 'MATERIAL'" class="btn btn-small btn-primary" to="/professions">炼制</RouterLink>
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
