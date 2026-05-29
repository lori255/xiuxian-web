<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { CheckCircle2, Clock3, Play, RefreshCcw, XCircle } from '@lucide/vue'
import { api, type LongTaskList, type LongTaskTemplate, type PlayerLongTask, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatRewardJson, formatSlotType, formatStatus, formatTaskType } from '../utils/format'
import Modal from '../components/Modal.vue'

const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()

const playerStore = usePlayerStore()
const data = ref<LongTaskList>({ templates: [], tasks: [] })
const messages = ref<string[]>([])
const loading = ref(false)
const actingCode = ref('')
const tick = ref(Date.now())
const lastLoadedAt = ref(Date.now())
const error = ref('')
const pendingCancelTask = ref<PlayerLongTask | null>(null)
let timer: number | undefined
let readyRefreshInFlight = false

const activeTasks = computed(() => data.value.tasks.filter((task) => task.status === 'RUNNING' || task.status === 'READY'))
const historyTasks = computed(() => data.value.tasks.filter((task) => task.status !== 'RUNNING' && task.status !== 'READY').slice(0, 12))

const readJson = (json: string) => {
  try { return JSON.parse(json || '{}') } catch { return {} }
}

const costText = (json: string) => {
  const cost = readJson(json)
  const spiritStone = Number(cost.spiritStone || 0)
  return spiritStone > 0 ? `${spiritStone} 灵石` : '无消耗'
}

const rewardText = (json: string) => {
  return formatRewardJson(json, '无固定收益')
}

const formatDuration = (minutes: number) => {
  const hours = Math.floor(minutes / 60)
  const rest = minutes % 60
  if (hours > 0 && rest > 0) return `${hours}时${rest}分`
  if (hours > 0) return `${hours}小时`
  return `${minutes}分钟`
}

const remainingSeconds = (task: PlayerLongTask) => {
  tick.value
  if (task.status === 'READY') return 0
  if (task.status !== 'RUNNING') return Math.max(0, task.remainingSeconds || 0)
  const elapsed = Math.floor((Date.now() - lastLoadedAt.value) / 1000)
  return Math.max(0, (task.remainingSeconds || 0) - elapsed)
}

const formatRemaining = (task: PlayerLongTask) => {
  if (isTaskReady(task)) return '可领取'
  const seconds = remainingSeconds(task)
  if (task.status === 'RUNNING' && seconds <= 0) return '确认中'
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const rest = seconds % 60
  if (hours > 0) return `${hours}小时${minutes}分`
  if (minutes > 0) return `${minutes}分${rest}秒`
  return `${rest}秒`
}

const isTaskReady = (task: PlayerLongTask) => {
  return task.status === 'READY'
}

const isWaitingForReady = (task: PlayerLongTask) => {
  return task.status === 'RUNNING' && remainingSeconds(task) <= 0
}

const statusLabel = (status: string) => formatStatus(status)
const taskTypeLabel = (type: string) => formatTaskType(type)

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    data.value = await api.longTasks()
    lastLoadedAt.value = Date.now()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  } finally {
    loading.value = false
  }
}

const refreshAfterAction = async (player: PlayerProfile, actionMessages: string[]) => {
  playerStore.setPlayer(player)
  emit('profile-updated', player)
  messages.value.unshift(...actionMessages)
  data.value = await api.longTasks()
  lastLoadedAt.value = Date.now()
  window.dispatchEvent(new CustomEvent('xiuxian:long-task-changed'))
}

const refreshReadyTasks = async () => {
  if (readyRefreshInFlight || loading.value) return
  const shouldRefresh = data.value.tasks.some((task) => task.status === 'RUNNING' && remainingSeconds(task) <= 0)
  if (!shouldRefresh) return
  readyRefreshInFlight = true
  try {
    await load()
    window.dispatchEvent(new CustomEvent('xiuxian:long-task-changed'))
  } finally {
    readyRefreshInFlight = false
  }
}

const handleLongTasksUpdated = () => {
  void load()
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
    pendingCancelTask.value = null
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '取消失败')
  } finally {
    actingCode.value = ''
  }
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:long-task-changed', handleLongTasksUpdated)
  timer = window.setInterval(() => {
    tick.value = Date.now()
    void refreshReadyTasks()
  }, 1000)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:long-task-changed', handleLongTasksUpdated)
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="split-view">
      <!-- 左侧：进行中与日志 -->
      <aside class="split-pane-narrow text-flow">
        <h2>任务总览</h2>
        <hr />

        <h3 class="text-label">进行中的派遣 ({{ activeTasks.length }})</h3>
        <div class="scroll-area flex-col gap-2" style="max-height: 250px;">
          <div v-for="task in activeTasks" :key="task.id" class="list-item" style="padding: 12px; border: 1px solid var(--color-border); border-radius: 8px; margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center; background: var(--color-surface);">
            <div class="flex-col gap-1">
              <span class="text-value">{{ task.name }}</span>
              <span class="text-label" style="font-size: 12px; color: var(--color-warning);">{{ formatRemaining(task) }}</span>
            </div>
            <div class="flex-row gap-2">
              <button v-if="isTaskReady(task)" class="btn btn-small btn-primary" :disabled="Boolean(actingCode)" @click="claimTask(task)">领取</button>
              <button v-else-if="isWaitingForReady(task)" class="btn btn-small btn-ghost" disabled>确认中</button>
              <button v-else class="btn btn-small btn-danger" :disabled="Boolean(actingCode)" @click="pendingCancelTask = task">撤回</button>
            </div>
          </div>
          <div v-if="activeTasks.length === 0" class="text-label" style="font-size: 12px;">暂无进行中的派遣。</div>
        </div>

        <h3 class="text-label" style="margin-top: 16px;">派遣历史 (最近{{ historyTasks.length }}条)</h3>
        <div class="scroll-area text-flow">
          <div v-for="task in historyTasks" :key="task.id" class="flex-col gap-1" style="padding: 8px 0; border-bottom: 1px dashed var(--color-border);">
            <div class="flex-row items-center gap-2">
              <span class="tag" :class="task.status === 'CLAIMED' ? 'tag-success' : 'tag-danger'">{{ statusLabel(task.status) }}</span>
              <span class="text-value" style="font-size: 13px;">{{ task.name }}</span>
            </div>
            <span class="text-label" style="font-size: 12px;">收益：{{ rewardText(task.rewardJson) }}</span>
          </div>
        </div>
      </aside>

      <!-- 右侧：可派遣任务 -->
      <main class="split-pane">
        <div class="flex-row items-center justify-between" style="margin-bottom: 16px;">
          <h2>可派遣目标</h2>
          <button class="btn btn-ghost btn-small" :disabled="loading" @click="load">
            <RefreshCcw :size="14" style="margin-right: 4px;" />
            刷新
          </button>
        </div>
        <hr style="margin-top: 0;" />

        <div class="scroll-area text-flow">
          <div v-for="template in data.templates" :key="template.code" class="list-item" style="padding: 16px; background: var(--color-surface-muted); border-radius: 8px; margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center;">
            <div class="flex-row items-center gap-4" style="width: 100%;">

              <div class="flex-col gap-1" style="width: 40%;">
                <div class="flex-row items-center gap-2">
                  <span class="text-value">{{ template.name }}</span>
                  <span class="tag">{{ taskTypeLabel(template.taskType) }}</span>
                </div>
                <span class="text-label" style="font-size: 12px;">耗时 {{ formatDuration(template.durationMinutes) }} · {{ formatSlotType(template.slotType) }}</span>
              </div>

              <div class="flex-col gap-1" style="width: 40%; font-size: 13px;">
                <span class="text-label">预计收益：<span style="color: var(--color-success);">{{ rewardText(template.rewardJson) }}</span></span>
                <span class="text-label">所需消耗：<span style="color: var(--color-warning);">{{ costText(template.costJson) }}</span></span>
              </div>

              <div class="flex-col gap-2" style="width: 20%; align-items: flex-end;">
                <button class="btn btn-primary" :disabled="Boolean(actingCode) || !template.available" @click="startTask(template)">
                  <Play :size="14" style="margin-right: 4px;" />
                  {{ template.available ? (actingCode === template.code ? '派遣中' : '开始派遣') : template.lockedReason }}
                </button>
              </div>

            </div>
          </div>
        </div>
	      </main>
	    </div>
	  </div>

  <Modal v-if="pendingCancelTask" :show="true" @update:show="pendingCancelTask = null" title="确认撤回派遣" tag="危险操作">
    <div class="text-flow">
      <span class="text-label">撤回后该派遣会取消，当前进度不会领取奖励。</span>
      <div class="flex-col gap-1" style="padding: 12px; border: 1px solid var(--color-border); border-radius: 6px; background: var(--color-surface-muted);">
        <span class="text-label">派遣目标</span>
        <span class="text-value">{{ pendingCancelTask.name }}</span>
        <span class="text-label">剩余 {{ formatRemaining(pendingCancelTask) }}</span>
      </div>
    </div>
    <template #footer>
      <button class="btn btn-ghost" :disabled="Boolean(actingCode)" @click="pendingCancelTask = null">取消</button>
      <button class="btn btn-danger" :disabled="Boolean(actingCode)" @click="cancelTask(pendingCancelTask)">{{ actingCode ? '处理中' : '确认撤回' }}</button>
    </template>
  </Modal>
</template>
