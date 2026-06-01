<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { api, type Sect, type SectOverview, type SectResourcePoint, type SectShopItem, type SectTask } from '../services/api'
import { formatRarity, formatRewardJson, formatTaskType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import InfoRow from '../components/InfoRow.vue'
import ListItem from '../components/ListItem.vue'
import CompactLog from '../components/CompactLog.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'

const DAILY_SECT_TASK_LIMIT = 5
const sects = ref<Sect[]>([])
const router = useRouter()
const overview = ref<SectOverview>({ sect: null, me: null, members: [] })
const tasks = ref<SectTask[]>([])
const shopItems = ref<SectShopItem[]>([])
const resourcePoints = ref<SectResourcePoint[]>([])
const messages = ref<string[]>([])
const error = ref('')
const loading = ref(false)
const newSectName = ref('')
const newSectNotice = ref('同道互助，稳步修行。')
const showCreateSect = ref(false)
const showLeaveConfirm = ref(false)
const sectListRef = ref<HTMLElement | null>(null)
type SectPanel = 'tasks' | 'resources' | 'shop'
type SectFlow = {
  key: 'resource' | 'tasks' | 'shop' | 'mainline'
  label: string
  title: string
  description: string
  panel?: SectPanel
  route?: string
  action: string
  active?: boolean
}
type PrimarySectAction = {
  label: string
  title: string
  description: string
  action: string
  command: 'create' | 'join-list' | 'complete-task' | 'clear-risk' | 'show-resources' | 'show-shop' | 'go-world' | 'go-market'
  panel?: SectPanel
  route?: string
  task?: SectTask
  point?: SectResourcePoint
}

const activeSectPanel = ref<SectPanel>('tasks')
let refreshQueued = false

const sectPanelModes = [
  { key: 'tasks', label: '处理任务', description: '每日贡献任务，把日常行为转成宗门贡献。' },
  { key: 'resources', label: '看资源点', description: '查看世界发现的灵田、矿脉和遗迹回流。' },
  { key: 'shop', label: '换补给', description: '用贡献补齐破境、探索和战斗消耗。' }
]

const joined = computed(() => Boolean(overview.value.sect && overview.value.me))
const contribution = computed(() => overview.value.me?.contribution || 0)
const completedSectTaskCount = computed(() => tasks.value.filter((task) => task.completedToday).length)
const sectTaskLimitReached = computed(() => completedSectTaskCount.value >= DAILY_SECT_TASK_LIMIT)
const availableTasks = computed(() => sectTaskLimitReached.value ? [] : tasks.value.filter((task) => !task.completedToday))
const dangerousResourcePoints = computed(() => resourcePoints.value.filter((point) => point.riskLevel >= 3))
const availableShopItems = computed(() => shopItems.value.filter((item) => item.available))
const canBuildContribution = computed(() => availableTasks.value.length > 0 || resourcePoints.value.length > 0)
const activeSectMode = computed(() => sectPanelModes.find((mode) => mode.key === activeSectPanel.value) || sectPanelModes[0])
const activeSectCount = computed(() => {
  if (activeSectPanel.value === 'tasks') return tasks.value.length
  if (activeSectPanel.value === 'resources') return resourcePoints.value.length
  return shopItems.value.length
})
const primarySectAction = computed<PrimarySectAction>(() => {
  if (!joined.value) {
    if (sects.value.length > 0) {
      return {
        label: '先入宗门',
        title: '先找一个宗门接住资源回流',
        description: '拜入宗门后，世界资源点、每日任务和贡献兑换才会进入同一条供给线。',
        action: '查看可拜入宗门',
        command: 'join-list'
      }
    }
    return {
      label: '建立归属',
      title: '暂无可拜入宗门，可以直接开宗立派',
      description: '创建宗门后再从世界发现资源点，宗门页会承接资源、贡献和补给兑换。',
      action: '开宗立派',
      command: 'create'
    }
  }

  const urgentPoint = dangerousResourcePoints.value[0]
  if (urgentPoint) {
    return {
      label: '资源点风险',
      title: `${urgentPoint.resourceName} 需要先清剿`,
      description: '高风险资源点会卡住稳定收益，先回斗法处理，再回宗门看资源回流。',
      action: '去清剿',
      command: 'clear-risk',
      panel: 'resources',
      route: '/battle',
      point: urgentPoint
    }
  }

  const nextTask = availableTasks.value[0]
  if (nextTask) {
    return {
      label: '每日贡献',
      title: `先处理 ${nextTask.name}`,
      description: '宗门任务会直接变成贡献，再进入珍宝阁补给、破境材料或下一轮游历。',
      action: '领取任务收益',
      command: 'complete-task',
      panel: 'tasks',
      task: nextTask
    }
  }

  if (availableShopItems.value.length > 0) {
    return {
      label: '补给兑换',
      title: `贡献可兑换 ${availableShopItems.value.length} 件补给`,
      description: '珍宝阁是背包、坊市和副业之外的补给出口，先按当前缺口挑一件兑换。',
      action: '去珍宝阁',
      command: 'show-shop',
      panel: 'shop'
    }
  }

  if (resourcePoints.value.length === 0) {
    return {
      label: '寻找资源点',
      title: '宗门还缺可经营资源点',
      description: '去世界地图侦查灵田、矿脉或遗迹，让探索结果回流到宗门建设。',
      action: '去世界找资源',
      command: 'go-world',
      route: '/world'
    }
  }

  if (canBuildContribution.value) {
    return {
      label: '建设沉淀',
      title: `已有 ${resourcePoints.value.length} 处资源点，等下一轮贡献回流`,
      description: '当前任务和兑换已处理，资源点会继续作为宗门、坊市和探索之间的长期连接。',
      action: '查看资源点',
      command: 'show-resources',
      panel: 'resources'
    }
  }

  return {
    label: '回到主线',
    title: '宗门事务已清，回世界推进新线索',
    description: '继续在世界地图寻找资源、事件或战斗目标，再把结果带回宗门。',
    action: '回世界',
    command: 'go-world',
    route: '/world'
  }
})
const sectFlows = computed<SectFlow[]>(() => [
  {
    key: 'resource',
    label: '资源线索',
    title: resourcePoints.value.length ? `已登记 ${resourcePoints.value.length} 处资源点` : '暂无资源点',
    description: resourcePoints.value.length ? '从世界采集、探索和事件链上报资源点，形成宗门资金与贡献。' : '去世界地图侦查灵田、矿脉或遗迹后会自动登记。',
    panel: 'resources' as const,
    route: resourcePoints.value.length ? undefined : '/world',
    action: resourcePoints.value.length ? '查看资源' : '去世界',
    active: activeSectPanel.value === 'resources' || dangerousResourcePoints.value.length > 0
  },
  {
    key: 'tasks',
    label: '每日贡献',
    title: sectTaskLimitReached.value ? `今日已完成 ${DAILY_SECT_TASK_LIMIT}/5 项` : availableTasks.value.length ? `可做任务 ${availableTasks.value.length} 个` : '今日任务已清',
    description: sectTaskLimitReached.value ? '宗门每日只接取其中 5 项任务，剩余任务明日再处理。' : '宗门任务把日常行为转成贡献，再回流到补给、材料和珍宝阁。',
    panel: 'tasks' as const,
    route: availableTasks.value.length ? undefined : '/world',
    action: availableTasks.value.length ? '处理任务' : '去游历',
    active: activeSectPanel.value === 'tasks' || availableTasks.value.length > 0
  },
  {
    key: 'shop',
    label: '兑换补给',
    title: availableShopItems.value.length ? `可兑换 ${availableShopItems.value.length} 件` : canBuildContribution.value ? `贡献 ${contribution.value}` : '贡献或宗门等级不足',
    description: availableShopItems.value.length ? '用贡献换取破境、探索和战斗补给，补齐背包与坊市之外的缺口。' : canBuildContribution.value ? '先完成宗门任务或回收资源点收益，再回珍宝阁兑换补给。' : '去世界发现资源点，或通过日常任务积累宗门贡献。',
    panel: availableShopItems.value.length ? 'shop' as const : availableTasks.value.length ? 'tasks' as const : 'resources' as const,
    route: !availableShopItems.value.length && !canBuildContribution.value ? '/world' : undefined,
    action: availableShopItems.value.length ? '去兑换' : availableTasks.value.length ? '做任务' : '找资源',
    active: activeSectPanel.value === 'shop' || (!availableTasks.value.length && availableShopItems.value.length > 0)
  },
  {
    key: 'mainline',
    label: '回到主线',
    title: '回世界继续找资源和事件',
    description: '宗门处理完后回世界，继续发现资源点、斗法目标或秘境入口。',
    route: '/world',
    action: '回世界',
    active: joined.value && !availableTasks.value.length && !availableShopItems.value.length && !dangerousResourcePoints.value.length
  }
])
const sectFlowChips = computed(() => [
  primarySectAction.value.label,
  `贡献 ${contribution.value}`,
  `资源 ${resourcePoints.value.length}`,
  `兑换 ${availableShopItems.value.length}`
])
const sectFlowStates = computed(() => [
  {
    label: '当前宗门',
    title: overview.value.sect?.name || '暂无宗门',
    description: `${roleLabel(overview.value.me?.role || 'MEMBER')} · Lv.${overview.value.sect?.level || 0} · 资金 ${overview.value.sect?.fund || 0}`
  },
  {
    label: '下一去向',
    title: primarySectAction.value.action,
    description: `${activeSectMode.value.label} · ${activeSectCount.value} 项`
  },
  {
    label: '回流出口',
    title: '世界 / 宗门 / 背包 / 坊市',
    description: '资源点和贡献最后回到补给、交易和主线行动。'
  }
])

const joinFlows = computed(() => [
  {
    key: 'support',
    label: '斗法互助',
    title: '先看宗门能接住什么战斗收益',
    description: '加入宗门后，斗法、世界资源点和日常任务会转成宗门贡献。',
    route: '/battle',
    action: '看斗法'
  },
  {
    key: 'resource',
    label: '资源地标',
    title: '去世界找可登记资源点',
    description: '世界采集、探索和事件链发现的资源会沉淀到宗门事务台。',
    route: '/world',
    action: '去世界'
  },
  {
    key: 'exchange',
    label: '补给兑换',
    title: '确认宗门补给会回到背包',
    description: '宗门珍宝阁补齐背包、坊市和副业之外的材料缺口。',
    route: '/inventory',
    action: '看背包'
  },
  {
    key: 'mainline',
    label: '回主线',
    title: '先回洞府整理当前目标',
    description: '暂不拜入时，回洞府继续修炼、整备，再从世界或斗法进入宗门线。',
    route: '/',
    action: '回洞府'
  }
])
const joinFlowChips = computed(() => [
  primarySectAction.value.label,
  `可拜入 ${sects.value.length}`,
  '资源点',
  '贡献兑换'
])
const joinFlowStates = computed(() => [
  {
    label: '加入后解锁',
    title: '任务、资源、珍宝阁',
    description: '把游历和斗法变成长期供给。'
  },
  {
    label: '推荐起点',
    title: sects.value[0]?.name || '自建宗门',
    description: sects.value[0]?.notice || '创建后再去世界发现资源点。'
  }
])

const roleLabel = (role: string) => {
  const labels: Record<string, string> = { OWNER: '宗主', ELDER: '长老', MEMBER: '弟子' }
  return labels[role] || role
}

const rarityLabel = (rarity: string) => formatRarity(rarity)

const parseCost = (costJson: string) => {
  try {
    const cost = JSON.parse(costJson || '{}') as { spiritStone?: number }
    return cost.spiritStone ? `消耗灵石 ${cost.spiritStone}` : '无消耗'
  } catch { return '消耗配置异常' }
}

const parseReward = (rewardJson: string) => {
  return formatRewardJson(rewardJson, '无固定收益')
}

const shopLimitText = (item: SectShopItem) => {
  if (!item.weeklyLimit) return '不限购'
  return `本周剩余 ${item.remainingThisWeek ?? 0}/${item.weeklyLimit}`
}

const shopButtonText = (item: SectShopItem) => {
  if (item.weeklyLimit && item.remainingThisWeek === 0) return '已达上限'
  if (contribution.value < item.costContribution) return '贡献不足'
  return item.available ? '兑换' : '不可兑换'
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [sectList, mine] = await Promise.all([api.sects(), api.mySect()])
    sects.value = sectList
    overview.value = mine
    if (mine.sect) {
      const [taskList, pointList, shopList] = await Promise.all([api.sectTasks(), api.sectResourcePoints(), api.sectShop()])
      tasks.value = taskList
      resourcePoints.value = pointList
      shopItems.value = shopList
    } else {
      tasks.value = []
      resourcePoints.value = []
      shopItems.value = []
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '宗门数据加载失败'
  } finally {
    loading.value = false
  }
}

const queueRefresh = () => {
  if (refreshQueued || loading.value) return
  refreshQueued = true
  window.setTimeout(() => {
    refreshQueued = false
    void load()
  }, 120)
}

const createSect = async () => {
  loading.value = true
  error.value = ''
  try {
    overview.value = await api.createSect(newSectName.value, newSectNotice.value)
    messages.value.unshift(`已创建宗门：${overview.value.sect?.name}`)
    newSectName.value = ''
    showCreateSect.value = false
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '创建宗门失败'
  } finally {
    loading.value = false
  }
}

const joinSect = async (sectId: string) => {
  loading.value = true
  error.value = ''
  try {
    overview.value = await api.joinSect(sectId)
    messages.value.unshift(`已加入宗门：${overview.value.sect?.name}`)
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加入宗门失败'
  } finally {
    loading.value = false
  }
}

const leaveSect = async () => {
  loading.value = true
  error.value = ''
  try {
    await api.leaveSect()
    messages.value.unshift('已退出宗门')
    showLeaveConfirm.value = false
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '退出宗门失败'
  } finally {
    loading.value = false
  }
}

const completeTask = async (task: SectTask) => {
  if (task.completedToday || sectTaskLimitReached.value) return
  loading.value = true
  error.value = ''
  try {
    const result = await api.completeSectTask(task.code)
    messages.value.unshift(...result.reward.messages, `宗门贡献 +${task.contribution}`)
    messages.value = messages.value.slice(0, 12)
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '宗门任务失败'
  } finally {
    loading.value = false
  }
}

const buyItem = async (item: SectShopItem) => {
  if (!item.available) return
  loading.value = true
  error.value = ''
  try {
    const result = await api.buySectShopItem(item.id)
    messages.value.unshift(...result.messages)
    await load()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '兑换失败'
  } finally {
    loading.value = false
  }
}

const applyPrimarySectAction = async () => {
  const command = primarySectAction.value
  if (command.panel) {
    activeSectPanel.value = command.panel
  }
  if (command.command === 'create') {
    showCreateSect.value = true
    return
  }
  if (command.command === 'join-list') {
    sectListRef.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    return
  }
  if (command.command === 'complete-task' && command.task) {
    await completeTask(command.task)
    return
  }
  if (command.route) {
    void router.push(command.route)
  }
}

const applySectFlow = (flow: SectFlow) => {
  if (flow.panel) activeSectPanel.value = flow.panel
  if (flow.route) void router.push(flow.route)
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:sect-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:sect-updated', queueRefresh)
})
</script>

<template>
  <div class="sect-view">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <template v-if="joined">
      <SplitLayout>
        <!-- 左侧：宗门信息与成员 -->
        <template #aside>
          <div class="flex-row items-center justify-between">
            <h2>{{ overview.sect?.name }}</h2>
            <button class="btn btn-small btn-danger" :disabled="loading" @click="showLeaveConfirm = true">退出宗门</button>
          </div>
          <p class="text-label">{{ overview.sect?.notice }}</p>
          <hr />

          <div class="flex-col gap-2">
            <InfoRow label="身份" :value="overview.me ? roleLabel(overview.me.role) : '散修'" value-color="var(--color-primary)" />
            <InfoRow label="个人贡献" :value="contribution" value-color="var(--color-warning)" />
            <InfoRow label="宗门等级/资金" :value="`Lv.${overview.sect?.level || 0} · 资金 ${overview.sect?.fund || 0}`" />
            <InfoRow label="资源/可兑换" :value="`${resourcePoints.length} 处 · ${availableShopItems.length} 件`" />
          </div>

          <div class="sect-loop-card">
            <span class="text-label">宗门回流</span>
            <strong>资源、贡献、补给</strong>
            <small>世界发现资源点，宗门沉淀贡献，再兑换成下一轮游历能力。</small>
          </div>

          <section class="sect-members">
            <header class="sect-members__head">
              <span class="text-label">同门录</span>
              <span class="tag">{{ overview.members.length }}</span>
            </header>
            <div class="sect-members__list">
              <div v-for="member in overview.members.slice(0, 8)" :key="member.playerId" class="sect-member-row">
                <div class="flex-row items-center gap-2">
                  <span class="tag" :class="member.role === 'OWNER' ? 'tag-primary' : ''">{{ roleLabel(member.role) }}</span>
                  <span class="text-value">{{ member.nickname }}</span>
                </div>
                <span class="text-label">贡献 {{ member.contribution }}</span>
              </div>
            </div>
          </section>

          <CompactLog class="sect-log-compact" title="事务日志" :messages="messages" empty-text="暂无事务记录。" :limit="2" />
        </template>

        <!-- 右侧：宗门任务与商店 -->
        <template #default>
          <section class="sect-workspace">
            <ModuleFlowPanel
              eyebrow="宗门分流"
              :title="primarySectAction.title"
              :description="primarySectAction.description"
              :chips="sectFlowChips"
              :states="sectFlowStates"
              :flows="sectFlows"
              :primary-action="primarySectAction.action"
              :busy="loading"
              @primary="applyPrimarySectAction"
              @flow="applySectFlow">
              <template #actions>
                <MainlineQuickLinks
                  small
                  :primary-route="primarySectAction.route || '/sect'"
                  :routes="[primarySectAction.route || '', '/world', '/battle', '/inventory', '/market']"
                  :labels="{ '/world': '找资源', '/battle': '清风险', '/inventory': '整理补给', '/market': '看坊市' }" />
              </template>
            </ModuleFlowPanel>

            <div class="sect-workspace-control">
              <div>
                <span class="text-label">事务视角</span>
                <strong>{{ activeSectMode.label }} · {{ activeSectCount }} 项</strong>
                <small>{{ activeSectMode.description }}</small>
              </div>
              <label class="sect-mode-select">
                <span class="text-label">切换</span>
                <select v-model="activeSectPanel" aria-label="切换宗门事务">
                  <option v-for="mode in sectPanelModes" :key="mode.key" :value="mode.key">{{ mode.label }}</option>
                </select>
              </label>
            </div>

            <div v-if="activeSectPanel === 'tasks'" class="sect-scroll text-flow">
              <div class="sect-task-limit">
                <span class="text-label">今日宗门任务</span>
                <strong>{{ Math.min(completedSectTaskCount, DAILY_SECT_TASK_LIMIT) }} / {{ DAILY_SECT_TASK_LIMIT }}</strong>
                <small>{{ sectTaskLimitReached ? '今日上限已满，剩余任务明日再做。' : '每天只能完成其中 5 项，优先选择当前最缺的贡献来源。' }}</small>
              </div>
              <div class="text-row" v-for="task in tasks" :key="task.code">
                <div class="flex-row items-center gap-4">
                  <div class="flex-col gap-1" style="flex: 1; min-width: 0;">
                    <div class="flex-row items-center gap-2">
                      <strong style="color: var(--color-primary-strong);">{{ task.name }}</strong>
                      <span class="tag">{{ formatTaskType(task.taskType) }}</span>
                      <span v-if="task.completedToday" class="tag tag-success">今日已完成</span>
                      <span v-else-if="sectTaskLimitReached" class="tag tag-warning">今日上限</span>
                    </div>
                    <span class="text-label">{{ parseReward(task.rewardJson) }}</span>
                  </div>
                  <div class="flex-col items-end gap-1" style="flex-shrink: 0;">
                    <strong style="color: var(--color-warning); font-size: 13px;">贡献 +{{ task.contribution }}</strong>
                    <span class="text-label">{{ parseCost(task.costJson) }}</span>
                  </div>
                  <button class="btn-link" style="margin-left: 8px;" :disabled="loading || task.completedToday || sectTaskLimitReached" @click="completeTask(task)">
                    {{ task.completedToday ? '[已完成]' : sectTaskLimitReached ? '[明日再领]' : '[领赏]' }}
                  </button>
                </div>
              </div>
              <div v-if="tasks.length === 0" class="text-label" style="text-align: center; padding: 20px 0;">暂无宗门任务。</div>
            </div>

            <div v-else-if="activeSectPanel === 'resources'" class="sect-scroll text-flow">
              <div class="text-row" v-for="point in resourcePoints" :key="point.id">
                <div class="flex-row items-center gap-4">
                  <div class="flex-col gap-1" style="flex: 1; min-width: 0;">
                    <div class="flex-row items-center gap-2">
                      <strong>{{ point.resourceName }}</strong>
                      <span class="tag">{{ point.terrainName }}</span>
                      <span class="tag">风险 {{ point.riskLevel }}</span>
                      <span v-if="dangerousResourcePoints.some((item) => item.id === point.id)" class="tag tag-warning">需清剿</span>
                    </div>
                    <span class="text-label">{{ point.discoveredByName }} 发现 · 已上报 {{ point.reportCount }} 次</span>
                  </div>
                  <div class="flex-row gap-2">
                    <button class="btn-link" type="button" @click="router.push(point.routeTarget || '/world')">[前往]</button>
                    <button v-if="point.riskLevel >= 3" class="btn-link" style="color: var(--color-danger);" type="button" @click="router.push('/battle')">[清剿]</button>
                  </div>
                </div>
              </div>
              <div v-if="resourcePoints.length === 0" class="text-label" style="text-align: center; padding: 20px 0;">暂无宗门资源点。去世界采集或侦查后会自动登记。</div>
            </div>

            <div v-else class="sect-scroll sect-shop-scroll text-flow">
              <div class="text-row" v-for="item in shopItems" :key="item.id">
                <div class="flex-row items-center gap-4">
                  <div class="flex-col gap-1" style="flex: 1;">
                    <div class="flex-row items-center gap-2">
                      <strong>{{ item.name }}</strong>
                      <span class="tag">{{ rarityLabel(item.rarity) }}</span>
                    </div>
                    <span class="text-label">{{ shopLimitText(item) }}</span>
                  </div>
                  <div class="flex-row items-center gap-3">
                    <strong style="color: var(--color-warning); font-size: 13px;">{{ item.costContribution }} 贡献</strong>
                    <button class="btn-link" :style="{ color: item.available ? 'var(--color-primary)' : 'var(--color-text-muted)' }" :disabled="loading || !item.available" @click="buyItem(item)">
                      [{{ shopButtonText(item) }}]
                    </button>
                  </div>
                </div>
              </div>
              <div v-if="shopItems.length === 0" class="text-label" style="text-align: center; padding: 20px 0;">珍宝阁暂无可兑换物品。</div>
            </div>
          </section>
        </template>
      </SplitLayout>
    </template>

    <template v-else>
      <SplitLayout narrow-title="暂无宗门">
        <template #aside>
          <p class="text-label">宗门不是单独刷列表，它接住世界资源、斗法互助和贡献兑换。</p>
          <hr />
          <button class="btn btn-primary" style="width: 100%; justify-content: center;" @click="showCreateSect = true">开宗立派</button>
        </template>

        <template #default>
          <ModuleFlowPanel
            eyebrow="宗门主行动"
            :title="primarySectAction.title"
            :description="primarySectAction.description"
            :chips="joinFlowChips"
            :states="joinFlowStates"
            :flows="joinFlows"
            :primary-action="primarySectAction.action"
            :busy="loading"
            @primary="applyPrimarySectAction"
            @flow="(flow) => router.push(flow.route)">
            <template #actions>
              <MainlineQuickLinks
                small
                primary-route="/world"
                :routes="['/world', '/battle', '/inventory', '/']"
                :labels="{ '/world': '先去世界', '/battle': '看斗法', '/inventory': '看背包', '/': '回洞府' }" />
              <button class="btn btn-ghost" type="button" @click="showCreateSect = true">开宗立派</button>
            </template>
          </ModuleFlowPanel>

          <div ref="sectListRef" class="sect-list-head">
            <div>
              <span class="text-label">寻访仙门</span>
              <h2>可拜入宗门</h2>
            </div>
            <span class="tag">{{ sects.length }}</span>
          </div>
          <div class="scroll-area text-flow">
            <ListItem v-for="sect in sects" :key="sect.id" style="margin-bottom: 12px;">
              <div class="flex-row items-center justify-between">
                <div class="flex-col gap-1">
                  <div class="flex-row items-center gap-2">
                    <span class="text-value" style="font-size: 16px;">{{ sect.name }}</span>
                    <span class="tag tag-primary">Lv.{{ sect.level }}</span>
                    <span class="text-label">{{ sect.memberCount }} 人</span>
                  </div>
                  <span class="text-label">{{ sect.notice }}</span>
                </div>
                <button class="btn btn-ghost" style="border: 1px solid var(--color-primary-soft);" :disabled="loading" @click.stop="joinSect(sect.id)">拜入</button>
              </div>
            </ListItem>
          </div>
        </template>
      </SplitLayout>

    </template>

    <!-- 弹窗：创建宗门 -->
    <Modal v-if="showCreateSect" :show="true" @update:show="showCreateSect = false" title="创立宗门">
      <div class="flex-col gap-3">
        <label class="flex-col gap-1">
          <span class="text-label">宗门名号 (2-16字)</span>
          <input v-model="newSectName" type="text" maxlength="16" placeholder="例如：青云宗" style="padding: 8px; border-radius: 4px; border: 1px solid var(--color-border); background: var(--color-surface); color: var(--color-text);" />
        </label>
        <label class="flex-col gap-1">
          <span class="text-label">宗门通告</span>
          <input v-model="newSectNotice" type="text" maxlength="80" style="padding: 8px; border-radius: 4px; border: 1px solid var(--color-border); background: var(--color-surface); color: var(--color-text);" />
        </label>
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="showCreateSect = false">取消</button>
        <button class="btn btn-primary" :disabled="loading || newSectName.trim().length < 2" @click="createSect">广纳门徒</button>
      </template>
    </Modal>

    <Modal v-if="showLeaveConfirm" :show="true" @update:show="showLeaveConfirm = false" title="确认退出宗门" tag="危险操作">
      <div class="text-flow">
        <span class="text-label">退出后将离开当前宗门，宗门任务和珍宝阁兑换需要重新加入宗门后才能使用。</span>
        <div class="flex-col gap-1" style="padding: 12px; border: 1px solid var(--color-border); border-radius: 6px; background: var(--color-surface-muted);">
          <span class="text-label">当前宗门</span>
          <span class="text-value">{{ overview.sect?.name || '未知宗门' }}</span>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" :disabled="loading" @click="showLeaveConfirm = false">取消</button>
        <button class="btn btn-danger" :disabled="loading" @click="leaveSect">{{ loading ? '处理中' : '确认退出' }}</button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.sect-view {
  height: 100%;
  min-height: 0;
}

.sect-workspace {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.sect-workspace-control {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(180px, 240px);
  flex: 0 0 auto;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.sect-workspace-control > div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.sect-workspace-control strong,
.sect-workspace-control small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sect-workspace-control strong {
  color: var(--color-text);
  font-size: 14px;
  font-weight: 650;
}

.sect-workspace-control small {
  color: var(--color-muted);
  font-size: 12px;
}

.sect-mode-select {
  display: grid;
  gap: 5px;
  min-width: 0;
}

.sect-mode-select select {
  width: 100%;
}

.sect-loop-card {
  display: grid;
  gap: 6px;
  margin-top: 16px;
  padding: 11px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.sect-loop-card strong {
  color: var(--color-text);
  font-size: 14px;
  font-weight: 650;
}

.sect-loop-card small {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.4;
}

.sect-members {
  display: grid;
  gap: 8px;
  margin-top: 14px;
  padding: 9px 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.sect-members__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.sect-members__list {
  display: grid;
  gap: 4px;
  max-height: 120px;
  overflow-y: auto;
}

.sect-member-row {
  display: flex;
  min-height: 24px;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  line-height: 1.45;
}

.sect-member-row .text-value,
.sect-member-row .text-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sect-log-compact {
  margin-top: 12px;
}

.sect-panel {
  display: flex;
  min-height: 0;
  overflow: hidden;
  flex-direction: column;
}

.sect-scroll {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  overscroll-behavior: contain;
  padding-right: 8px;
  padding-bottom: 12px;
}

.sect-task-limit {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 3px 12px;
  align-items: center;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.sect-task-limit strong {
  color: var(--color-warning);
  font-size: 14px;
}

.sect-task-limit small {
  grid-column: 1 / -1;
  color: var(--ink-muted);
  font-size: 13px;
  line-height: 1.45;
}

.sect-shop-scroll {
  scrollbar-gutter: stable;
}

.sect-list-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.sect-list-head h2 {
  margin-top: 3px;
  color: var(--color-text);
  font-size: 18px;
  line-height: 1.25;
}

@media (max-width: 900px) {
  .sect-view {
    height: auto;
  }

  .sect-workspace {
    height: auto;
    overflow: visible;
  }

  .sect-workspace-control {
    grid-template-columns: 1fr;
  }

  .sect-panel {
    min-height: 0;
    overflow: visible;
  }

  .sect-scroll {
    overflow: visible;
    padding-right: 0;
  }
}

</style>
