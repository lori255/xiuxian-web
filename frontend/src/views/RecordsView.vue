<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Activity, Gift, History, PackageCheck, ScrollText, Swords } from '@lucide/vue'
import { api, type TimelineRecord } from '../services/api'

const records = ref<TimelineRecord[]>([])
const activeType = ref('ALL')
const error = ref('')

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
  return labels[type] || type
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

const formatTime = (value: string) => {
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value))
}

const detailLines = (detailJson: string | null) => {
  if (!detailJson) {
    return []
  }
  try {
    const detail = JSON.parse(detailJson)
    if (Array.isArray(detail)) {
      return detail.map((item) => String(item)).slice(0, 5)
    }
    if (detail.messages && Array.isArray(detail.messages)) {
      return detail.messages.map((item: unknown) => String(item)).slice(0, 5)
    }
    const lines: string[] = []
    if (typeof detail.success === 'boolean') {
      lines.push(detail.success ? '结果：成功' : '结果：失败')
    }
    if (detail.exp) {
      lines.push(`修为 +${detail.exp}`)
    }
    if (detail.spiritStone) {
      lines.push(`灵石 +${detail.spiritStone}`)
    }
    if (Array.isArray(detail.items) && detail.items.length > 0) {
      lines.push(`物品 ${detail.items.map((item: { code?: string; quantity?: number }) => `${item.code} x${item.quantity || 1}`).join('、')}`)
    }
    return lines.length > 0 ? lines : [JSON.stringify(detail)]
  } catch {
    return [detailJson]
  }
}

const load = async () => {
  error.value = ''
  try {
    records.value = await api.timelineRecords()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '记录加载失败'
  }
}

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>修行记录</strong>
    <span>{{ error || '探索、战斗、奖励、服丹和目标推进会汇总在这里。' }}</span>
  </section>

  <section class="records-layout">
    <article class="board-panel">
      <div class="panel-title">
        <h2>时间线</h2>
        <span>{{ filteredRecords.length }} 条</span>
      </div>

      <div class="tab-row">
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
            <ul v-if="detailLines(record.detailJson).length" class="record-detail">
              <li v-for="line in detailLines(record.detailJson)" :key="line">{{ line }}</li>
            </ul>
          </div>
        </article>
      </div>

      <p v-else class="empty-hint">暂无记录，完成一次探索、战斗或服丹后会自动出现。</p>
    </article>
  </section>
</template>
