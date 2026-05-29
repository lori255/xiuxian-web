<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Activity, Gift, History, PackageCheck, ScrollText, Swords } from '@lucide/vue'
import { api, type BattleHistory, type ExplorationHistory, type RewardRecord, type TimelineRecord } from '../services/api'
import { formatBattleType, formatDetailKey, formatDetailValue, formatItemCode, formatRewardLines, formatSourceType, formatStatus, formatTaskType } from '../utils/format'
import Tabs from '../components/Tabs.vue'
import ListItem from '../components/ListItem.vue'

const records = ref<TimelineRecord[]>([])
const battles = ref<BattleHistory[]>([])
const explorations = ref<ExplorationHistory[]>([])
const rewards = ref<RewardRecord[]>([])
const activeView = ref<'timeline' | 'battle' | 'explore' | 'reward'>('timeline')
const activeType = ref('ALL')
const error = ref('')
const loading = ref(false)

const viewTabs = [
  { key: 'timeline', label: '时间线' },
  { key: 'battle', label: '战报详情' },
  { key: 'explore', label: '探索详情' },
  { key: 'reward', label: '奖励记录' }
]

const tabs = computed(() => {
  const types = Array.from(new Set(records.value.map((record) => record.type)))
  return [{ key: 'ALL', label: '全部' }, ...types.map((type) => ({ key: type, label: typeLabel(type) }))]
})

const filteredRecords = computed(() => {
  if (activeType.value === 'ALL') return records.value
  return records.value.filter((record) => record.type === activeType.value)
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

    <div class="flex-col gap-4" style="height: 100%;">

      <!-- 视图切换 -->
      <div class="flex-row justify-between items-center" style="flex-shrink: 0;">
        <Tabs :tabs="viewTabs" v-model="activeView" :border="false" style="margin-bottom: 0;" />
        <span class="text-label">{{ loading ? '整理手札中...' : '记录长卷' }}</span>
      </div>
      <hr style="margin-top: 0; margin-bottom: 0;" />

      <!-- 二级筛选 -->
      <div v-if="activeView === 'timeline'" class="flex-row gap-2" style="flex-shrink: 0; overflow-x: auto; padding-bottom: 4px;">
        <button v-for="tab in tabs" :key="tab.key"
                class="btn btn-small" :class="activeType === tab.key ? 'btn-primary' : 'btn-ghost'"
                @click="activeType = tab.key">
          {{ tab.label }}
        </button>
      </div>

      <!-- 记录列表区 -->
      <div class="flex-col" style="flex: 1; overflow: hidden;">
        <div class="scroll-area text-flow">

          <!-- 时间线 -->
          <template v-if="activeView === 'timeline'">
            <ListItem v-for="record in filteredRecords" :key="record.id" style="margin-bottom: 12px; align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col items-center" style="margin-right: 16px; margin-top: 4px; color: var(--color-primary);">
                  <component :is="typeIcon(record.type)" :size="20" />
                </div>
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value">{{ record.title }} <span class="tag" style="margin-left: 8px;">{{ typeLabel(record.type) }}</span></span>
                    <span class="text-label" style="font-size: 12px;">{{ formatTime(record.createdAt) }}</span>
                  </div>
                  <span class="text-label">{{ recordSummary(record) }}</span>

                  <div v-if="jsonLines(record.detailJson).length" class="flex-row flex-wrap gap-2" style="margin-top: 8px;">
                    <span v-for="line in jsonLines(record.detailJson)" :key="line" class="tag" style="background: var(--color-surface); border: 1px solid var(--color-border); color: var(--color-text);">
                      {{ line }}
                    </span>
                  </div>
                </div>
              </div>
            </ListItem>
            <div v-if="filteredRecords.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
              {{ loading ? '翻阅手札中...' : '暂无修行记录。' }}
            </div>
          </template>

          <!-- 战报 -->
          <template v-else-if="activeView === 'battle'">
            <ListItem v-for="battle in battles" :key="battle.id" style="margin-bottom: 12px; align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col items-center" style="margin-right: 16px; margin-top: 4px; color: var(--color-danger);">
                  <Swords :size="20" />
                </div>
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value" :style="{ color: battle.result === 'WIN' ? 'var(--color-success)' : 'var(--color-danger)' }">{{ battle.result === 'WIN' ? '战斗胜利' : '战斗失败' }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ formatTime(battle.createdAt) }}</span>
                  </div>
                  <span class="text-label">{{ formatBattleType(battle.battleType) }} · 对手已记录</span>

                  <div class="flex-col gap-1" style="margin-top: 8px; background: var(--color-surface-muted); padding: 8px; border-radius: 4px;">
                    <span v-for="line in jsonLines(battle.battleLogJson, 10)" :key="line" class="text-label" style="font-size: 13px;">{{ line }}</span>
                  </div>
                </div>
              </div>
            </ListItem>
            <div v-if="battles.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
              暂无战报。
            </div>
          </template>

          <!-- 探索 -->
          <template v-else-if="activeView === 'explore'">
            <ListItem v-for="explore in explorations" :key="explore.id" style="margin-bottom: 12px; align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col items-center" style="margin-right: 16px; margin-top: 4px; color: var(--color-primary);">
                  <ScrollText :size="20" />
                </div>
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value">{{ formatStatus(explore.status) }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ formatTime(explore.resolvedAt || explore.createdAt) }}</span>
                  </div>
                  <span class="text-label">选择：{{ explore.selectedChoice ? formatDetailValue('choice', explore.selectedChoice) : '未决断' }}</span>

                  <div v-if="jsonLines(explore.resultJson, 10).length" class="flex-col gap-1" style="margin-top: 8px; background: var(--color-surface-muted); padding: 8px; border-radius: 4px;">
                    <span v-for="line in jsonLines(explore.resultJson, 10)" :key="line" class="text-label" style="font-size: 13px;">{{ line }}</span>
                  </div>
                </div>
              </div>
            </ListItem>
            <div v-if="explorations.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
              暂无探索详情。
            </div>
          </template>

          <!-- 奖励 -->
          <template v-else>
            <ListItem v-for="reward in rewards" :key="reward.id" style="margin-bottom: 12px; align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col items-center" style="margin-right: 16px; margin-top: 4px; color: var(--color-warning);">
                  <Gift :size="20" />
                </div>
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value">{{ reward.sourceTypeName || formatSourceType(reward.sourceType) }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ formatTime(reward.createdAt) }}</span>
                  </div>
                  <span class="text-label">来源：{{ reward.sourceName || formatDetailValue('sourceId', reward.sourceId) }}</span>

                  <div class="flex-row flex-wrap gap-2" style="margin-top: 8px;">
                    <span v-for="line in rewardText(reward.rewardJson)" :key="line" class="tag" style="background: var(--color-surface); border: 1px solid var(--color-border); color: var(--color-text);">
                      {{ line }}
                    </span>
                  </div>
                </div>
              </div>
            </ListItem>
            <div v-if="rewards.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
              暂无奖励记录。
            </div>
          </template>

        </div>
      </div>

    </div>
  </div>
</template>
