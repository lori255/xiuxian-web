<script setup lang="ts">
import { computed, inject, onMounted, ref, type Ref } from 'vue'
import { AlertTriangle, ScrollText, ShieldAlert, Sparkles, Swords } from '@lucide/vue'
import { RouterLink } from 'vue-router'
import { api, type PlayerProfile, type WorldChronicle, type WorldState } from '../services/api'
import { formatCode, formatEventType, formatRealmWithLevel } from '../utils/format'

const chronicles = ref<WorldChronicle[]>([])
const todayState = ref<WorldState | null>(null)
const currentPlayer = inject<Ref<PlayerProfile | null>>('currentPlayer', ref(null))
const activeType = ref('ALL')
const error = ref('')
const loading = ref(false)
const refreshing = ref(false)
const isAdmin = computed(() => currentPlayer.value?.role === 'ADMIN')

const tabs = computed(() => {
  const types = Array.from(new Set(chronicles.value.map((item) => item.eventType)))
  return [{ key: 'ALL', label: '全部' }, ...types.map((type) => ({ key: type, label: typeLabel(type) }))]
})

const filteredChronicles = computed(() => {
  if (activeType.value === 'ALL') {
    return chronicles.value
  }
  return chronicles.value.filter((item) => item.eventType === activeType.value)
})

const typeLabel = (type: string) => {
  const labels: Record<string, string> = {
    BREAKTHROUGH_SUCCESS: '破境',
    BREAKTHROUGH_FAILED: '冲关受阻',
    BATTLE_WIN: '战胜',
    BATTLE_LOSE: '败退',
    EXPLORE_SUCCESS: '探索',
    EXPLORE_FAILED: '遇险',
    WORLD_STATE: '天象',
    ACHIEVEMENT: '成就'
  }
  return labels[type] || formatEventType(type)
}

const typeIcon = (type: string) => {
  const icons = {
    BREAKTHROUGH_SUCCESS: Sparkles,
    BREAKTHROUGH_FAILED: AlertTriangle,
    BATTLE_WIN: Swords,
    BATTLE_LOSE: ShieldAlert,
    EXPLORE_SUCCESS: ScrollText,
    EXPLORE_FAILED: AlertTriangle,
    WORLD_STATE: Sparkles,
    ACHIEVEMENT: Sparkles
  }
  return icons[type as keyof typeof icons] || ScrollText
}

const formatTime = (value: string) => {
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value))
}

const payloadLines = (payloadJson: string) => {
  if (!payloadJson || payloadJson === '{}') {
    return []
  }
  try {
    const payload = JSON.parse(payloadJson)
    const lines: string[] = []
    if (payload.npcName) {
      lines.push(`对手：${payload.npcName}`)
    }
    if (payload.rounds) {
      lines.push(`回合：${payload.rounds}`)
    }
    if (typeof payload.damageDealt === 'number') {
      lines.push(`造成伤害：${payload.damageDealt}`)
    }
    if (typeof payload.damageTaken === 'number') {
      lines.push(`承受伤害：${payload.damageTaken}`)
    }
    if (payload.choice) {
      lines.push(`选择：${payload.choice}`)
    }
    if (typeof payload.risk === 'number') {
      lines.push(`风险：${payload.risk}`)
    }
    if (payload.fromRealm && payload.toRealm) {
      lines.push(`${formatRealmWithLevel(payload.fromRealm, payload.fromLevel)} -> ${formatRealmWithLevel(payload.toRealm, payload.toLevel)}`)
    }
    if (Array.isArray(payload.rewardMessages) && payload.rewardMessages.length > 0) {
      lines.push(`收获：${payload.rewardMessages.slice(0, 3).join('、')}`)
    }
    if (payload.previousCode || payload.stateCode) {
      lines.push(`天象：${payload.previousCode ? formatCode(payload.previousCode, '未生成') : '未生成'} -> ${formatCode(payload.stateCode, '未生成')}`)
    }
    if (payload.stateName) {
      lines.push(`新状态：${payload.stateName}`)
    }
    if (payload.achievement) {
      lines.push(`成就：${formatCode(payload.achievement, '未知成就')}`)
    }
    if (payload.title) {
      lines.push(`称号：${payload.title}`)
    }
    return lines.length > 0 ? lines.slice(0, 5) : ['纪事明细已记录']
  } catch {
    return ['纪事明细待辨']
  }
}

const achievementCode = (payloadJson: string) => {
  try {
    const payload = JSON.parse(payloadJson || '{}') as { achievement?: unknown }
    return typeof payload.achievement === 'string' && payload.achievement ? payload.achievement : ''
  } catch {
    return ''
  }
}

const multiplierLabel = (value: number) => {
  const percent = Math.round((value - 1) * 100)
  if (percent === 0) {
    return '持平'
  }
  return percent > 0 ? `+${percent}%` : `${percent}%`
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [state, items] = await Promise.all([api.worldToday(), api.worldChronicle()])
    todayState.value = state
    chronicles.value = items
  } catch (err) {
    error.value = err instanceof Error ? err.message : '世界纪事加载失败'
  } finally {
    loading.value = false
  }
}

const refreshToday = async () => {
  refreshing.value = true
  error.value = ''
  try {
    todayState.value = await api.refreshWorldToday()
    chronicles.value = await api.worldChronicle()
    activeType.value = 'ALL'
  } catch (err) {
    error.value = err instanceof Error ? err.message : '今日天象刷新失败'
  } finally {
    refreshing.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>世界纪事</strong>
    <span>{{ error || (todayState ? `${todayState.name}：${todayState.summary}` : '突破、探索和战斗中的关键事件会沉淀为全服纪事。') }}</span>
    <button v-if="isAdmin" type="button" class="small-button" :disabled="loading || refreshing" @click="refreshToday">
      {{ refreshing ? '刷新中' : '刷新今日天象' }}
    </button>
  </section>

  <section v-if="todayState" class="world-state-strip board-panel">
    <div>
      <strong>{{ todayState.name }}</strong>
      <span>{{ todayState.stateDate }} · {{ todayState.generatedAt.replace('T', ' ') }}</span>
    </div>
    <div class="world-modifier-grid compact">
      <span>闭关<strong>{{ multiplierLabel(todayState.cultivationRateMultiplier) }}</strong></span>
      <span>战斗<strong>{{ multiplierLabel(todayState.battleRewardMultiplier) }}</strong></span>
      <span>探索<strong>{{ multiplierLabel(todayState.explorationRewardMultiplier) }}</strong></span>
      <span>风险<strong>{{ multiplierLabel(todayState.explorationRiskMultiplier) }}</strong></span>
      <span>掉落<strong>{{ multiplierLabel(todayState.rareDropChanceMultiplier) }}</strong></span>
    </div>
  </section>

  <section class="records-layout">
    <article class="board-panel">
      <div class="panel-title">
        <h2>近期动态</h2>
        <span>{{ loading ? '刷新中' : `${filteredChronicles.length} 条` }}</span>
      </div>

      <div class="tab-row">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          type="button"
          :class="{ active: activeType === tab.key }"
          :disabled="loading"
          @click="activeType = tab.key"
        >
          {{ tab.label }}
        </button>
      </div>

      <div v-if="filteredChronicles.length" class="record-timeline">
        <article v-for="item in filteredChronicles" :key="item.id" class="record-item">
          <div class="record-marker">
            <component :is="typeIcon(item.eventType)" :size="18" />
          </div>
          <div class="record-body">
            <header>
              <div>
                <strong>{{ item.title }}</strong>
                <span>{{ typeLabel(item.eventType) }} · {{ item.content }}</span>
              </div>
              <time>{{ formatTime(item.createdAt) }}</time>
            </header>
            <ul v-if="payloadLines(item.payloadJson).length" class="record-detail">
              <li v-for="line in payloadLines(item.payloadJson)" :key="line">{{ line }}</li>
            </ul>
            <RouterLink
              v-if="item.eventType === 'ACHIEVEMENT' && achievementCode(item.payloadJson)"
              class="link-button record-link"
              :to="{ name: 'achievements', query: { achievement: achievementCode(item.payloadJson) } }"
            >
              查看成就详情
            </RouterLink>
          </div>
        </article>
      </div>

      <p v-else class="empty-hint">{{ loading ? '正在翻阅近期纪事。' : '暂无世界纪事，完成探索、战斗或突破后会自动出现。' }}</p>
    </article>
  </section>
</template>
