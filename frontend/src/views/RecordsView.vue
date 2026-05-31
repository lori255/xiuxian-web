<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Activity, Gift, History, PackageCheck, ScrollText, Swords } from '@lucide/vue'
import { api, type BattleHistory, type ExplorationHistory, type GameResultCard, type RewardRecord, type TimelineRecord } from '../services/api'
import { formatBattleType, formatDetailKey, formatDetailValue, formatItemCode, formatRewardLines, formatSourceType, formatStatus, formatTaskType } from '../utils/format'
import { resultActionRoute } from '../utils/resultRoute'
import ResultFlowCard from '../components/ResultFlowCard.vue'
import ResultFlowCard from '../components/ResultFlowCard.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'

const records = ref<TimelineRecord[]>([])
const battles = ref<BattleHistory[]>([])
const explorations = ref<ExplorationHistory[]>([])
const rewards = ref<RewardRecord[]>([])
const activeView = ref<'recent' | 'battle' | 'explore' | 'reward'>('recent')
const error = ref('')
const loading = ref(false)
const router = useRouter()

const recordViewModes = [
  { key: 'recent', label: '最近结果', description: '最近结果用于决定下一步，不再按日志类型拆散。' },
  { key: 'battle', label: '战斗复盘', description: '战报用于判断目标选择、补给和功法构筑是否需要调整。' },
  { key: 'explore', label: '探索复盘', description: '探索复盘用于决定继续线索、转秘境，还是回城整备。' },
  { key: 'reward', label: '收益整理', description: '收益整理负责把产出带回背包、坊市和副业。' }
]

const filteredRecords = computed(() => records.value.slice(0, 20))
const activeRecordMode = computed(() => recordViewModes.find((mode) => mode.key === activeView.value) || recordViewModes[0])
const activeRecordCount = computed(() => {
  if (activeView.value === 'recent') return filteredRecords.value.length
  if (activeView.value === 'battle') return battles.value.length
  if (activeView.value === 'explore') return explorations.value.length
  return rewards.value.length
})
const activeRecordAction = computed(() => {
  if (activeView.value === 'battle') return { label: '去斗法', route: '/battle' }
  if (activeView.value === 'explore') return { label: '去探索', route: '/world' }
  if (activeView.value === 'reward') return { label: '去背包', route: '/inventory' }
  return { label: '继续推进', route: resultActionRoute(latestResultCard.value, '/world') }
})
const latestRecord = computed(() => records.value[0] || null)
const latestResultCard = computed<GameResultCard | null>(() => records.value.find((record) => record.resultCard)?.resultCard || null)
const recentRewardCount = computed(() => rewards.value.slice(0, 5).length)
const primaryRecordAction = computed(() => {
  if (latestResultCard.value) {
    return {
      label: '最新结果',
      title: latestResultCard.value.title,
      description: latestResultCard.value.summary,
      route: resultActionRoute(latestResultCard.value, '/world'),
      action: '按结果回流'
    }
  }

  if (recentRewardCount.value > 0) {
    return {
      label: '收益待整理',
      title: `${recentRewardCount.value} 条近期奖励需要回流`,
      description: '先回背包确认奖励去向，再分流到坊市、副业、构筑或下一处地标。',
      route: '/inventory',
      action: '整理背包'
    }
  }

  if (latestRecord.value?.type === 'BATTLE') {
    return {
      label: '战报复盘',
      title: latestRecord.value.title,
      description: '最近结果来自斗法，先判断是否要补给、调功法或更换地标目标。',
      route: '/battle',
      action: '再备战'
    }
  }

  if (latestRecord.value?.type === 'EXPLORE') {
    return {
      label: '探索复盘',
      title: latestRecord.value.title,
      description: '最近结果来自探索，继续线索、转秘境或回城整备都从这里分流。',
      route: '/explore',
      action: '继续探索'
    }
  }

  return {
    label: '回到主线',
    title: latestRecord.value?.title || '暂无可复盘结果',
    description: latestRecord.value ? recordSummary(latestRecord.value) : '先去世界、探索或斗法产生结果，再回这里处理奖励和风险。',
    route: latestRecord.value ? '/' : '/world',
    action: latestRecord.value ? '回洞府' : '去世界'
  }
})
const recordFlows = computed(() => [
  {
    key: 'latest',
    label: '最近结果',
    title: latestResultCard.value?.title || latestRecord.value?.title || '暂无记录',
    description: latestResultCard.value?.summary || (latestRecord.value ? recordSummary(latestRecord.value) : '先去世界、探索或斗法产生新的修行记录。'),
    route: resultActionRoute(latestResultCard.value, '/world'),
    action: latestResultCard.value ? '按结果回流' : '去世界'
  },
  {
    key: 'reward',
    label: '收益回流',
    title: recentRewardCount.value ? `${recentRewardCount.value} 条近期奖励` : '暂无新奖励',
    description: recentRewardCount.value ? '把奖励带回背包、坊市和副业，转成下一轮战斗与探索补给。' : '奖励记录会提示哪些产出需要整理。',
    route: recentRewardCount.value ? '/inventory' : '/world',
    action: recentRewardCount.value ? '整理背包' : '继续游历'
  },
  {
    key: 'compare',
    label: '复盘方向',
    title: latestRecord.value ? typeLabel(latestRecord.value.type) : '未开始',
    description: latestRecord.value?.type === 'BATTLE' ? '战报用于判断是否需要补给、功法或重新选择目标。' : latestRecord.value?.type === 'EXPLORE' ? '探索详情用于判断是否继续线索、转秘境或回城整备。' : '按主循环推进后，这里会沉淀可复盘的关键结果。',
    route: latestRecord.value?.type === 'BATTLE' ? '/battle' : latestRecord.value?.type === 'EXPLORE' ? '/explore' : '/',
    action: latestRecord.value?.type === 'BATTLE' ? '再备战' : latestRecord.value?.type === 'EXPLORE' ? '继续探索' : '回洞府'
  },
  {
    key: 'mainline',
    label: '回到主线',
    title: '复盘后继续推进',
    description: '确认收益和风险后回世界找地标，或回洞府把记录转成下一轮整备。',
    route: resultActionRoute(latestResultCard.value, '/world'),
    action: '继续主线'
  }
])
const recordFlowChips = computed(() => [
  primaryRecordAction.value.label,
  `记录 ${records.value.length}`,
  `战报 ${battles.value.length}`,
  `奖励 ${rewards.value.length}`
])
const recordFlowStates = computed(() => [
  {
    label: '最新类型',
    title: latestRecord.value ? typeLabel(latestRecord.value.type) : '暂无记录',
    description: latestRecord.value ? recordSummary(latestRecord.value) : '先产生一次游历、斗法或奖励结果。'
  },
  {
    label: '结果卡',
    title: latestResultCard.value?.title || '暂无待处理结果卡',
    description: latestResultCard.value?.summary || '有明确后续行动的结果会优先展示在这里。'
  },
  {
    label: '回流出口',
    title: '背包 / 坊市 / 副业 / 世界',
    description: '复盘只做判断，产出和风险最终回到整备与下一轮行动。'
  }
])

const typeLabel = (type: string) => {
  const labels: Record<string, string> = { REWARD: '奖励', BATTLE: '战斗', EXPLORE: '探索', ITEM_USE: '服丹', ACTION: '行为' }
  return labels[type] || formatSourceType(type)
}

const typeIcon = (type: string) => {
  const icons = { REWARD: Gift, BATTLE: Swords, EXPLORE: ScrollText, ITEM_USE: PackageCheck, ACTION: Activity }
  return icons[type as keyof typeof icons] || History
}

const formatTime = (value: string | null) => {
  if (!value) return '未结算'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const recordSummary = (record: TimelineRecord) => {
  if (record.type === 'REWARD') {
    const [sourceType, sourceId] = record.summary.split(' · ')
    const parts = [sourceType || formatSourceType(sourceType)]
    if (sourceId && sourceId !== 'null') parts.push(formatDetailValue('sourceId', sourceId))
    return parts.join(' · ')
  }
  if (record.type === 'EXPLORE') {
    const [status, choice] = record.summary.split(' · ')
    return choice ? `${formatStatus(status)} · ${formatDetailValue('choice', choice)}` : formatStatus(status)
  }
  if (record.type === 'ACTION') {
    const match = record.summary.match(/^([A-Z0-9_]+)\s+x(\d+)$/)
    return match ? `${formatTaskType(match[1])} x${match[2]}` : record.summary
  }
  return record.summary
}

const jsonLines = (json: string | null, limit = 6) => {
  if (!json) return []
  try {
    const detail = JSON.parse(json)
    if (Array.isArray(detail)) return detail.map((item) => String(item)).slice(0, limit)
    const lines: string[] = []
    if (Array.isArray(detail.narrative)) lines.push(...detail.narrative.map((item: unknown) => String(item)))
    if (Array.isArray(detail.messages)) lines.push(...detail.messages.map((item: unknown) => String(item)))
    if (typeof detail.success === 'boolean') lines.unshift(detail.success ? '结果：成功' : '结果：失败')
    if (detail.exp) lines.push(`修为 +${detail.exp}`)
    if (detail.spiritStone) lines.push(`灵石 +${detail.spiritStone}`)
    if (Array.isArray(detail.items) && detail.items.length > 0) lines.push(`物品 ${detail.items.map((item: { code?: string; quantity?: number }) => `${formatItemCode(item.code)} x${item.quantity || 1}`).join('、')}`)
    Object.entries(detail)
      .filter(([key]) => !['narrative', 'messages', 'success', 'exp', 'spiritStone', 'items'].includes(key))
      .forEach(([key, value]) => {
        if (typeof value !== 'object') lines.push(`${formatDetailKey(key)}：${formatDetailValue(key, value)}`)
      })
    return lines.length > 0 ? lines.slice(0, limit) : ['明细已记录']
  } catch { return ['明细待辨'] }
}

const rewardText = (rewardJson: string) => {
  const lines = formatRewardLines(rewardJson, '无奖励明细')
  return lines.length ? lines : ['无奖励明细']
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [timeline, battleHistory, explorationHistory, rewardRecords] = await Promise.all([
      api.timelineRecords(), api.battleHistory(), api.explorationHistory(), api.rewardHistory()
    ])
    records.value = timeline
    battles.value = battleHistory
    explorations.value = explorationHistory
    rewards.value = rewardRecords
  } catch (err) {
    error.value = err instanceof Error ? err.message : '记录加载失败'
  } finally {
    loading.value = false
  }
}

const applyRecordFlow = async (flow: { route: string }) => {
  await router.push(flow.route)
}

const applyPrimaryRecordAction = async () => {
  await router.push(primaryRecordAction.value.route)
}

onMounted(load)
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="flex-col gap-4" style="height: 100%;">

      <ModuleFlowPanel
        eyebrow="复盘主行动"
        :title="primaryRecordAction.title"
        :description="primaryRecordAction.description"
        :chips="recordFlowChips"
        :states="recordFlowStates"
        :flows="recordFlows"
        :primary-action="primaryRecordAction.action"
        :busy="loading"
        @primary="applyPrimaryRecordAction"
        @flow="applyRecordFlow">
        <template #actions>
          <button class="btn btn-ghost" type="button" @click="activeView = 'recent'">看最近</button>
          <button class="btn btn-ghost" type="button" @click="activeView = 'reward'">看奖励</button>
          <button class="btn btn-ghost" type="button" @click="router.push('/inventory')">整理背包</button>
        </template>
      </ModuleFlowPanel>

      <div class="record-view-control">
        <div>
          <span class="text-label">复盘视角</span>
          <strong>{{ activeRecordMode.label }} · {{ activeRecordCount }} 条</strong>
          <small>{{ activeRecordMode.description }}</small>
        </div>
        <div class="record-view-control__actions">
          <label class="record-mode-select">
            <span class="text-label">切换</span>
            <select v-model="activeView" aria-label="切换记录复盘视角">
              <option v-for="mode in recordViewModes" :key="mode.key" :value="mode.key">{{ mode.label }}</option>
            </select>
          </label>
          <button class="btn btn-small btn-primary" type="button" @click="router.push(activeRecordAction.route)">
            {{ activeRecordAction.label }}
          </button>
        </div>
      </div>

      <!-- 记录列表区 -->
      <div class="flex-col" style="flex: 1; overflow: hidden;">
        <div class="scroll-area text-flow">

          <!-- 时间线 -->
          <template v-if="activeView === 'recent'">
            <div class="text-row" v-for="record in filteredRecords" :key="record.id" style="align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col items-center" style="margin-right: 12px; margin-top: 2px; color: var(--color-primary);">
                  <component :is="typeIcon(record.type)" :size="16" />
                </div>
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value" style="font-size: 14px;">{{ record.title }} <span class="tag" style="margin-left: 8px;">{{ typeLabel(record.type) }}</span></span>
                    <span class="text-label" style="font-size: 12px;">{{ formatTime(record.createdAt) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 13px;">{{ recordSummary(record) }}</span>

                  <ResultFlowCard
                    v-if="record.resultCard"
                    class="compact-result-card"
                    :card="record.resultCard"
                    compact />

                  <div v-else-if="jsonLines(record.detailJson).length" class="flex-row flex-wrap gap-1" style="margin-top: 4px;">
                    <span v-for="line in jsonLines(record.detailJson)" :key="line" class="tag" style="background: transparent; border: 1px solid var(--color-border); color: var(--color-text); padding: 2px 6px;">
                      {{ line }}
                    </span>
                  </div>
                </div>
              </div>
            </div>
            <div v-if="filteredRecords.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
              {{ loading ? '翻阅手札中...' : '暂无修行记录。' }}
            </div>
          </template>

          <!-- 战报 -->
          <template v-else-if="activeView === 'battle'">
            <div class="text-row" v-for="battle in battles" :key="battle.id" style="align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col items-center" style="margin-right: 12px; margin-top: 2px; color: var(--color-danger);">
                  <Swords :size="16" />
                </div>
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value" :style="{ color: battle.result === 'WIN' ? 'var(--color-success)' : 'var(--color-danger)' }">{{ battle.result === 'WIN' ? '战斗胜利' : '战斗失败' }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ formatTime(battle.createdAt) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 13px;">{{ formatBattleType(battle.battleType) }} · 对手已记录</span>

                  <div class="flex-col gap-1" style="margin-top: 4px; padding-left: 8px; border-left: 2px solid var(--color-border);">
                    <span v-for="line in jsonLines(battle.battleLogJson, 10)" :key="line" class="text-label" style="font-size: 12px;">{{ line }}</span>
                  </div>
                </div>
              </div>
            </div>
            <div v-if="battles.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
              暂无战报。
            </div>
          </template>

          <!-- 探索 -->
          <template v-else-if="activeView === 'explore'">
            <div class="text-row" v-for="explore in explorations" :key="explore.id" style="align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col items-center" style="margin-right: 12px; margin-top: 2px; color: var(--color-primary);">
                  <ScrollText :size="16" />
                </div>
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value">{{ formatStatus(explore.status) }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ formatTime(explore.resolvedAt || explore.createdAt) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 13px;">选择：{{ explore.selectedChoice ? formatDetailValue('choice', explore.selectedChoice) : '未决断' }}</span>

                  <div v-if="jsonLines(explore.resultJson, 10).length" class="flex-col gap-1" style="margin-top: 4px; padding-left: 8px; border-left: 2px solid var(--color-border);">
                    <span v-for="line in jsonLines(explore.resultJson, 10)" :key="line" class="text-label" style="font-size: 12px;">{{ line }}</span>
                  </div>
                </div>
              </div>
            </div>
            <div v-if="explorations.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
              暂无探索详情。
            </div>
          </template>

          <!-- 奖励 -->
          <template v-else>
            <div class="text-row" v-for="reward in rewards" :key="reward.id" style="align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col items-center" style="margin-right: 12px; margin-top: 2px; color: var(--color-warning);">
                  <Gift :size="16" />
                </div>
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value">{{ reward.sourceTypeName || formatSourceType(reward.sourceType) }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ formatTime(reward.createdAt) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 13px;">来源：{{ reward.sourceName || formatDetailValue('sourceId', reward.sourceId) }}</span>

                  <div class="flex-row flex-wrap gap-1" style="margin-top: 4px;">
                    <span v-for="line in rewardText(reward.rewardJson)" :key="line" class="tag" style="background: transparent; border: 1px solid var(--color-border); color: var(--color-text); padding: 2px 6px;">
                      {{ line }}
                    </span>
                  </div>
                </div>
              </div>
            </div>
            <div v-if="rewards.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
              暂无奖励记录。
            </div>
          </template>

        </div>
      </div>

    </div>
  </div>
</template>
