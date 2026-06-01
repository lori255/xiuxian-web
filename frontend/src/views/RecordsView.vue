<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Activity, Gift, History, PackageCheck, ScrollText, Swords } from '@lucide/vue'
import { api, type BattleHistory, type ExplorationHistory, type RewardRecord, type TimelineRecord } from '../services/api'
import { formatBattleType, formatDetailKey, formatDetailValue, formatItemCode, formatRewardLines, formatSourceType, formatStatus, formatTaskType } from '../utils/format'

const records = ref<TimelineRecord[]>([])
const battles = ref<BattleHistory[]>([])
const explorations = ref<ExplorationHistory[]>([])
const rewards = ref<RewardRecord[]>([])
const activeView = ref<'recent' | 'battle' | 'explore' | 'reward'>('recent')
const error = ref('')
const loading = ref(false)

const recordViewModes = [
  { key: 'recent', label: '最近结果', description: '按时间查看最近发生的关键记录。' },
  { key: 'battle', label: '战斗复盘', description: '查看战斗过程、胜负和回合摘要。' },
  { key: 'explore', label: '探索复盘', description: '查看探索选择、结算和事件明细。' },
  { key: 'reward', label: '收益整理', description: '查看奖励来源和具体产出。' }
]

const filteredRecords = computed(() => records.value.slice(0, 20))
const activeRecordMode = computed(() => recordViewModes.find((mode) => mode.key === activeView.value) || recordViewModes[0])
const activeRecordCount = computed(() => {
  if (activeView.value === 'recent') return filteredRecords.value.length
  if (activeView.value === 'battle') return battles.value.length
  if (activeView.value === 'explore') return explorations.value.length
  return rewards.value.length
})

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

onMounted(load)
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="records-page">

      <div class="record-view-control">
        <div>
          <span class="text-label">手札记录</span>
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
          <button class="btn btn-small btn-ghost" type="button" :disabled="loading" @click="load">
            {{ loading ? '翻阅中' : '刷新' }}
          </button>
        </div>
      </div>

      <!-- 记录列表区 -->
      <div class="records-list-shell">
        <div class="records-list">

          <!-- 时间线 -->
          <template v-if="activeView === 'recent'">
            <div class="record-row" v-for="record in filteredRecords" :key="record.id">
              <span class="record-row__icon">
                <component :is="typeIcon(record.type)" :size="16" />
              </span>
              <div class="record-row__body">
                <div class="record-row__main">
                  <strong>{{ record.title }}</strong>
                  <span class="tag">{{ typeLabel(record.type) }}</span>
                  <small>{{ formatTime(record.createdAt) }}</small>
                </div>
                <p>{{ record.resultCard?.summary || recordSummary(record) }}</p>
                <div v-if="jsonLines(record.detailJson).length" class="record-row__details">
                  <span v-for="line in jsonLines(record.detailJson, 4)" :key="line">{{ line }}</span>
                </div>
              </div>
            </div>
            <div v-if="filteredRecords.length === 0" class="record-empty">
              {{ loading ? '翻阅手札中...' : '暂无修行记录。' }}
            </div>
          </template>

          <!-- 战报 -->
          <template v-else-if="activeView === 'battle'">
            <div class="record-row" v-for="battle in battles" :key="battle.id">
              <span class="record-row__icon record-row__icon--danger"><Swords :size="16" /></span>
              <div class="record-row__body">
                <div class="record-row__main">
                  <strong :class="battle.result === 'WIN' ? 'text-success' : 'text-danger'">{{ battle.result === 'WIN' ? '战斗胜利' : '战斗失败' }}</strong>
                  <span class="tag">{{ formatBattleType(battle.battleType) }}</span>
                  <small>{{ formatTime(battle.createdAt) }}</small>
                </div>
                <p>对手已记录</p>
                <div class="record-row__details record-row__details--stack">
                  <span v-for="line in jsonLines(battle.battleLogJson, 6)" :key="line">{{ line }}</span>
                </div>
              </div>
            </div>
            <div v-if="battles.length === 0" class="record-empty">
              暂无战报。
            </div>
          </template>

          <!-- 探索 -->
          <template v-else-if="activeView === 'explore'">
            <div class="record-row" v-for="explore in explorations" :key="explore.id">
              <span class="record-row__icon"><ScrollText :size="16" /></span>
              <div class="record-row__body">
                <div class="record-row__main">
                  <strong>{{ formatStatus(explore.status) }}</strong>
                  <span class="tag">探索</span>
                  <small>{{ formatTime(explore.resolvedAt || explore.createdAt) }}</small>
                </div>
                <p>选择：{{ explore.selectedChoice ? formatDetailValue('choice', explore.selectedChoice) : '未决断' }}</p>
                <div v-if="jsonLines(explore.resultJson, 6).length" class="record-row__details record-row__details--stack">
                  <span v-for="line in jsonLines(explore.resultJson, 6)" :key="line">{{ line }}</span>
                </div>
              </div>
            </div>
            <div v-if="explorations.length === 0" class="record-empty">
              暂无探索详情。
            </div>
          </template>

          <!-- 奖励 -->
          <template v-else>
            <div class="record-row" v-for="reward in rewards" :key="reward.id">
              <span class="record-row__icon record-row__icon--warning"><Gift :size="16" /></span>
              <div class="record-row__body">
                <div class="record-row__main">
                  <strong>{{ reward.sourceTypeName || formatSourceType(reward.sourceType) }}</strong>
                  <span class="tag">奖励</span>
                  <small>{{ formatTime(reward.createdAt) }}</small>
                </div>
                <p>来源：{{ reward.sourceName || formatDetailValue('sourceId', reward.sourceId) }}</p>
                <div class="record-row__details">
                  <span v-for="line in rewardText(reward.rewardJson)" :key="line">{{ line }}</span>
                </div>
              </div>
            </div>
            <div v-if="rewards.length === 0" class="record-empty">
              暂无奖励记录。
            </div>
          </template>

        </div>
      </div>

    </div>
  </div>
</template>
