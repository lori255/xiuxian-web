<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { Play, RefreshCcw } from '@lucide/vue'
import { useRoute, useRouter } from 'vue-router'
import { api, type LongTaskDurationOption, type LongTaskList, type LongTaskTemplate, type PlayerLongTask, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { addXiuxianEventListener, emitXiuxianEvent, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatRewardJson, formatSlotType, formatStatus, formatTaskType } from '../utils/format'
import { readMaterialIntent } from '../utils/materialIntent'
import CompactLog from '../components/CompactLog.vue'
import Modal from '../components/Modal.vue'
import MaterialIntentStrip from '../components/MaterialIntentStrip.vue'
import PrimaryActionPanel from '../components/PrimaryActionPanel.vue'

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
const pendingStartTemplate = ref<LongTaskTemplate | null>(null)
const pendingDurationTier = ref('BASIC')
let timer: number | undefined
let readyRefreshInFlight = false

const professionMaterialIntent = computed(() => readMaterialIntent(route.query))

const activeTasks = computed(() => data.value.tasks.filter((task) => task.status === 'RUNNING' || task.status === 'READY'))
const historyTasks = computed(() => data.value.tasks.filter((task) => task.status !== 'RUNNING' && task.status !== 'READY'))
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
const dispatchFlowChips = computed(() => [
  primaryDispatchAction.value.label,
  `可领 ${readyTasks.value.length}`,
  `执行中 ${runningTasks.value.length}`,
  `可派 ${availableTemplates.value.length}`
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

const durationOptions = (template: LongTaskTemplate) => {
  return template.durationOptions?.length
    ? template.durationOptions
    : [{ tier: 'BASIC', label: '本程', description: '', durationMinutes: template.durationMinutes, costJson: template.costJson, rewardJson: template.rewardJson }]
}

const basicOption = (template: LongTaskTemplate) => {
  return durationOptions(template)[0]
}

const pendingDurationOption = computed(() => {
  if (!pendingStartTemplate.value) return null
  return durationOptions(pendingStartTemplate.value).find((option) => option.tier === pendingDurationTier.value) || durationOptions(pendingStartTemplate.value)[0]
})

const openStartModal = (template: LongTaskTemplate) => {
  if (!template.available) return
  pendingStartTemplate.value = template
  pendingDurationTier.value = basicOption(template)?.tier || 'BASIC'
}

const selectDurationTier = (template: LongTaskTemplate, option: LongTaskDurationOption) => {
  if (pendingStartTemplate.value?.code !== template.code) return
  pendingDurationTier.value = option.tier
}

const taskDurationTierLabel = (task: PlayerLongTask) => {
  const template = data.value.templates.find((item) => item.code === task.templateCode)
  return template?.durationOptions?.find((option) => option.tier === task.durationTier)?.label || {
    BASIC: '本程',
    GARRISON: '驻守',
    EXPEDITION: '远行'
  }[task.durationTier || 'BASIC'] || '本程'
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
  await playerStore.refreshTodayGoals(true)
  await playerStore.refreshRecentRewards(true)
  emitXiuxianEvent(xiuxianEvents.longTaskChanged)
  emitXiuxianEvent(xiuxianEvents.goalsUpdated)
  emitXiuxianEvent(xiuxianEvents.inventoryUpdated)
}

const refreshReadyTasks = async () => {
  if (readyRefreshInFlight || loading.value) return
  const shouldRefresh = data.value.tasks.some((task) => task.status === 'RUNNING' && remainingSeconds(task) <= 0)
  if (!shouldRefresh) return
  readyRefreshInFlight = true
  try {
    await load()
    emitXiuxianEvent(xiuxianEvents.longTaskChanged)
  } finally {
    readyRefreshInFlight = false
  }
}

const handleLongTasksUpdated = () => {
  void load()
}

const startTask = async (template: LongTaskTemplate, durationTier: string) => {
  actingCode.value = template.code
  try {
    const result = await api.startLongTask(template.code, durationTier)
    await refreshAfterAction(result.player, result.messages)
    pendingStartTemplate.value = null
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '开始失败')
  } finally {
    actingCode.value = ''
  }
}

const confirmStartTask = async () => {
  if (!pendingStartTemplate.value || !pendingDurationOption.value) return
  await startTask(pendingStartTemplate.value, pendingDurationOption.value.tier)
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

const applyPrimaryDispatchAction = async () => {
  const action = primaryDispatchAction.value
  if (action.command === 'claim') {
    await claimReadyTasks()
    await router.push(action.route)
    return
  }
  if (action.command === 'start-intent') {
    const target = intentMatchedTemplates.value[0]
    if (target) openStartModal(target)
    return
  }
  if (action.command === 'start') {
    const target = availableTemplates.value[0]
    if (target) openStartModal(target)
    return
  }
  await router.push(action.route)
}

const startIntentDispatch = async () => {
  if (!nextTemplate.value?.available) return
  openStartModal(nextTemplate.value)
}

onMounted(() => {
  load()
  addXiuxianEventListener(xiuxianEvents.longTaskChanged, handleLongTasksUpdated)
  timer = window.setInterval(() => {
    tick.value = Date.now()
    void refreshReadyTasks()
  }, 1000)
})

onUnmounted(() => {
  removeXiuxianEventListener(xiuxianEvents.longTaskChanged, handleLongTasksUpdated)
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
        <div class="scroll-area item-list scroll-md">
          <div v-for="task in activeTasks" :key="task.id" class="item-row">
            <div class="item-row__main">
              <span class="text-value">{{ task.name }}</span>
              <span class="text-label text-sm text-warning">{{ taskDurationTierLabel(task) }} · {{ formatRemaining(task) }}</span>
            </div>
            <div class="item-row__actions">
              <button v-if="isTaskReady(task)" class="btn btn-small btn-primary" :disabled="Boolean(actingCode)" @click="claimTask(task)">领取</button>
              <button v-else-if="isWaitingForReady(task)" class="btn btn-small btn-ghost" disabled>确认中</button>
              <button v-else class="btn btn-small btn-danger" :disabled="Boolean(actingCode)" @click="pendingCancelTask = task">撤回</button>
            </div>
          </div>
          <div v-if="activeTasks.length === 0" class="text-label">暂无进行中的派遣。</div>
        </div>

        <section class="dispatch-history">
          <div class="dispatch-history__head">
            <h3 class="text-label">派遣历史</h3>
            <span class="tag">{{ historyTasks.length }}</span>
          </div>
          <div class="dispatch-history__list">
            <div v-for="task in historyTasks.slice(0, 6)" :key="task.id">
              <strong>{{ task.name }}</strong>
              <span>{{ taskDurationTierLabel(task) }} · {{ statusLabel(task.status) }} · {{ taskTypeLabel(task.taskType) }}</span>
            </div>
            <div v-if="historyTasks.length === 0">
              <strong>暂无历史记录</strong>
              <span>完成或取消派遣后可追溯归档。</span>
            </div>
          </div>
        </section>
      </aside>

      <!-- 右侧：可派遣任务 -->
      <main class="split-pane">
        <PrimaryActionPanel
          eyebrow="派遣主行动"
          :title="primaryDispatchAction.title"
          :description="primaryDispatchAction.description"
          :chips="dispatchFlowChips"
          :primary-action="primaryDispatchAction.action"
          :busy="Boolean(actingCode)"
          :disabled="loading"
          @primary="applyPrimaryDispatchAction">
          <template #actions>
            <button class="btn btn-ghost" type="button" :disabled="loading" @click="load">
              <RefreshCcw :size="14" class="inline-icon" />
              刷新
            </button>
          </template>
          <template #after>
          <MaterialIntentStrip
            v-if="professionMaterialIntent"
            :origin-label="professionMaterialIntent.originLabel"
            :material-name="professionMaterialIntent.materialName"
            :description="intentMatchedTemplates.length ? `${intentMatchedTemplates.length} 个派遣可能补齐` : professionMaterialIntent.source || '未找到直接匹配的派遣，仍可安排通用材料收益。'">
            <button v-if="!['start-intent', 'start'].includes(primaryDispatchAction.command)" class="btn btn-small btn-primary" :disabled="Boolean(actingCode) || !nextTemplate?.available" @click="startIntentDispatch">
              {{ intentMatchedTemplates.length ? '安排匹配派遣' : '安排可用派遣' }}
            </button>
          </MaterialIntentStrip>
          </template>
        </PrimaryActionPanel>

        <section class="compact-panel">
          <div class="compact-panel__head">
            <div>
              <h2>可派遣目标</h2>
              <span class="text-label">{{ availableTemplates.length }} 个可派 · {{ sortedTemplates.length }} 个目标</span>
            </div>
            <RouterLink class="btn btn-ghost btn-small" to="/facilities">洞府设施</RouterLink>
          </div>
          <hr />

          <div class="compact-card-grid">
            <article
              v-for="template in sortedTemplates"
              :key="template.code"
              class="compact-info-card dispatch-template-card"
              :class="{ locked: !template.available, matched: templateMatchesMaterialIntent(template) }">
              <header class="compact-info-card__head">
                <strong>{{ template.name }}</strong>
                <span class="tag" :class="template.available ? '' : 'tag-danger'">{{ template.available ? taskTypeLabel(template.taskType) : '未开放' }}</span>
              </header>
              <div class="compact-info-card__meta">
                <span>{{ formatDuration(basicOption(template).durationMinutes) }}</span>
                <span>{{ formatSlotType(template.slotType) }}</span>
                <span v-if="templateMatchesMaterialIntent(template)" class="tag tag-primary">匹配缺口</span>
              </div>
              <div class="compact-info-card__lines">
                <span>收益：{{ rewardText(basicOption(template).rewardJson) }}</span>
                <span>消耗：{{ costText(basicOption(template).costJson) }}</span>
                <span v-if="!template.available">{{ template.lockedReason }}</span>
              </div>
              <button class="btn btn-primary btn-small" :disabled="Boolean(actingCode) || !template.available" @click="openStartModal(template)">
                <Play :size="14" class="inline-icon" />
                {{ template.available ? (actingCode === template.code ? '派遣中' : '开始') : '未开放' }}
              </button>
            </article>
          </div>
        </section>

        <section class="compact-panel dispatch-history-panel">
          <div class="compact-panel__head">
            <div>
              <h2>历史归档</h2>
              <span class="text-label">{{ historyTasks.length }} 条已结束派遣 · 用于复盘收益和取消记录</span>
            </div>
          </div>
          <hr />

          <div class="compact-card-grid dispatch-history-grid">
            <article v-for="task in historyTasks" :key="task.id" class="compact-info-card dispatch-history-card">
              <div class="compact-info-card__head">
                <strong>{{ task.name }}</strong>
                <span class="tag" :class="task.status === 'CLAIMED' ? 'tag-success' : 'tag-danger'">{{ statusLabel(task.status) }}</span>
              </div>
              <div class="compact-info-card__lines">
                <span>收益：{{ rewardText(task.rewardJson) }}</span>
                <span>类型：{{ taskDurationTierLabel(task) }} · {{ taskTypeLabel(task.taskType) }}</span>
              </div>
            </article>
            <div v-if="historyTasks.length === 0" class="state-panel state-panel--short">
              <strong>暂无派遣历史</strong>
              <span>完成或取消派遣后可追溯归档。</span>
            </div>
          </div>
        </section>
	      </main>
	    </div>
	  </div>

  <Modal v-if="pendingCancelTask" :show="true" @update:show="pendingCancelTask = null" title="确认撤回派遣" tag="危险操作">
    <div class="text-flow">
      <span class="text-label">撤回后该派遣会取消，当前进度不会领取奖励。</span>
      <div class="confirm-card">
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

  <Modal
    v-if="pendingStartTemplate"
    :show="true"
    @update:show="pendingStartTemplate = null"
    title="选择派遣时长"
    :tag="pendingStartTemplate.name">
    <div class="dispatch-start-modal">
      <div class="dispatch-start-summary">
        <span class="text-label">派遣目标</span>
        <strong>{{ pendingStartTemplate.name }}</strong>
        <span>{{ taskTypeLabel(pendingStartTemplate.taskType) }} · {{ formatSlotType(pendingStartTemplate.slotType) }}</span>
      </div>

      <div class="duration-option-grid" role="radiogroup" :aria-label="`${pendingStartTemplate.name} 派遣时长`">
        <button
          v-for="option in durationOptions(pendingStartTemplate)"
          :key="option.tier"
          type="button"
          class="duration-option-card"
          :class="{ active: pendingDurationTier === option.tier }"
          role="radio"
          :aria-checked="pendingDurationTier === option.tier"
          :disabled="Boolean(actingCode)"
          @click="selectDurationTier(pendingStartTemplate, option)">
          <span class="duration-option-card__label">{{ option.label }}</span>
          <strong>{{ formatDuration(option.durationMinutes) }}</strong>
          <span>收益：{{ rewardText(option.rewardJson) }}</span>
          <span>消耗：{{ costText(option.costJson) }}</span>
        </button>
      </div>
    </div>
    <template #footer>
      <button class="btn btn-ghost" :disabled="Boolean(actingCode)" @click="pendingStartTemplate = null">取消</button>
      <button class="btn btn-primary" :disabled="Boolean(actingCode) || !pendingDurationOption" @click="confirmStartTask">
        <Play :size="14" class="inline-icon" />
        {{ actingCode ? '派遣中' : `开始${pendingDurationOption?.label || ''}` }}
      </button>
    </template>
  </Modal>
</template>

<style scoped>
.dispatch-template-card.matched {
  border-color: color-mix(in srgb, var(--color-primary) 42%, var(--color-border));
}

.dispatch-template-card {
  gap: 10px;
}

.dispatch-template-card.locked {
  opacity: 0.76;
}

.dispatch-history {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.dispatch-history__list {
  display: grid;
  gap: 8px;
  max-height: 180px;
  overflow-y: auto;
}

.dispatch-history__list > div {
  display: grid;
  grid-template-rows: auto auto;
  gap: 3px;
  min-width: 0;
  min-height: 46px;
  padding: 7px 8px;
  border: 1px solid var(--color-border);
  border-radius: 7px;
  background: var(--color-surface-muted);
}

.dispatch-history__list strong,
.dispatch-history__list span {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1.35;
}

.dispatch-history__list strong {
  color: var(--color-text);
  font-size: 12px;
}

.dispatch-history-panel {
  margin-top: 14px;
}

.dispatch-history-grid {
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 12px;
  align-items: stretch;
}

.dispatch-history-card {
  min-height: 112px;
  grid-template-rows: auto 1fr;
}

.dispatch-history-card .compact-info-card__head {
  align-items: start;
}

.dispatch-history-card .compact-info-card__head strong,
.dispatch-history-card .compact-info-card__lines span {
  overflow: visible;
  text-overflow: clip;
  white-space: normal;
  overflow-wrap: anywhere;
  line-height: 1.4;
}

.dispatch-start-modal {
  display: grid;
  gap: 14px;
}

.dispatch-start-summary {
  display: grid;
  gap: 4px;
  min-width: 0;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.dispatch-start-summary strong {
  color: var(--color-text);
}

.duration-option-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.duration-option-card {
  display: grid;
  gap: 6px;
  min-width: 0;
  min-height: 150px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
  color: var(--color-muted);
  text-align: left;
  cursor: pointer;
}

.duration-option-card strong,
.duration-option-card span {
  min-width: 0;
  overflow-wrap: anywhere;
  line-height: 1.35;
}

.duration-option-card strong {
  color: var(--color-text);
  font-size: 18px;
}

.duration-option-card__label {
  color: var(--color-text);
  font-weight: 650;
}

.duration-option-card.active {
  border-color: color-mix(in srgb, var(--color-primary) 62%, var(--color-border));
  background: color-mix(in srgb, var(--color-primary) 10%, var(--color-surface));
}

.duration-option-card:disabled {
  cursor: not-allowed;
}

@media (max-width: 720px) {
  .duration-option-grid {
    grid-template-columns: 1fr;
  }
}

</style>
