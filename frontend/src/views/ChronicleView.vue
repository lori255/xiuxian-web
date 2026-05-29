<script setup lang="ts">
import { computed, inject, onMounted, ref, type Ref } from 'vue'
import { AlertTriangle, ScrollText, ShieldAlert, Sparkles, Swords, RefreshCcw } from '@lucide/vue'
import { RouterLink } from 'vue-router'
import { api, type PlayerProfile, type WorldChronicle, type WorldState } from '../services/api'
import { formatCode, formatDetailValue, formatEventType, formatRealmWithLevel } from '../utils/format'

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
  if (activeType.value === 'ALL') return chronicles.value
  return chronicles.value.filter((item) => item.eventType === activeType.value)
})

const typeLabel = (type: string) => {
  const labels: Record<string, string> = {
    BREAKTHROUGH_SUCCESS: '破境', BREAKTHROUGH_FAILED: '冲关受阻',
    BATTLE_WIN: '战胜', BATTLE_LOSE: '败退',
    EXPLORE_SUCCESS: '探索', EXPLORE_FAILED: '遇险',
    WORLD_STATE: '天象', ACHIEVEMENT: '成就'
  }
  return labels[type] || formatEventType(type)
}

const typeIcon = (type: string) => {
  const icons = {
    BREAKTHROUGH_SUCCESS: Sparkles, BREAKTHROUGH_FAILED: AlertTriangle,
    BATTLE_WIN: Swords, BATTLE_LOSE: ShieldAlert,
    EXPLORE_SUCCESS: ScrollText, EXPLORE_FAILED: AlertTriangle,
    WORLD_STATE: Sparkles, ACHIEVEMENT: Sparkles
  }
  return icons[type as keyof typeof icons] || ScrollText
}

const formatTime = (value: string) => {
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const payloadLines = (payloadJson: string) => {
  if (!payloadJson || payloadJson === '{}') return []
  try {
    const payload = JSON.parse(payloadJson)
    const lines: string[] = []
    if (payload.npcName) lines.push(`对手：${payload.npcName}`)
    if (payload.rounds) lines.push(`回合：${payload.rounds}`)
    if (typeof payload.damageDealt === 'number') lines.push(`造成伤害：${payload.damageDealt}`)
    if (typeof payload.damageTaken === 'number') lines.push(`承受伤害：${payload.damageTaken}`)
    if (payload.choice) lines.push(`选择：${formatDetailValue('choice', payload.choice)}`)
    if (typeof payload.risk === 'number') lines.push(`风险：${payload.risk}`)
    if (payload.fromRealm && payload.toRealm) lines.push(`${formatRealmWithLevel(payload.fromRealm, payload.fromLevel)} -> ${formatRealmWithLevel(payload.toRealm, payload.toLevel)}`)
    if (Array.isArray(payload.rewardMessages) && payload.rewardMessages.length > 0) lines.push(`收获：${payload.rewardMessages.slice(0, 3).join('、')}`)
    if (payload.previousCode || payload.stateCode) lines.push(`天象：${payload.previousCode ? formatCode(payload.previousCode, '未生成') : '未生成'} -> ${formatCode(payload.stateCode, '未生成')}`)
    if (payload.stateName) lines.push(`新状态：${payload.stateName}`)
    if (payload.achievement) lines.push(`成就：${formatCode(payload.achievement, '未知成就')}`)
    if (payload.title) lines.push(`称号：${formatDetailValue('title', payload.title)}`)
    return lines.length > 0 ? lines.slice(0, 5) : ['纪事明细已记录']
  } catch { return ['纪事明细待辨'] }
}

const achievementCode = (payloadJson: string) => {
  try {
    const payload = JSON.parse(payloadJson || '{}') as any
    return typeof payload.achievement === 'string' && payload.achievement ? payload.achievement : ''
  } catch { return '' }
}

const multiplierLabel = (value: number) => {
  const percent = Math.round((value - 1) * 100)
  if (percent === 0) return '持平'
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
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="flex-col gap-4" style="height: 100%;">

      <!-- 头部状态栏 -->
      <div v-if="todayState" class="flex-row items-center justify-between" style="padding: 16px; background: var(--color-surface-muted); border-radius: 8px; flex-shrink: 0;">
        <div class="flex-col gap-1">
          <span class="text-value" style="font-size: 16px;">{{ todayState.name }} <span class="tag tag-primary" style="margin-left: 8px;">{{ todayState.stateDate }}</span></span>
          <span class="text-label" style="font-size: 13px;">{{ todayState.summary }}</span>
        </div>

        <div class="flex-row gap-4" style="font-size: 13px;">
          <span class="text-label">闭关 <span class="text-value">{{ multiplierLabel(todayState.cultivationRateMultiplier) }}</span></span>
          <span class="text-label">战斗 <span class="text-value">{{ multiplierLabel(todayState.battleRewardMultiplier) }}</span></span>
          <span class="text-label">探索 <span class="text-value">{{ multiplierLabel(todayState.explorationRewardMultiplier) }}</span></span>
          <span class="text-label">风险 <span class="text-value">{{ multiplierLabel(todayState.explorationRiskMultiplier) }}</span></span>
        </div>

        <button v-if="isAdmin" class="btn btn-small btn-ghost" :disabled="loading || refreshing" @click="refreshToday">
          <RefreshCcw :size="14" style="margin-right: 4px;" /> {{ refreshing ? '刷新中' : '刷新天象' }}
        </button>
      </div>

      <!-- 纪事列表区 -->
      <div class="flex-col" style="flex: 1; overflow: hidden;">
        <div class="flex-row justify-between items-center" style="margin-bottom: 12px; flex-shrink: 0;">
          <div class="tabs" style="margin-bottom: 0; border: none;">
            <div v-for="tab in tabs" :key="tab.key"
                 class="tab" :class="{ active: activeType === tab.key }"
                 @click="activeType = tab.key">
              {{ tab.label }}
            </div>
          </div>
          <span class="text-label">{{ filteredChronicles.length }} 条记录</span>
        </div>

        <div class="scroll-area text-flow">
          <div v-for="item in filteredChronicles" :key="item.id" class="list-item" style="padding: 12px; border-bottom: 1px dashed var(--color-border); align-items: flex-start; display: flex;">
            <div class="flex-col items-center" style="margin-right: 16px; margin-top: 4px; color: var(--color-primary);">
              <component :is="typeIcon(item.eventType)" :size="20" />
            </div>
            <div class="flex-col gap-1" style="flex: 1;">
              <div class="flex-row items-center justify-between">
                <span class="text-value">{{ item.title }} <span class="tag" style="margin-left: 8px;">{{ typeLabel(item.eventType) }}</span></span>
                <span class="text-label" style="font-size: 12px;">{{ formatTime(item.createdAt) }}</span>
              </div>
              <span class="text-label">{{ item.content }}</span>

              <div v-if="payloadLines(item.payloadJson).length" class="flex-row flex-wrap gap-2" style="margin-top: 8px;">
                <span v-for="line in payloadLines(item.payloadJson)" :key="line" class="tag" style="background: var(--color-surface); border: 1px solid var(--color-border); color: var(--color-text);">
                  {{ line }}
                </span>
              </div>

              <RouterLink v-if="item.eventType === 'ACHIEVEMENT' && achievementCode(item.payloadJson)"
                          class="btn btn-small btn-ghost" style="margin-top: 8px; align-self: flex-start;"
                          :to="{ name: 'achievements', query: { achievement: achievementCode(item.payloadJson) } }">
                查看成就详情
              </RouterLink>
            </div>
          </div>

          <div v-if="filteredChronicles.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
            {{ loading ? '翻阅纪事中...' : '暂无相关世界纪事。' }}
          </div>
        </div>
      </div>

    </div>
  </div>
</template>
