<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Hammer, Home, Leaf, RefreshCcw, Sparkles, Wrench } from '@lucide/vue'
import { api, type Facility, type FacilityOverview, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatCode, formatFacilityType } from '../utils/format'

const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()

const playerStore = usePlayerStore()
const overview = ref<FacilityOverview | null>(null)
const messages = ref<string[]>([])
const loading = ref(false)
const actingCode = ref('')

const facilities = computed(() => overview.value?.facilities || [])

const readJson = (json: string) => {
  try {
    return JSON.parse(json || '{}')
  } catch {
    return {}
  }
}

const facilityIcon = (type: string) => {
  if (type === 'FIELD') {
    return Leaf
  }
  if (type === 'ARTIFACT') {
    return Hammer
  }
  return Home
}

const typeLabel = (type: string) => {
  return formatFacilityType(type)
}

const nextLevel = (facility: Facility) => Math.min(facility.maxLevel, facility.level + 1)

const costText = (facility: Facility) => {
  if (facility.unlocked && facility.level >= facility.maxLevel) {
    return '已满级'
  }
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
    if (typeof value === 'number') {
      return value
    }
    if (value && typeof value === 'object') {
      const levels = value as Record<string, number>
      let result = 0
      for (let current = 1; current <= level; current += 1) {
        if (typeof levels[String(current)] === 'number') {
          result = levels[String(current)]
        }
      }
      return result
    }
    return 0
  }
  const cultivation = readLevelValue(effect.cultivationBonusPercent)
  if (cultivation > 0) {
    parts.push(`闭关收益 +${cultivation}%`)
  }
  const taskReward = readLevelValue(effect.taskRewardBonusPercent)
  if (taskReward > 0) {
    parts.push(`派遣产出 +${taskReward}%`)
  }
  const repairDiscount = readLevelValue(effect.repairDiscountPercent)
  if (repairDiscount > 0) {
    parts.push(`修理消耗 -${repairDiscount}%`)
  }
  return parts.length > 0 ? parts.join(' / ') : '解锁对应派遣任务'
}

const taskText = (facility: Facility) => {
  if (facility.unlockedTaskCodes.length === 0) {
    return facility.unlocked ? '暂无已解锁派遣' : '解锁后开放派遣'
  }
  return facility.unlockedTaskCodes.map((code) => formatCode(code, '未知派遣')).join(' / ')
}

const load = async () => {
  loading.value = true
  try {
    overview.value = await api.facilities()
    playerStore.setPlayer(overview.value.player)
    emit('profile-updated', overview.value.player)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '加载失败')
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

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>个人设施</strong>
    <span>{{ messages[0] || `洞府加成 ${overview?.cultivationBonusPercent || 0}%，设施会解锁对应长期派遣。` }}</span>
  </section>

  <section class="section-heading">
    <div>
      <p class="eyebrow">Facilities</p>
      <h2>洞府与灵田</h2>
    </div>
    <button class="ghost-button" type="button" :disabled="loading" @click="load">
      <RefreshCcw :size="16" />
      刷新
    </button>
  </section>

  <section class="task-grid">
    <article v-for="facility in facilities" :key="facility.code" class="task-card facility-card">
      <div class="panel-title">
        <div class="facility-heading">
          <component :is="facilityIcon(facility.facilityType)" :size="20" />
          <div>
            <h3>{{ facility.name }}</h3>
            <p>{{ typeLabel(facility.facilityType) }} · {{ facility.unlocked ? `${facility.level}/${facility.maxLevel} 级` : '未解锁' }}</p>
          </div>
        </div>
        <span class="status-tag" :class="{ warning: !facility.unlocked }">{{ facility.unlocked ? `${facility.slotCount} 槽` : '待建造' }}</span>
      </div>

      <p class="facility-copy">{{ facility.description }}</p>

      <dl class="compact-list">
        <div>
          <dt>当前效果</dt>
          <dd>{{ effectText(facility) }}</dd>
        </div>
        <div>
          <dt>{{ facility.unlocked ? '下级消耗' : '解锁消耗' }}</dt>
          <dd>{{ costText(facility) }}</dd>
        </div>
        <div>
          <dt>已开放派遣</dt>
          <dd>{{ taskText(facility) }}</dd>
        </div>
      </dl>

      <button v-if="!facility.unlocked" class="primary-action" type="button" :disabled="Boolean(actingCode)" @click="unlock(facility)">
        <Sparkles :size="16" />
        {{ actingCode === facility.code ? '处理中' : '解锁' }}
      </button>
      <button v-else class="primary-action" type="button" :disabled="Boolean(actingCode) || facility.level >= facility.maxLevel" @click="upgrade(facility)">
        <Wrench :size="16" />
        {{ facility.level >= facility.maxLevel ? '已满级' : (actingCode === facility.code ? '处理中' : '升级') }}
      </button>
    </article>
  </section>
</template>
