<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { CheckCircle2, Clock3, Play, RefreshCcw, XCircle } from '@lucide/vue'
import { api, type LongTaskList, type LongTaskTemplate, type PlayerLongTask, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatItemCode, formatSlotType, formatStatus, formatTaskType } from '../utils/format'

const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()

const playerStore = usePlayerStore()
const data = ref<LongTaskList>({ templates: [], tasks: [] })
const messages = ref<string[]>([])
const loading = ref(false)
const actingCode = ref('')
const tick = ref(Date.now())
let timer: number | undefined

const activeTasks = computed(() => data.value.tasks.filter((task) => task.status === 'RUNNING' || task.status === 'READY'))
const historyTasks = computed(() => data.value.tasks.filter((task) => task.status !== 'RUNNING' && task.status !== 'READY').slice(0, 12))

const costText = (json: string) => {
  const cost = readJson(json)
  const spiritStone = Number(cost.spiritStone || 0)
  return spiritStone > 0 ? `${spiritStone} 灵石` : '无消耗'
}

const rewardText = (json: string) => {
  const reward = readJson(json)
  const parts: string[] = []
  if (Number(reward.exp || 0) > 0) {
    parts.push(`${reward.exp} 修为`)
  }
  if (Number(reward.spiritStone || 0) > 0) {
    parts.push(`${reward.spiritStone} 灵石`)
  }
  if (Array.isArray(reward.items)) {
    reward.items.forEach((item: { code?: string; quantity?: number }) => {
      parts.push(`${formatItemCode(item.code)} x${item.quantity || 1}`)
    })
  }
  return parts.length > 0 ? parts.join(' / ') : '无奖励'
}

const readJson = (json: string) => {
  try {
    return JSON.parse(json || '{}')
  } catch {
    return {}
  }
}

const formatDuration = (minutes: number) => {
  const hours = Math.floor(minutes / 60)
  const rest = minutes % 60
  if (hours > 0 && rest > 0) {
    return `${hours} 小时 ${rest} 分钟`
  }
  if (hours > 0) {
    return `${hours} 小时`
  }
  return `${minutes} 分钟`
}

const formatRemaining = (task: PlayerLongTask) => {
  tick.value
  if (isTaskReady(task)) {
    return '可领取'
  }
  const seconds = Math.max(0, Math.floor((new Date(task.finishAt).getTime() - Date.now()) / 1000))
  if (seconds <= 0) {
    return '可领取'
  }
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const rest = seconds % 60
  if (hours > 0) {
    return `${hours} 小时 ${minutes} 分钟`
  }
  if (minutes > 0) {
    return `${minutes} 分 ${rest} 秒`
  }
  return `${rest} 秒`
}

const isTaskReady = (task: PlayerLongTask) => {
  tick.value
  return task.status === 'READY' || (task.status === 'RUNNING' && new Date(task.finishAt).getTime() <= Date.now())
}

const statusLabel = (status: string) => {
  return formatStatus(status)
}

const taskTypeLabel = (type: string) => {
  return formatTaskType(type)
}

const load = async () => {
  loading.value = true
  try {
    data.value = await api.longTasks()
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
  data.value = await api.longTasks()
  window.dispatchEvent(new CustomEvent('xiuxian:long-task-changed'))
}

const startTask = async (template: LongTaskTemplate) => {
  actingCode.value = template.code
  try {
    const result = await api.startLongTask(template.code)
    await refreshAfterAction(result.player, result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '开始失败')
  } finally {
    actingCode.value = ''
  }
}

const claimTask = async (task: PlayerLongTask) => {
  actingCode.value = `claim-${task.id}`
  try {
    const result = await api.claimLongTask(task.id)
    await refreshAfterAction(result.player, result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '领取失败')
  } finally {
    actingCode.value = ''
  }
}

const cancelTask = async (task: PlayerLongTask) => {
  actingCode.value = `cancel-${task.id}`
  try {
    const result = await api.cancelLongTask(task.id)
    await refreshAfterAction(result.player, result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '取消失败')
  } finally {
    actingCode.value = ''
  }
}

onMounted(() => {
  load()
  timer = window.setInterval(() => {
    tick.value = Date.now()
  }, 1000)
})

onUnmounted(() => {
  if (timer) {
    window.clearInterval(timer)
  }
})
</script>

<template>
  <section class="notice-bar">
    <strong>长期派遣</strong>
    <span>{{ messages[0] || '选择一个长期任务，离线等待完成后回来领取奖励。' }}</span>
  </section>

  <section class="section-heading">
    <div>
      <p class="eyebrow">Dispatch</p>
      <h2>可派遣任务</h2>
    </div>
    <button class="ghost-button" type="button" :disabled="loading" @click="load">
      <RefreshCcw :size="16" />
      刷新
    </button>
  </section>

  <section class="task-grid">
    <article v-for="template in data.templates" :key="template.code" class="task-card">
      <div class="panel-title">
        <div>
          <h3>{{ template.name }}</h3>
          <p>{{ taskTypeLabel(template.taskType) }} · {{ formatSlotType(template.slotType) }}</p>
        </div>
        <span class="status-tag">{{ formatDuration(template.durationMinutes) }}</span>
      </div>
      <dl class="compact-list">
        <div>
          <dt>消耗</dt>
          <dd>{{ costText(template.costJson) }}</dd>
        </div>
        <div>
          <dt>奖励</dt>
          <dd>{{ rewardText(template.rewardJson) }}</dd>
        </div>
      </dl>
      <button class="primary-action" type="button" :disabled="Boolean(actingCode) || !template.available" @click="startTask(template)">
        <Play :size="16" />
        {{ template.available ? (actingCode === template.code ? '处理中' : '开始') : template.lockedReason }}
      </button>
    </article>
  </section>

  <section class="dashboard-grid two-columns">
    <article class="panel-block">
      <div class="panel-title">
        <h2>进行中</h2>
        <span class="status-tag">{{ activeTasks.length }}</span>
      </div>
      <div v-if="activeTasks.length === 0" class="empty-state">暂无长期任务。</div>
      <div v-for="task in activeTasks" :key="task.id" class="record-item task-row">
        <Clock3 :size="18" />
        <div>
          <strong>{{ task.name }}</strong>
          <span>{{ statusLabel(task.status) }} · {{ formatRemaining(task) }}</span>
        </div>
        <div class="row-actions">
          <button v-if="isTaskReady(task)" class="icon-button" type="button" title="领取" :disabled="Boolean(actingCode)" @click="claimTask(task)">
            <CheckCircle2 :size="16" />
          </button>
          <button v-else class="icon-button" type="button" title="取消" :disabled="Boolean(actingCode)" @click="cancelTask(task)">
            <XCircle :size="16" />
          </button>
        </div>
      </div>
    </article>

    <article class="panel-block">
      <div class="panel-title">
        <h2>派遣记录</h2>
        <span class="status-tag">{{ historyTasks.length }}</span>
      </div>
      <div v-if="historyTasks.length === 0" class="empty-state">暂无历史记录。</div>
      <div v-for="task in historyTasks" :key="task.id" class="record-item">
        <CheckCircle2 v-if="task.status === 'CLAIMED'" :size="18" />
        <XCircle v-else :size="18" />
        <div>
          <strong>{{ task.name }}</strong>
          <span>{{ statusLabel(task.status) }} · {{ rewardText(task.rewardJson) }}</span>
        </div>
      </div>
    </article>
  </section>
</template>
