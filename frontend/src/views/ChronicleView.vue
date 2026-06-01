<script setup lang="ts">
import { computed, inject, onMounted, ref, type Ref } from 'vue'
import { AlertTriangle, Compass, MapPinned, ScrollText, ShieldAlert, Sparkles, Swords, RefreshCcw } from '@lucide/vue'
import { RouterLink, useRouter } from 'vue-router'
import { api, type PlayerProfile, type WorldChronicle, type WorldState } from '../services/api'
import { formatCode, formatDetailValue, formatEventType, formatRealmWithLevel } from '../utils/format'
import { resultRouteLabel } from '../utils/resultRoute'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'

const chronicles = ref<WorldChronicle[]>([])
const todayState = ref<WorldState | null>(null)
const currentPlayer = inject<Ref<PlayerProfile | null>>('currentPlayer', ref(null))
const activeView = ref('TODAY')
const error = ref('')
const loading = ref(false)
const refreshing = ref(false)
const isAdmin = computed(() => currentPlayer.value?.role === 'ADMIN')
const router = useRouter()

const chronicleViews = [
  { key: 'TODAY', label: '今日相关', description: '先看最近发生了什么，再决定是否继续当前主线。' },
  { key: 'ACTION', label: '战斗探索', description: '只看会影响斗法、探索和风险判断的事件。' },
  { key: 'CLUE', label: '线索秘境', description: '只看事件链、秘境通关和地块行动，追踪可接续的世界内容。' },
  { key: 'GROWTH', label: '破境成就', description: '只看破境、成就和长期成长节点。' },
  { key: 'STATE', label: '天象', description: '只看天象变化，判断今天适合做什么。' },
  { key: 'ALL', label: '全部', description: '完整世界纪事。' }
]

const clueEventTypes = ['EVENT_CHAIN_DISCOVERED', 'EVENT_CHAIN_COMPLETED', 'SECRET_REALM_CLEAR', 'WORLD_TILE_ACTION']

const filteredChronicles = computed(() => {
  if (activeView.value === 'TODAY') return chronicles.value.slice(0, 20)
  if (activeView.value === 'ACTION') return chronicles.value.filter((item) => item.eventType.includes('BATTLE') || item.eventType.includes('EXPLORE') || item.eventType === 'WORLD_TILE_ACTION')
  if (activeView.value === 'CLUE') return chronicles.value.filter((item) => clueEventTypes.includes(item.eventType))
  if (activeView.value === 'GROWTH') return chronicles.value.filter((item) => item.eventType.includes('BREAKTHROUGH') || item.eventType === 'ACHIEVEMENT')
  if (activeView.value === 'STATE') return chronicles.value.filter((item) => item.eventType === 'WORLD_STATE')
  return chronicles.value
})

const activeChronicleView = computed(() => chronicleViews.find((view) => view.key === activeView.value) || chronicleViews[0])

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
    EVENT_CHAIN_DISCOVERED: Compass, EVENT_CHAIN_COMPLETED: Compass,
    SECRET_REALM_CLEAR: MapPinned, WORLD_TILE_ACTION: MapPinned,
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
    if (payload.chainName) lines.push(`线索：${payload.chainName}`)
    if (payload.chainCode) lines.push(`链路：${formatCode(payload.chainCode, '未知线索')}`)
    if (payload.step) lines.push(`步骤：${payload.step}`)
    if (payload.status) lines.push(`状态：${formatDetailValue('status', payload.status)}`)
    if (payload.terrainType) lines.push(`地形：${terrainLabel(payload.terrainType)}`)
    if (payload.tileId) lines.push(`地块：${payload.tileId}`)
    if (payload.action) lines.push(`行动：${formatDetailValue('action', payload.action)}`)
    if (Array.isArray(payload.clues) && payload.clues.length > 0) lines.push(`线索摘记：${payload.clues.slice(0, 2).join('、')}`)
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

const terrainLabel = (terrain: string) => {
  const labels: Record<string, string> = {
    forest: '青木林',
    mountain: '金锋山',
    water: '碧水泽',
    wasteland: '炎荒地',
    ruins: '古遗迹',
    town: '修士集镇',
    plain: '厚土原'
  }
  return labels[terrain] || formatCode(terrain, '未知地形')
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

const multiplierScore = (value: number) => Math.round((value - 1) * 100)

const bestWorldRoute = computed(() => {
  const state = todayState.value
  if (!state) return '/world'
  const options = [
    { route: '/', score: multiplierScore(state.cultivationRateMultiplier) },
    { route: '/battle', score: multiplierScore(state.battleRewardMultiplier) },
    { route: '/world', score: multiplierScore(state.explorationRewardMultiplier) + multiplierScore(state.rareDropChanceMultiplier) - Math.max(0, multiplierScore(state.explorationRiskMultiplier)) }
  ]
  return options.sort((a, b) => b.score - a.score)[0]?.route || '/world'
})

const worldStateFlows = computed(() => {
  const state = todayState.value
  return [
    {
      key: 'cultivation',
      label: '闭关',
      title: state ? `收益 ${multiplierLabel(state.cultivationRateMultiplier)}` : '读取天象',
      description: state && state.cultivationRateMultiplier >= 1 ? '灵机适合沉淀修为，可回洞府闭关或破境。' : '闭关收益一般，优先处理游历、整备或支线。',
      route: '/',
      action: '回洞府'
    },
    {
      key: 'explore',
      label: '游历',
      title: state ? `探索 ${multiplierLabel(state.explorationRewardMultiplier)} · 风险 ${multiplierLabel(state.explorationRiskMultiplier)}` : '选择地标',
      description: state && state.explorationRiskMultiplier > 1 ? '今日探索风险偏高，先看地图和补给再深入。' : '探索与掉落适合时，可以从世界地图寻找资源、秘境和事件链。',
      route: '/world',
      action: '看世界'
    },
    {
      key: 'battle',
      label: '斗法',
      title: state ? `战斗 ${multiplierLabel(state.battleRewardMultiplier)} · 掉落 ${multiplierLabel(state.rareDropChanceMultiplier)}` : '备战',
      description: state && (state.battleRewardMultiplier > 1 || state.rareDropChanceMultiplier > 1) ? '战斗或稀有掉落加成可用，适合追踪敌踪。' : '战斗加成一般时，先整理补给和装备。',
      route: state && (state.battleRewardMultiplier > 1 || state.rareDropChanceMultiplier > 1) ? '/battle' : '/inventory',
      action: state && (state.battleRewardMultiplier > 1 || state.rareDropChanceMultiplier > 1) ? '去斗法' : '先整备'
    },
    {
      key: 'mainline',
      label: '回到主线',
      title: '按天象处理后继续回流',
      description: '今日行动结算后回记录和背包，确认收益是否要转成坊市、副业或下一处地标。',
      route: '/records',
      action: '看复盘'
    }
  ]
})

const primaryChronicleAction = computed(() => {
  const state = todayState.value
  if (!state) {
    return {
      label: '读取天象',
      title: '先读取今日天象',
      description: '纪事页会根据今日状态，把闭关、探索和斗法推荐接回主循环。',
      route: '/world',
      action: '看世界'
    }
  }

  const route = bestWorldRoute.value
  const flow = worldStateFlows.value.find((item) => item.route === route)
  return {
    label: '今日推荐',
    title: flow ? flow.title : state.name,
    description: flow ? flow.description : state.summary,
    route,
    action: resultRouteLabel(route)
  }
})
const chronicleFlowChips = computed(() => [
  primaryChronicleAction.value.label,
  todayState.value?.name || '读取天象',
  todayState.value?.stateDate || '今日',
  `纪事 ${chronicles.value.length}`
])
const chronicleFlowStates = computed(() => {
  const state = todayState.value
  return [
    {
      label: '今日状态',
      title: state?.name || '暂无天象',
      description: state?.summary || '先读取今日状态。'
    },
    {
      label: '收益判断',
      title: state ? `闭关 ${multiplierLabel(state.cultivationRateMultiplier)} · 探索 ${multiplierLabel(state.explorationRewardMultiplier)}` : '等待天象',
      description: state ? `斗法 ${multiplierLabel(state.battleRewardMultiplier)} · 风险 ${multiplierLabel(state.explorationRiskMultiplier)}` : '读取后判断今日优先级。'
    },
    {
      label: '回流出口',
      title: '洞府 / 世界 / 斗法 / 复盘',
      description: '天象只决定今日优先级，结果仍回到背包、记录和下一轮主线。'
    }
  ]
})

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
    activeView.value = 'TODAY'
  } catch (err) {
    error.value = err instanceof Error ? err.message : '今日天象刷新失败'
  } finally {
    refreshing.value = false
  }
}

const applyWorldStateFlow = async (route: string) => {
  await router.push(route)
}

onMounted(load)
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="flex-col gap-4" style="height: 100%;">

      <ModuleFlowPanel
        v-if="todayState"
        eyebrow="天象主行动"
        :title="primaryChronicleAction.title"
        :description="primaryChronicleAction.description"
        :chips="chronicleFlowChips"
        :states="chronicleFlowStates"
        :flows="worldStateFlows"
        :primary-action="primaryChronicleAction.action"
        :busy="loading || refreshing"
        @primary="applyWorldStateFlow(primaryChronicleAction.route)"
        @flow="(flow) => applyWorldStateFlow(flow.route)">
        <template #actions>
          <button class="btn btn-ghost" type="button" @click="activeView = 'TODAY'">看今日</button>
          <button class="btn btn-ghost" type="button" @click="activeView = 'STATE'">看天象</button>
          <MainlineQuickLinks :routes="['/world']" />
          <button v-if="isAdmin" class="btn btn-ghost" type="button" :disabled="loading || refreshing" @click="refreshToday">
            <RefreshCcw :size="14" style="margin-right: 4px;" /> {{ refreshing ? '刷新中' : '刷新天象' }}
          </button>
        </template>
      </ModuleFlowPanel>

      <!-- 纪事列表区 -->
      <div class="flex-col" style="flex: 1; overflow: hidden;">
        <div class="chronicle-view-control">
          <div>
            <span class="text-label">纪事视角</span>
            <strong>{{ activeChronicleView.label }} · {{ filteredChronicles.length }} 条</strong>
            <small>{{ activeChronicleView.description }}</small>
          </div>
          <label class="chronicle-mode-select">
            <span class="text-label">切换</span>
            <select v-model="activeView" aria-label="切换世界纪事视角">
              <option v-for="view in chronicleViews" :key="view.key" :value="view.key">{{ view.label }}</option>
            </select>
          </label>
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
