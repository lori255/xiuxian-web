<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { CheckCircle2, Clock3, Play, RefreshCcw, XCircle } from '@lucide/vue'
import { useRoute, useRouter } from 'vue-router'
import { api, type LongTaskList, type LongTaskTemplate, type PlayerLongTask, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatRewardJson, formatSlotType, formatStatus, formatTaskType } from '../utils/format'
import { readMaterialIntent } from '../utils/materialIntent'
import CompactLog from '../components/CompactLog.vue'
import Modal from '../components/Modal.vue'
import MaterialIntentStrip from '../components/MaterialIntentStrip.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'

const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()

const router = useRouter()
const route = useRoute()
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

type DispatchFlow = {
  key: 'arrange' | 'wait' | 'claim' | 'return'
  label: string
  title: string
  description: string
  action: string
  route: string
  active?: boolean
}

const professionMaterialIntent = computed(() => readMaterialIntent(route.query))

const activeTasks = computed(() => data.value.tasks.filter((task) => task.status === 'RUNNING' || task.status === 'READY'))
const historyTasks = computed(() => data.value.tasks.filter((task) => task.status !== 'RUNNING' && task.status !== 'READY').slice(0, 12))
const readyTasks = computed(() => activeTasks.value.filter((task) => task.status === 'READY'))
const runningTasks = computed(() => activeTasks.value.filter((task) => task.status === 'RUNNING'))
const availableTemplates = computed(() => data.value.templates.filter((template) => template.available))
const intentMatchedTemplates = computed(() => {
  const intent = professionMaterialIntent.value
  if (!intent) return []
  return availableTemplates.value.filter((template) => templateMatchesMaterialIntent(template))
})
const sortedTemplates = computed(() => {
  const intent = professionMaterialIntent.value
  if (!intent) return data.value.templates
  return [...data.value.templates].sort((left, right) => Number(templateMatchesMaterialIntent(right)) - Number(templateMatchesMaterialIntent(left)))
})
const nextTemplate = computed(() => intentMatchedTemplates.value[0] || availableTemplates.value[0] || data.value.templates[0] || null)
const dispatchFlows = computed<DispatchFlow[]>(() => [
  {
    key: 'arrange',
    label: '安排目标',
    title: professionMaterialIntent.value && intentMatchedTemplates.value.length ? `匹配 ${professionMaterialIntent.value.materialName}` : availableTemplates.value.length ? `${availableTemplates.value.length} 个目标可派` : '暂无可派目标',
    description: nextTemplate.value ? `${nextTemplate.value.name} · ${formatDuration(nextTemplate.value.durationMinutes)} · ${rewardText(nextTemplate.value.rewardJson)}` : '解锁设施或提升条件后会开放更多派遣。',
    action: availableTemplates.value.length ? '开始派遣' : '去设施',
    route: availableTemplates.value.length ? '/long-tasks' : '/facilities',
    active: readyTasks.value.length === 0 && runningTasks.value.length === 0 && availableTemplates.value.length > 0
  },
  {
    key: 'wait',
    label: '等待执行',
    title: runningTasks.value.length ? `${runningTasks.value.length} 个执行中` : '没有执行中的派遣',
    description: runningTasks.value[0] ? `${runningTasks.value[0].name} · ${formatRemaining(runningTasks.value[0])}` : '派遣适合处理离线收益和材料补口。',
    action: runningTasks.value.length ? '看进度' : '安排目标',
    route: '/long-tasks',
    active: readyTasks.value.length === 0 && runningTasks.value.length > 0
  },
  {
    key: 'claim',
    label: '领取回收',
    title: readyTasks.value.length ? `${readyTasks.value.length} 个可领取` : '暂无可回收',
    description: readyTasks.value[0] ? `${readyTasks.value[0].name} · ${rewardText(readyTasks.value[0].rewardJson)}` : '领取后奖励会回流到背包、坊市、副业和修炼准备。',
    action: readyTasks.value.length ? '全部领取' : '回洞府',
    route: readyTasks.value.length ? '/long-tasks' : '/',
    active: readyTasks.value.length > 0
  },
  {
    key: 'return',
    label: '回流整备',
    title: readyTasks.value.length ? '先领取再整理背包' : historyTasks.value.length ? '处理派遣产出' : '回到主循环',
    description: '派遣奖励先回背包，再分流到坊市变现、副业炼制、构筑或世界主线。',
    action: readyTasks.value.length ? '领取后整理' : '整理背包',
    route: '/inventory',
    active: readyTasks.value.length === 0 && runningTasks.value.length === 0 && availableTemplates.value.length === 0
  }
])
const dispatchFlowChips = computed(() => [
  primaryDispatchAction.value.label,
  `可领 ${readyTasks.value.length}`,
  `执行中 ${runningTasks.value.length}`,
  `可派 ${availableTemplates.value.length}`
])
const dispatchFlowStates = computed(() => [
  {
    label: '材料意图',
    title: professionMaterialIntent.value?.materialName || '无指定缺口',
    description: professionMaterialIntent.value ? `${intentMatchedTemplates.value.length} 个派遣匹配` : '从副业或突破缺口进入时会自动匹配。'
  },
  {
    label: '下一次回收',
    title: readyTasks.value[0]?.name || runningTasks.value[0]?.name || '暂无派遣',
    description: readyTasks.value[0] ? '可立即领取' : runningTasks.value[0] ? formatRemaining(runningTasks.value[0]) : '先安排目标'
  },
  {
    label: '回流出口',
    title: '背包 / 坊市 / 副业 / 世界',
    description: '离线收益领取后进入整备链路，不停在派遣列表。'
  }
])

const primaryDispatchAction = computed(() => {
  if (readyTasks.value.length > 0) {
    return {
      label: '可回收',
      title: `${readyTasks.value.length} 个派遣可领取`,
      description: `${readyTasks.value[0].name} · ${rewardText(readyTasks.value[0].rewardJson)}`,
      action: '领取并整理',
      command: 'claim',
      route: '/inventory'
    }
  }
  if (professionMaterialIntent.value && intentMatchedTemplates.value.length > 0) {
    return {
      label: '匹配材料',
      title: `安排 ${intentMatchedTemplates.value[0].name}`,
      description: `用于补齐 ${professionMaterialIntent.value.materialName}，派遣可把离线时间转成材料缺口。`,
      action: '安排匹配派遣',
      command: 'start-intent',
      route: '/long-tasks'
    }
  }
  if (availableTemplates.value.length > 0) {
    return {
      label: '可安排',
      title: `安排 ${availableTemplates.value[0].name}`,
      description: `${formatDuration(availableTemplates.value[0].durationMinutes)} · ${rewardText(availableTemplates.value[0].rewardJson)}`,
      action: '开始派遣',
      command: 'start',
      route: '/long-tasks'
    }
  }
  if (runningTasks.value.length > 0) {
    return {
      label: '等待回收',
      title: `${runningTasks.value.length} 个派遣执行中`,
      description: `${runningTasks.value[0].name} · ${formatRemaining(runningTasks.value[0])}`,
      action: '回洞府',
      command: 'route',
      route: '/'
    }
  }
  return {
    label: '内务瓶颈',
    title: '暂无可派遣目标',
    description: '先营造设施或提升条件，解锁更多离线收益目标。',
    action: '去设施',
    command: 'route',
    route: '/facilities'
  }
})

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

const templateMatchesMaterialIntent = (template: LongTaskTemplate) => {
  const intent = professionMaterialIntent.value
  if (!intent) return false
  const haystack = `${template.name} ${template.rewardJson}`.toLowerCase()
  return Boolean(intent.material && haystack.includes(intent.material.toLowerCase())) || Boolean(intent.materialName && haystack.includes(intent.materialName.toLowerCase()))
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

const claimReadyTasks = async () => {
  if (readyTasks.value.length === 0) return
  for (const task of readyTasks.value) {
    await claimTask(task)
  }
}

const applyDispatchFlow = async (flow: DispatchFlow) => {
  if (flow.key === 'claim') {
    if (readyTasks.value.length > 0) {
      await claimReadyTasks()
      return
    }
    await router.push(flow.route)
    return
  }
  if (flow.key === 'arrange') {
    const target = intentMatchedTemplates.value[0] || availableTemplates.value[0]
    if (target) {
      await startTask(target)
      return
    }
    await router.push(flow.route)
    return
  }
  if (flow.key === 'wait' && runningTasks.value.length === 0 && availableTemplates.value[0]) {
    await startTask(availableTemplates.value[0])
    return
  }
  if (flow.key === 'return') {
    if (readyTasks.value.length > 0) {
      await claimReadyTasks()
    }
    await router.push(flow.route)
  }
}

const applyPrimaryDispatchAction = async () => {
  const action = primaryDispatchAction.value
  if (action.command === 'claim') {
    await claimReadyTasks()
    await router.push(action.route)
    return
  }
  if (action.command === 'start-intent') {
    const target = intentMatchedTemplates.value[0]
    if (target) await startTask(target)
    return
  }
  if (action.command === 'start') {
    const target = availableTemplates.value[0]
    if (target) await startTask(target)
    return
  }
  await router.push(action.route)
}

const startIntentDispatch = async () => {
  if (!nextTemplate.value?.available) return
  await startTask(nextTemplate.value)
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

        <CompactLog class="dispatch-log-compact" title="派遣回执" :messages="messages" empty-text="暂无派遣回执。" :limit="2" />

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

        <details class="dispatch-history compact-details">
          <summary class="dispatch-history__head">
            <span class="text-label">派遣历史</span>
            <span class="tag">{{ historyTasks.length }}</span>
          </summary>
          <div class="dispatch-history__list">
            <div v-for="task in historyTasks.slice(0, 5)" :key="task.id" class="flex-col gap-1">
              <div class="flex-row items-center gap-2">
                <span class="tag" :class="task.status === 'CLAIMED' ? 'tag-success' : 'tag-danger'">{{ statusLabel(task.status) }}</span>
                <span class="text-value" style="font-size: 13px;">{{ task.name }}</span>
              </div>
              <span class="text-label" style="font-size: 12px;">收益：{{ rewardText(task.rewardJson) }}</span>
            </div>
          </div>
        </details>
      </aside>

      <!-- 右侧：可派遣任务 -->
      <main class="split-pane">
        <ModuleFlowPanel
          eyebrow="派遣分流"
          :title="primaryDispatchAction.title"
          :description="primaryDispatchAction.description"
          :chips="dispatchFlowChips"
          :states="dispatchFlowStates"
          :flows="dispatchFlows"
          :primary-action="primaryDispatchAction.action"
          :busy="Boolean(actingCode)"
          :disabled="loading"
          @primary="applyPrimaryDispatchAction"
          @flow="applyDispatchFlow">
          <template #actions>
            <MainlineQuickLinks
              small
              :primary-route="primaryDispatchAction.route"
              :routes="[primaryDispatchAction.route, '/facilities', '/inventory', '/market', '/world', '/']"
              :labels="{ '/facilities': '洞府设施', '/inventory': '整理产出', '/market': '坊市流转', '/world': '回世界', '/': '回洞府' }" />
            <button class="btn btn-ghost" type="button" :disabled="loading" @click="load">
              <RefreshCcw :size="14" style="margin-right: 4px;" />
              刷新
            </button>
          </template>
          <template #after>
          <MaterialIntentStrip
            v-if="professionMaterialIntent"
            :origin-label="professionMaterialIntent.originLabel"
            :material-name="professionMaterialIntent.materialName"
            :description="intentMatchedTemplates.length ? `${intentMatchedTemplates.length} 个派遣可能补齐` : professionMaterialIntent.source || '未找到直接匹配的派遣，仍可安排通用材料收益。'">
            <button class="btn btn-small btn-primary" :disabled="Boolean(actingCode) || !nextTemplate?.available" @click="startIntentDispatch">
              {{ intentMatchedTemplates.length ? '安排匹配派遣' : '安排可用派遣' }}
            </button>
          </MaterialIntentStrip>
          </template>
        </ModuleFlowPanel>

        <div class="flex-row items-center justify-between" style="margin-bottom: 16px;">
          <h2>可派遣目标</h2>
          <RouterLink class="btn btn-ghost btn-small" to="/facilities">洞府设施</RouterLink>
        </div>
        <hr style="margin-top: 0;" />

        <div class="scroll-area text-flow">
          <div v-for="template in sortedTemplates" :key="template.code" class="list-item" style="padding: 16px; background: var(--color-surface-muted); border-radius: 8px; margin-bottom: 8px; display: flex; justify-content: space-between; align-items: center;">
            <div class="flex-row items-center gap-4" style="width: 100%;">

              <div class="flex-col gap-1" style="width: 40%;">
                <div class="flex-row items-center gap-2">
                  <span class="text-value">{{ template.name }}</span>
                  <span class="tag">{{ taskTypeLabel(template.taskType) }}</span>
                  <span v-if="templateMatchesMaterialIntent(template)" class="tag tag-primary">匹配缺口</span>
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
