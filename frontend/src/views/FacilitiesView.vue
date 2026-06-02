<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { Hammer, Home, Leaf, RefreshCcw, Sparkles, Wrench } from '@lucide/vue'
import { RouterLink, useRouter } from 'vue-router'
import { api, type Facility, type FacilityOverview, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { addXiuxianEventListener, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatCode, formatFacilityType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import CompactLog from '../components/CompactLog.vue'
import InfoRow from '../components/InfoRow.vue'
import PrimaryActionPanel from '../components/PrimaryActionPanel.vue'

const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()

const router = useRouter()
const playerStore = usePlayerStore()
const overview = ref<FacilityOverview | null>(null)
const messages = ref<string[]>([])
const loading = ref(false)
const actingCode = ref('')
const error = ref('')

const facilities = computed(() => overview.value?.facilities || [])
const unlockedFacilities = computed(() => facilities.value.filter((facility) => facility.unlocked))
const nextFacility = computed(() => facilities.value.find((facility) => !facility.unlocked) || facilities.value.find((facility) => facility.unlocked && facility.level < facility.maxLevel) || null)
const taskUnlockCount = computed(() => unlockedFacilities.value.reduce((sum, facility) => sum + facility.unlockedTaskCodes.length, 0))

const readJson = (json: string) => {
  try { return JSON.parse(json || '{}') } catch { return {} }
}

const facilityIcon = (type: string) => {
  if (type === 'FIELD') return Leaf
  if (type === 'ARTIFACT') return Hammer
  return Home
}

const typeLabel = (type: string) => formatFacilityType(type)

const nextLevel = (facility: Facility) => Math.min(facility.maxLevel, facility.level + 1)

const costText = (facility: Facility) => {
  if (facility.unlocked && facility.level >= facility.maxLevel) return '已满级'
  const cost = readJson(facility.upgradeCostJson)
  const target = facility.unlocked ? nextLevel(facility) : 1
  const spiritStone = Number(cost[String(target)]?.spiritStone || 0)
  return spiritStone > 0 ? `${spiritStone} 灵石` : '无消耗'
}

const effectText = (facility: Facility) => {
  const effect = readJson(facility.effectJson)
  const parts: string[] = []
  const level = Math.max(1, facility.level || 1)
  const readLevelValue = (value: unknown) => {
    if (typeof value === 'number') return value
    if (value && typeof value === 'object') {
      const levels = value as Record<string, number>
      let result = 0
      for (let current = 1; current <= level; current += 1) {
        if (typeof levels[String(current)] === 'number') result = levels[String(current)]
      }
      return result
    }
    return 0
  }
  const cultivation = readLevelValue(effect.cultivationBonusPercent)
  if (cultivation > 0) parts.push(`闭关收益 +${cultivation}%`)
  const taskReward = readLevelValue(effect.taskRewardBonusPercent)
  if (taskReward > 0) parts.push(`派遣产出 +${taskReward}%`)
  const repairDiscount = readLevelValue(effect.repairDiscountPercent)
  if (repairDiscount > 0) parts.push(`修理消耗 -${repairDiscount}%`)
  return parts.length > 0 ? parts.join(' / ') : '解锁对应派遣任务'
}

const facilityFlowChips = computed(() => [
  primaryFacilityAction.value.label,
  `设施 ${unlockedFacilities.value.length}/${facilities.value.length}`,
  `派遣 ${taskUnlockCount.value}`,
  `闭关 +${overview.value?.cultivationBonusPercent || 0}%`
])

const primaryFacilityAction = computed(() => {
  if (nextFacility.value) {
    return {
      label: nextFacility.value.unlocked ? '设施升级' : '设施解锁',
      title: `${nextFacility.value.unlocked ? '升级' : '营造'} ${nextFacility.value.name}`,
      description: `${effectText(nextFacility.value)} · 消耗 ${costText(nextFacility.value)}`,
      action: nextFacility.value.unlocked ? '升级设施' : '营造设施',
      command: 'act',
      route: '/facilities'
    }
  }
  if (taskUnlockCount.value > 0) {
    return {
      label: '派遣已开放',
      title: `已解锁 ${taskUnlockCount.value} 个派遣目标`,
      description: '设施已经给内务提供产出入口，下一步把离线时间投入派遣。',
      action: '去派遣',
      command: 'route',
      route: '/long-tasks'
    }
  }
  return {
    label: '设施已安定',
    title: '回洞府推进主循环',
    description: '当前设施没有明确处理项，可以回洞府继续修炼、整备或游历。',
    action: '回洞府',
    command: 'route',
    route: '/'
  }
})

const taskText = (facility: Facility) => {
  if (facility.unlockedTaskCodes.length === 0) return facility.unlocked ? '暂无已解锁派遣' : '解锁后开放派遣'
  return facility.unlockedTaskCodes.map((code) => formatCode(code, '未知派遣')).join(' / ')
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    overview.value = await api.facilities()
    playerStore.setPlayer(overview.value.player)
    emit('profile-updated', overview.value.player)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  } finally {
    loading.value = false
  }
}

const refreshAfterAction = async (player: PlayerProfile, actionMessages: string[]) => {
  playerStore.setPlayer(player)
  emit('profile-updated', player)
  messages.value.unshift(...actionMessages)
  overview.value = await api.facilities()
}

const unlock = async (facility: Facility) => {
  actingCode.value = facility.code
  try {
    const result = await api.unlockFacility(facility.code)
    await refreshAfterAction(result.player, result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '解锁失败')
  } finally {
    actingCode.value = ''
  }
}

const upgrade = async (facility: Facility) => {
  actingCode.value = facility.code
  try {
    const result = await api.upgradeFacility(facility.code)
    await refreshAfterAction(result.player, result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '升级失败')
  } finally {
    actingCode.value = ''
  }
}

const actFacility = async (facility: Facility) => {
  if (facility.unlocked) await upgrade(facility)
  else await unlock(facility)
}

const applyPrimaryFacilityAction = async () => {
  const action = primaryFacilityAction.value
  if (action.command === 'act' && nextFacility.value) {
    await actFacility(nextFacility.value)
    return
  }
  await router.push(action.route)
}

const handleFacilityUpdated = () => {
  void load()
}

onMounted(() => {
  load()
  addXiuxianEventListener(xiuxianEvents.facilityUpdated, handleFacilityUpdated)
})

onUnmounted(() => {
  removeXiuxianEventListener(xiuxianEvents.facilityUpdated, handleFacilityUpdated)
})
</script>

<template>
  <SplitLayout :error="error" narrow-title="洞府设施">
    <template #aside>
      <div class="flex-col gap-2">
        <InfoRow label="灵气加成" :value="`+${overview?.cultivationBonusPercent || 0}%`" value-color="var(--color-success)" />
        <InfoRow label="总建筑数" :value="`${facilities.filter(f => f.unlocked).length} / ${facilities.length}`" />
      </div>

      <CompactLog class="facility-log-compact" title="营造日志" :messages="messages" empty-text="暂无营造记录。" :limit="2" />
    </template>

    <template #default>
        <PrimaryActionPanel
          eyebrow="设施主行动"
          :title="primaryFacilityAction.title"
          :description="primaryFacilityAction.description"
          :chips="facilityFlowChips"
          :primary-action="primaryFacilityAction.action"
          :busy="Boolean(actingCode)"
          :disabled="loading"
          @primary="applyPrimaryFacilityAction" />

        <div class="page-section-head">
          <h2>设施列表</h2>
          <button class="btn btn-ghost btn-small" :disabled="loading" @click="load">
            <RefreshCcw :size="14" class="inline-icon" />
            刷新
          </button>
        </div>
        <hr />

        <div class="scroll-area item-list">
          <article v-for="facility in facilities" :key="facility.code" class="item-row item-row--three">
            <div class="item-row__main">
              <div class="item-row__title">
                <component :is="facilityIcon(facility.facilityType)" :size="16" />
                <span class="text-value">{{ facility.name }}</span>
                <span class="tag" :class="facility.unlocked ? 'tag-primary' : ''">{{ facility.unlocked ? `Lv.${facility.level}/${facility.maxLevel}` : '未解锁' }}</span>
              </div>
              <span class="text-label">{{ facility.description }}</span>
            </div>

            <div class="item-row__meta">
              <span class="text-value text-success">{{ effectText(facility) }}</span>
              <span class="text-label has-tooltip" v-tooltip="taskText(facility)">可执行派遣任务...</span>
              <span class="text-label text-warning">消耗: {{ costText(facility) }}</span>
            </div>

            <div class="item-row__actions">
              <button v-if="!facility.unlocked" class="btn btn-primary" :disabled="Boolean(actingCode)" @click="unlock(facility)">
                <Sparkles :size="14" class="inline-icon" /> {{ actingCode === facility.code ? '营造中' : '解锁' }}
              </button>
              <button v-else class="btn btn-ghost btn-bordered" :disabled="Boolean(actingCode) || facility.level >= facility.maxLevel" @click="upgrade(facility)">
                <Wrench :size="14" class="inline-icon" /> {{ facility.level >= facility.maxLevel ? '已满级' : (actingCode === facility.code ? '修缮中' : '升级') }}
              </button>
            </div>
          </article>
        </div>
    </template>
  </SplitLayout>
</template>
