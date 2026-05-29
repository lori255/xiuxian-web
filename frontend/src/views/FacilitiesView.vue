<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { Hammer, Home, Leaf, RefreshCcw, Sparkles, Wrench } from '@lucide/vue'
import { api, type Facility, type FacilityOverview, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatCode, formatFacilityType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'

const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()

const playerStore = usePlayerStore()
const overview = ref<FacilityOverview | null>(null)
const messages = ref<string[]>([])
const loading = ref(false)
const actingCode = ref('')
const error = ref('')

const facilities = computed(() => overview.value?.facilities || [])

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

const handleFacilityUpdated = () => {
  void load()
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:facility-updated', handleFacilityUpdated)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:facility-updated', handleFacilityUpdated)
})
</script>

<template>
  <SplitLayout :error="error" narrow-title="洞府设施">
    <template #aside>
      <div class="flex-col gap-2">
        <InfoRow label="灵气加成" :value="`+${overview?.cultivationBonusPercent || 0}%`" value-color="var(--color-success)" />
        <InfoRow label="总建筑数" :value="`${facilities.filter(f => f.unlocked).length} / ${facilities.length}`" />
      </div>

      <h3 class="text-label" style="margin-top: 16px;">营造日志</h3>
        <div class="scroll-area text-flow">
          <div v-for="(msg, index) in messages" :key="index" class="text-row" style="font-size: 13px; opacity: 0.8;">
            <span class="text-label">·</span>
            <span>{{ msg }}</span>
          </div>
          <div v-if="messages.length === 0" class="text-label" style="font-size: 12px;">暂无营造记录。</div>
        </div>
    </template>

    <template #default>
        <div class="flex-row items-center justify-between" style="margin-bottom: 16px;">
          <h2>设施列表</h2>
          <button class="btn btn-ghost btn-small" :disabled="loading" @click="load">
            <RefreshCcw :size="14" style="margin-right: 4px;" />
            刷新
          </button>
        </div>
        <hr style="margin-top: 0;" />

        <div class="scroll-area text-flow">
          <ListItem v-for="facility in facilities" :key="facility.code" style="margin-bottom: 12px;">
            <div class="flex-row items-center gap-4">

              <div class="flex-col gap-1" style="flex: 1;">
                <div class="flex-row items-center gap-2">
                  <component :is="facilityIcon(facility.facilityType)" :size="16" />
                  <span class="text-value">{{ facility.name }}</span>
                  <span class="tag" :class="facility.unlocked ? 'tag-primary' : ''">{{ facility.unlocked ? `Lv.${facility.level}/${facility.maxLevel}` : '未解锁' }}</span>
                </div>
                <span class="text-label" style="font-size: 12px;">{{ facility.description }}</span>
              </div>

              <div class="flex-col gap-1" style="flex: 1.5; font-size: 13px;">
                <span class="text-value" style="color: var(--color-success);">{{ effectText(facility) }}</span>
                <span class="text-label has-tooltip" v-tooltip="taskText(facility)">可执行派遣任务...</span>
                <span class="text-label" style="color: var(--color-warning);">消耗: {{ costText(facility) }}</span>
              </div>

              <div class="flex-col gap-2" style="align-items: flex-end;">
                <button v-if="!facility.unlocked" class="btn btn-primary" :disabled="Boolean(actingCode)" @click="unlock(facility)">
                  <Sparkles :size="14" style="margin-right: 4px;"/> {{ actingCode === facility.code ? '营造中' : '解锁' }}
                </button>
                <button v-else class="btn btn-ghost" style="border: 1px solid var(--color-primary-soft);" :disabled="Boolean(actingCode) || facility.level >= facility.maxLevel" @click="upgrade(facility)">
                  <Wrench :size="14" style="margin-right: 4px;"/> {{ facility.level >= facility.maxLevel ? '已满级' : (actingCode === facility.code ? '修缮中' : '升级') }}
                </button>
              </div>

            </div>
          </ListItem>
        </div>
    </template>
  </SplitLayout>
</template>
