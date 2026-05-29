<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Activity, Gift, History, PackageCheck, ScrollText, Swords } from '@lucide/vue'
import { api, type BattleHistory, type ExplorationHistory, type RewardRecord, type TimelineRecord } from '../services/api'
import { formatBattleType, formatItemCode, formatRewardLines, formatSourceType, formatStatus } from '../utils/format'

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
] as const

const tabs = computed(() => {
  const types = Array.from(new Set(records.value.map((record) => record.type)))
  return [{ key: 'ALL', label: '全部' }, ...types.map((type) => ({ key: type, label: typeLabel(type) }))]
})

const filteredRecords = computed(() => {
  if (activeType.value === 'ALL') {
    return records.value
  }
  return records.value.filter((record) => record.type === activeType.value)
})

const typeLabel = (type: string) => {
  const labels: Record<string, string> = {
    REWARD: '奖励',
    BATTLE: '战斗',
    EXPLORE: '探索',
    ITEM_USE: '服丹',
    ACTION: '行为'
  }
  return labels[type] || formatSourceType(type)
}

const typeIcon = (type: string) => {
  const icons = {
    REWARD: Gift,
    BATTLE: Swords,
    EXPLORE: ScrollText,
    ITEM_USE: PackageCheck,
    ACTION: Activity
  }
  return icons[type as keyof typeof icons] || History
}

const formatTime = (value: string | null) => {
  if (!value) {
    return '未结算'
  }
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value))
}

const jsonLines = (json: string | null, limit = 6) => {
  if (!json) {
    return []
  }
  try {
    const detail = JSON.parse(json)
    if (Array.isArray(detail)) {
      return detail.map((item) => String(item)).slice(0, limit)
    }
    const lines: string[] = []
    if (Array.isArray(detail.narrative)) {
      lines.push(...detail.narrative.map((item: unknown) => String(item)))
    }
    if (Array.isArray(detail.messages)) {
      lines.push(...detail.messages.map((item: unknown) => String(item)))
    }
    if (typeof detail.success === 'boolean') {
      lines.unshift(detail.success ? '结果：成功' : '结果：失败')
    }
    if (detail.exp) {
      lines.push(`修为 +${detail.exp}`)
    }
    if (detail.spiritStone) {
      lines.push(`灵石 +${detail.spiritStone}`)
    }
    if (Array.isArray(detail.items) && detail.items.length > 0) {
      lines.push(`物品 ${detail.items.map((item: { code?: string; quantity?: number }) => `${formatItemCode(item.code)} x${item.quantity || 1}`).join('、')}`)
    }
    return lines.length > 0 ? lines.slice(0, limit) : ['明细已记录']
  } catch {
    return ['明细待辨']
  }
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
      api.timelineRecords(),
      api.battleHistory(),
      api.explorationHistory(),
      api.rewardHistory()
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
  <section class="notice-bar">
    <strong>修行记录</strong>
    <span>{{ error || '探索、战斗、奖励、服丹和目标推进会汇总在这里，可切换查看战报、探索和奖励详情。' }}</span>
  </section>

  <section class="records-layout">
    <article class="board-panel">
      <div class="panel-title">
        <h2>{{ viewTabs.find((tab) => tab.key === activeView)?.label }}</h2>
        <span>{{ loading ? '刷新中' : '最近 50 条' }}</span>
      </div>

      <div class="tab-row">
        <button
          v-for="tab in viewTabs"
          :key="tab.key"
          type="button"
          :class="{ active: activeView === tab.key }"
          :disabled="loading"
          @click="activeView = tab.key"
        >
          {{ tab.label }}
        </button>
      </div>

      <template v-if="activeView === 'timeline'">
        <div class="tab-row compact-tabs">
          <button
            v-for="tab in tabs"
            :key="tab.key"
            type="button"
            :class="{ active: activeType === tab.key }"
            @click="activeType = tab.key"
          >
            {{ tab.label }}
          </button>
        </div>

        <div v-if="filteredRecords.length" class="record-timeline">
          <article v-for="record in filteredRecords" :key="record.id" class="record-item">
            <div class="record-marker">
              <component :is="typeIcon(record.type)" :size="18" />
            </div>
            <div class="record-body">
              <header>
                <div>
                  <strong>{{ record.title }}</strong>
                  <span>{{ typeLabel(record.type) }} · {{ record.summary }}</span>
                </div>
                <time>{{ formatTime(record.createdAt) }}</time>
              </header>
              <ul v-if="jsonLines(record.detailJson).length" class="record-detail">
                <li v-for="line in jsonLines(record.detailJson)" :key="line">{{ line }}</li>
              </ul>
            </div>
          </article>
        </div>
        <p v-else class="empty-hint">{{ loading ? '正在读取记录。' : '暂无记录，完成一次探索、战斗或服丹后会自动出现。' }}</p>
      </template>

      <template v-else-if="activeView === 'battle'">
        <div v-if="battles.length" class="record-timeline">
          <article v-for="battle in battles" :key="battle.id" class="record-item">
            <div class="record-marker">
              <Swords :size="18" />
            </div>
            <div class="record-body">
              <header>
                <div>
                  <strong>{{ battle.result === 'WIN' ? '战斗胜利' : '战斗失败' }}</strong>
                  <span>{{ formatBattleType(battle.battleType) }} · 对手已记录</span>
                </div>
                <time>{{ formatTime(battle.createdAt) }}</time>
              </header>
              <ul class="record-detail">
                <li v-for="line in jsonLines(battle.battleLogJson, 10)" :key="line">{{ line }}</li>
              </ul>
            </div>
          </article>
        </div>
        <p v-else class="empty-hint">{{ loading ? '正在读取战报。' : '暂无战报。' }}</p>
      </template>

      <template v-else-if="activeView === 'explore'">
        <div v-if="explorations.length" class="record-timeline">
          <article v-for="explore in explorations" :key="explore.id" class="record-item">
            <div class="record-marker">
              <ScrollText :size="18" />
            </div>
            <div class="record-body">
              <header>
                <div>
                  <strong>{{ formatStatus(explore.status) }}</strong>
                  <span>探索区域与事件已记录 · 选择 {{ explore.selectedChoice ? '已选择' : '未选择' }}</span>
                </div>
                <time>{{ formatTime(explore.resolvedAt || explore.createdAt) }}</time>
              </header>
              <ul v-if="jsonLines(explore.resultJson, 10).length" class="record-detail">
                <li v-for="line in jsonLines(explore.resultJson, 10)" :key="line">{{ line }}</li>
              </ul>
            </div>
          </article>
        </div>
        <p v-else class="empty-hint">{{ loading ? '正在读取探索记录。' : '暂无探索详情。' }}</p>
      </template>

      <template v-else>
        <div v-if="rewards.length" class="record-timeline">
          <article v-for="reward in rewards" :key="reward.id" class="record-item">
            <div class="record-marker">
              <Gift :size="18" />
            </div>
            <div class="record-body">
              <header>
                <div>
                  <strong>{{ formatSourceType(reward.sourceType) }}</strong>
                  <span>{{ reward.sourceId }}</span>
                </div>
                <time>{{ formatTime(reward.createdAt) }}</time>
              </header>
              <ul class="record-detail">
                <li v-for="line in rewardText(reward.rewardJson)" :key="line">{{ line }}</li>
              </ul>
            </div>
          </article>
        </div>
        <p v-else class="empty-hint">{{ loading ? '正在读取奖励记录。' : '暂无奖励记录。' }}</p>
      </template>
    </article>
  </section>
</template>
