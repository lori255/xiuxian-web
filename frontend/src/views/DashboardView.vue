<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter, type RouteLocationRaw } from 'vue-router'
import { api, authStore, type CultivationStatus, type FacilityOverview, type GameObjective, type LongTaskList, type MapRegion, type PlayerLongTask, type PlayerProfile, type RewardRecord, type TimelineRecord, type WorldChronicle, type WorldState } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatEventType, formatRealmWithLevel, formatSourceType, formatSpiritRoot, formatTaskType } from '../utils/format'
import { buildMaterialIntentQuery } from '../utils/materialIntent'
import { resultRouteLabel, resultRouteLoopTitle } from '../utils/resultRoute'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import InfoRow from '../components/InfoRow.vue'

const router = useRouter()
const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()
const playerStore = usePlayerStore()
const player = playerStore.player
const goals = playerStore.todayGoals
const recentRewards = playerStore.recentRewards
const cultivation = ref<CultivationStatus | null>(null)
const regions = ref<MapRegion[]>([])
const worldState = ref<WorldState | null>(null)
const facilityOverview = ref<FacilityOverview | null>(null)
const longTasks = ref<LongTaskList>({ templates: [], tasks: [] })
const chronicles = ref<WorldChronicle[]>([])
const records = ref<TimelineRecord[]>([])
const objectives = ref<GameObjective[]>([])
const messages = ref<string[]>([])
const actingLongTaskId = ref('')
const breakthroughResult = ref<{ success: boolean; event: string; narrative: string[] } | null>(null)
const showOfflinePreview = ref(false)
const error = ref('')
let refreshQueued = false

const progress = computed(() => {
  if (!player.value || player.value.nextBreakthroughExp <= 0) {
    return 0
  }
  return Math.min(100, Math.round((player.value.exp / player.value.nextBreakthroughExp) * 100))
})

const recentRecords = computed(() => records.value)
const briefRecords = computed(() => records.value.slice(0, 3))
const recentChronicles = computed(() => chronicles.value.slice(0, 5))
const briefChronicles = computed(() => chronicles.value.slice(0, 3))
const latestRewards = computed<RewardRecord[]>(() => recentRewards.value.slice(0, 3))
const briefGoals = computed(() => goals.value?.tasks.slice(0, 4) || [])
const hiddenGoalCount = computed(() => Math.max(0, (goals.value?.tasks.length || 0) - briefGoals.value.length))
const inCultivation = computed(() => Boolean(cultivation.value?.inCultivation))
const breakthroughMaterials = computed(() => cultivation.value?.breakthroughMaterials || [])
const missingBreakthroughMaterials = computed(() => breakthroughMaterials.value.filter((item) => !item.sufficient))
const primaryMissingBreakthroughMaterial = computed(() => missingBreakthroughMaterials.value[0] || null)
const breakthroughMaterialIntentQuery = computed(() => {
  const material = primaryMissingBreakthroughMaterial.value
  if (!material) return {}
  return buildMaterialIntentQuery({
    type: 'breakthrough-material',
    material: material.code,
    materialName: material.name,
    source: material.sourceText || '',
    need: Math.max(1, material.requiredQuantity - material.ownedQuantity)
  })
})
const claimableGoals = computed(() => goals.value?.tasks.filter((task) => task.completed && !task.claimed) || [])
const facilities = computed(() => facilityOverview.value?.facilities || [])
const unlockedFacilities = computed(() => facilities.value.filter((facility) => facility.unlocked))
const nextFacility = computed(() => facilities.value.find((facility) => !facility.unlocked) || facilities.value.find((facility) => facility.unlocked && facility.level < facility.maxLevel) || null)
const activeLongTasks = computed(() => longTasks.value.tasks.filter((task) => task.status === 'RUNNING' || task.status === 'READY'))
const readyLongTasks = computed(() => activeLongTasks.value.filter((task) => task.status === 'READY'))
const availableLongTaskTemplates = computed(() => longTasks.value.templates.filter((template) => template.available))
const breakthroughDisabled = computed(() => inCultivation.value || missingBreakthroughMaterials.value.length > 0)
const breakthroughTitle = computed(() => {
  if (inCultivation.value) return '闭关中不能突破'
  if (missingBreakthroughMaterials.value.length > 0) {
    return `缺少 ${missingBreakthroughMaterials.value.map((item) => `${item.name} ${item.ownedQuantity}/${item.requiredQuantity}`).join('、')}`
  }
  return '可尝试突破当前境界'
})

const multiplierLabel = (value: number) => {
  const percent = Math.round((value - 1) * 100)
  if (percent === 0) return '无波动'
  return percent > 0 ? `+${percent}%` : `${percent}%`
}

const recordTypeLabel = (type: string) => {
  const labels: Record<string, string> = { REWARD: '奖励', BATTLE: '战斗', EXPLORE: '探索', ITEM_USE: '服丹', ACTION: '行为' }
  return labels[type] || formatSourceType(type)
}

const formatRecordTime = (value: string) => {
  const d = new Date(value)
  return `${d.getHours().toString().padStart(2, '0')}:${d.getMinutes().toString().padStart(2, '0')}`
}

const load = async () => {
  error.value = ''
  if (!authStore.token) {
    await router.push('/login')
    return
  }
  try {
    const [profile, cultivationStatus, regionList, todayGoals, todayWorldState, worldChronicles, timeline, rewards, objectiveList, facilitiesData, longTaskData] = await Promise.all([
      playerStore.refreshPlayer(),
      api.cultivationStatus(),
      api.regions(),
      playerStore.refreshTodayGoals(),
      api.worldToday(),
      api.worldChronicle(4),
      api.timelineRecords(),
      playerStore.refreshRecentRewards(),
      api.gameObjectives(),
      api.facilities(),
      api.longTasks()
    ])
    playerStore.setPlayer(profile)
    cultivation.value = cultivationStatus
    regions.value = regionList
    playerStore.setTodayGoals(todayGoals)
    playerStore.setRecentRewards(rewards)
    worldState.value = todayWorldState
    facilityOverview.value = facilitiesData
    longTasks.value = longTaskData
    chronicles.value = worldChronicles
    records.value = timeline
    objectives.value = objectiveList
    if (cultivationStatus.gainedExp > 0) {
      showOfflinePreview.value = true
    }
    emit('profile-updated', profile)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  }
}

const queueRefresh = () => {
  if (refreshQueued) return
  refreshQueued = true
  window.setTimeout(() => {
    refreshQueued = false
    void load()
  }, 120)
}

const claimGoal = async (taskCode: string) => {
  try {
    const result = await api.claimGoal(taskCode)
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    await playerStore.refreshTodayGoals(true)
    await playerStore.refreshRecentRewards(true)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '领取失败'
  }
}

const startCultivation = async () => {
  try {
    const result = await api.startCultivation()
    cultivation.value = result
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '闭关失败'
  }
}

const exitCultivation = async () => {
  try {
    const result = await api.settleCultivation()
    cultivation.value = result
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    showOfflinePreview.value = false
  } catch (err) {
    error.value = err instanceof Error ? err.message : '出关失败'
  }
}

const previewExitCultivation = async () => {
  try {
    cultivation.value = await api.cultivationStatus()
    showOfflinePreview.value = true
  } catch (err) {
    error.value = err instanceof Error ? err.message : '获取状态失败'
  }
}

const breakthrough = async () => {
  try {
    const result = await api.breakthrough()
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    cultivation.value = await api.cultivationStatus()
    breakthroughResult.value = { success: result.success, event: result.event, narrative: result.narrative }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '突破失败'
  }
}

const worldBuffsTooltip = computed(() => {
  if (!worldState.value) return ''
  return `闭关 ${multiplierLabel(worldState.value.cultivationRateMultiplier)}\n战斗 ${multiplierLabel(worldState.value.battleRewardMultiplier)}\n探索 ${multiplierLabel(worldState.value.explorationRewardMultiplier)}\n掉落 ${multiplierLabel(worldState.value.rareDropChanceMultiplier)}`
})

const primaryObjective = computed(() => objectives.value[0] || null)
const primaryRoute = computed(() => {
  if (inCultivation.value) return '/'
  if (claimableGoals.value.length > 0) return '/'
  if (primaryObjective.value?.routeTarget) return primaryObjective.value.routeTarget
  return goals.value?.recommendation.route || '/world'
})

const prepareRoute = computed(() => {
  if (missingBreakthroughMaterials.value.length > 0) return '/market'
  if (latestRewards.value.length > 0) return '/inventory'
  return '/professions'
})

const prepareLocation = computed<RouteLocationRaw>(() => {
  if (missingBreakthroughMaterials.value.length > 0) {
    return { path: '/market', query: breakthroughMaterialIntentQuery.value }
  }
  return prepareRoute.value
})

const prepareTitle = computed(() => {
  if (missingBreakthroughMaterials.value.length > 0) return `补齐 ${missingBreakthroughMaterials.value[0].name}`
  if (latestRewards.value.length > 0) return '整理近期收获'
  return '炼制下一轮补给'
})

const prepareDescription = computed(() => {
  if (missingBreakthroughMaterials.value.length > 0) return missingBreakthroughMaterials.value[0].sourceText
  if (latestRewards.value.length > 0) return latestRewards.value.map((reward) => reward.sourceName).join('、')
  return '背包、坊市、副业会把行动收获重新转成下一轮世界行动能力。'
})

const homekeepingTitle = computed(() => {
  if (readyLongTasks.value.length > 0) return `${readyLongTasks.value.length} 个派遣可领取`
  if (activeLongTasks.value.length > 0) return `${activeLongTasks.value.length} 个派遣执行中`
  if (nextFacility.value) return `洞府待营造：${nextFacility.value.name}`
  return '内务已安定'
})

const homekeepingDescription = computed(() => {
  if (readyLongTasks.value.length > 0) return readyLongTasks.value.slice(0, 2).map((task) => task.name).join('、')
  if (activeLongTasks.value.length > 0) return '派遣会把闲置时间转成材料、灵石和修行补给。'
  if (nextFacility.value) return `设施影响闭关收益、派遣产出和回流消耗。当前 ${unlockedFacilities.value.length}/${facilities.value.length} 已开放。`
  return '可以直接按主循环推进修炼、世界、行动、回流和内务。'
})

const homekeepingActionText = computed(() => {
  if (readyLongTasks.value.length > 0) return '一键领取'
  if (nextFacility.value) return '营造设施'
  if (availableLongTaskTemplates.value.length > 0) return '安排派遣'
  return '查看内务'
})

const homekeepingRoute = computed(() => {
  if (nextFacility.value) return '/facilities'
  if (availableLongTaskTemplates.value.length > 0 || activeLongTasks.value.length > 0) return '/long-tasks'
  return '/facilities'
})

type DashboardLoopCard = {
  key: string
  stage: string
  title: string
  description: string
  action: string
  tone?: 'primary' | 'warning'
  disabled?: boolean
  recommended?: boolean
}

const cultivationActionText = computed(() => {
  if (inCultivation.value) return '出关结算'
  if (!breakthroughDisabled.value) return '尝试破境'
  return '入定闭关'
})

const cultivationLoopTitle = computed(() => {
  if (inCultivation.value) return '闭关沉淀中'
  if (!breakthroughDisabled.value) return '破境条件已备'
  return '先积累修为'
})

const cultivationLoopDescription = computed(() => {
  if (inCultivation.value) return `已有 ${cultivation.value?.gainedExp || 0} 修为待纳入丹田。`
  if (!breakthroughDisabled.value) return '材料和修为已满足，可以冲击当前境界。'
  if (missingBreakthroughMaterials.value.length > 0) return breakthroughTitle.value
  return '入定后离线也会继续沉淀修为，游历前可先安排。'
})

const handleCultivationLoop = () => {
  if (inCultivation.value) {
    void previewExitCultivation()
    return
  }
  if (!breakthroughDisabled.value) {
    void breakthrough()
    return
  }
  void startCultivation()
}

const actionRoute = computed<RouteLocationRaw>(() => {
  const target = primaryObjective.value?.routeTarget || goals.value?.recommendation.route || '/explore'
  if (typeof target === 'string' && target && target !== '/' && target !== '/world') return target
  return '/explore'
})

const actionLoopTitle = computed(() => {
  const target = typeof actionRoute.value === 'string' ? actionRoute.value : actionRoute.value.path || ''
  return resultRouteLoopTitle(target, primaryObjective.value?.title || goals.value?.recommendation.title || '执行当前目标')
})

const actionLoopCaption = computed(() => {
  const target = typeof actionRoute.value === 'string' ? actionRoute.value : actionRoute.value.path || ''
  return resultRouteLabel(target)
})

const recommendedLoopKey = computed(() => {
  if (inCultivation.value || !breakthroughDisabled.value) return 'cultivation'
  if (claimableGoals.value.length > 0) return 'return'
  if (missingBreakthroughMaterials.value.length > 0 || latestRewards.value.length > 0) return 'return'
  if (readyLongTasks.value.length > 0 || nextFacility.value) return 'homekeeping'
  if (primaryObjective.value || goals.value?.recommendation) return 'action'
  return 'world'
})

const mainLoopCards = computed<DashboardLoopCard[]>(() => [
  {
    key: 'cultivation',
    stage: '修炼',
    title: cultivationLoopTitle.value,
    description: cultivationLoopDescription.value,
    action: cultivationActionText.value,
    tone: !breakthroughDisabled.value || inCultivation.value ? 'primary' : undefined,
    recommended: recommendedLoopKey.value === 'cultivation'
  },
  {
    key: 'world',
    stage: '世界',
    title: primaryObjective.value?.sourceName || '选择地标',
    description: primaryObjective.value?.reason || '先决定这轮行动发生在哪里。',
    action: '去定点',
    recommended: recommendedLoopKey.value === 'world'
  },
  {
    key: 'action',
    stage: '行动',
    title: actionLoopTitle.value,
    description: primaryObjective.value?.description || '探索、斗法和秘境只处理当前位置的具体事件。',
    action: actionLoopCaption.value,
    tone: 'primary',
    recommended: recommendedLoopKey.value === 'action'
  },
  {
    key: 'return',
    stage: '回流',
    title: nextLoopTitle.value,
    description: nextLoopDescription.value,
    action: actingLongTaskId.value ? '处理中' : nextLoopActionText.value,
    disabled: Boolean(actingLongTaskId.value),
    tone: latestRewards.value.length || missingBreakthroughMaterials.value.length ? 'warning' : undefined,
    recommended: recommendedLoopKey.value === 'return'
  },
  {
    key: 'homekeeping',
    stage: '内务',
    title: homekeepingTitle.value,
    description: homekeepingDescription.value,
    action: actingLongTaskId.value ? '处理中' : homekeepingActionText.value,
    disabled: Boolean(actingLongTaskId.value),
    tone: readyLongTasks.value.length ? 'warning' : undefined,
    recommended: recommendedLoopKey.value === 'homekeeping'
  }
])

const commandTitle = computed(() => {
  if (inCultivation.value) return '先结算闭关收益'
  if (claimableGoals.value.length > 0) return `领取 ${claimableGoals.value.length} 项今日奖励`
  if (primaryObjective.value) return primaryObjective.value.title
  if (!breakthroughDisabled.value) return '破境条件已备'
  if (missingBreakthroughMaterials.value.length > 0) return `补齐 ${missingBreakthroughMaterials.value[0].name}`
  return goals.value?.recommendation.title || '从世界地图选择下一站'
})

const commandDescription = computed(() => {
  if (inCultivation.value) return `已有 ${cultivation.value?.gainedExp || 0} 修为待结算，先把离线收益纳入当前进度。`
  if (claimableGoals.value.length > 0) return claimableGoals.value.slice(0, 2).map((task) => task.name).join('、')
  if (primaryObjective.value) return primaryObjective.value.reason || primaryObjective.value.description
  if (!breakthroughDisabled.value) return '修为和材料都已满足，适合先冲击当前境界再继续游历。'
  if (missingBreakthroughMaterials.value.length > 0) return missingBreakthroughMaterials.value[0].sourceText || breakthroughTitle.value
  return goals.value?.recommendation.description || '修炼、世界、行动、回流和内务会按当前状态自动给出下一步。'
})

const commandMeta = computed(() => {
  if (inCultivation.value) return '修炼'
  if (claimableGoals.value.length > 0) return '日常'
  if (primaryObjective.value) return `${primaryObjective.value.objectiveTypeName} · ${primaryObjective.value.riskText}`
  if (!breakthroughDisabled.value || missingBreakthroughMaterials.value.length > 0) return '破境'
  return worldState.value?.name || '主线'
})

const commandActionText = computed(() => {
  if (inCultivation.value) return '出关结算'
  if (claimableGoals.value.length > 0) return '一键领取'
  if (!breakthroughDisabled.value) return '尝试破境'
  if (missingBreakthroughMaterials.value.length > 0) return '去补材料'
  return primaryObjective.value || goals.value?.recommendation ? '继续推进' : '打开地图'
})

const bottleneckTitle = computed(() => {
  if (inCultivation.value) return '行动锁定：闭关中'
  if (missingBreakthroughMaterials.value.length > 0) return `破境缺口：${missingBreakthroughMaterials.value[0].name}`
  if (readyLongTasks.value.length > 0) return `${readyLongTasks.value.length} 个派遣待领取`
  if (player.value && player.value.hp < Math.ceil(player.value.maxHp * 0.35)) return '气血偏低'
  if (player.value && player.value.mp < Math.ceil(player.value.maxMp * 0.35)) return '灵力偏低'
  if (nextFacility.value) return `洞府设施：${nextFacility.value.name}`
  return '没有硬瓶颈'
})

const bottleneckDescription = computed(() => {
  if (inCultivation.value) return '出关后会恢复探索、斗法、坊市和内务的完整行动链。'
  if (missingBreakthroughMaterials.value.length > 0) return missingBreakthroughMaterials.value[0].sourceText || breakthroughTitle.value
  if (readyLongTasks.value.length > 0) return readyLongTasks.value.slice(0, 2).map((task) => task.name).join('、')
  if (player.value && player.value.hp < Math.ceil(player.value.maxHp * 0.35)) return '斗法和高风险探索前，建议先整理丹药、装备或补给。'
  if (player.value && player.value.mp < Math.ceil(player.value.maxMp * 0.35)) return '功法释放会受影响，先整备能减少战斗中的空转。'
  if (nextFacility.value) return `设施会影响闭关、派遣和整备效率。当前 ${unlockedFacilities.value.length}/${facilities.value.length} 已开放。`
  return '当前可以按主行动推进，再根据结果回到回流、内务或记录。'
})

const bottleneckActionText = computed(() => {
  if (inCultivation.value) return '出关'
  if (missingBreakthroughMaterials.value.length > 0) return '去坊市'
  if (readyLongTasks.value.length > 0) return '领取派遣'
  if (player.value && (player.value.hp < Math.ceil(player.value.maxHp * 0.35) || player.value.mp < Math.ceil(player.value.maxMp * 0.35))) return '整理补给'
  if (nextFacility.value) return '营造设施'
  return '看记录'
})

const nextLoopTitle = computed(() => {
  if (missingBreakthroughMaterials.value.length > 0) return '补材料 -> 破境 -> 回地图'
  if (readyLongTasks.value.length > 0) return '领派遣 -> 回流 -> 回世界'
  if (latestRewards.value.length > 0) return '整理收获 -> 回世界'
  if (primaryObjective.value) return '执行目标 -> 看结果 -> 回流'
  return '世界 -> 行动 -> 回流 -> 内务'
})

const nextLoopDescription = computed(() => {
  if (missingBreakthroughMaterials.value.length > 0) return prepareDescription.value
  if (readyLongTasks.value.length > 0) return readyLongTasks.value.slice(0, 2).map((task) => task.name).join('、')
  if (latestRewards.value.length > 0) return latestRewards.value.map((reward) => reward.sourceName).join('、')
  if (primaryObjective.value) return primaryObjective.value.description
  return '首页只决定下一步，细节留给对应页面处理。'
})

const nextLoopActionText = computed(() => {
  if (missingBreakthroughMaterials.value.length > 0) return '去坊市'
  if (readyLongTasks.value.length > 0) return '领取派遣'
  if (latestRewards.value.length > 0) return '整理背包'
  if (primaryObjective.value) return '推进目标'
  return '打开地图'
})

const handleNextLoop = () => {
  if (missingBreakthroughMaterials.value.length > 0) {
    void router.push(prepareLocation.value)
    return
  }
  if (readyLongTasks.value.length > 0) {
    void claimReadyLongTasks()
    return
  }
  if (latestRewards.value.length > 0) {
    void router.push('/inventory')
    return
  }
  if (primaryObjective.value?.routeTarget) {
    void router.push(primaryObjective.value.routeTarget)
    return
  }
  void router.push('/world')
}

const claimAllGoalRewards = async () => {
  for (const task of claimableGoals.value) {
    await claimGoal(task.code)
  }
}

const handlePrimaryCommand = () => {
  if (inCultivation.value) {
    void previewExitCultivation()
    return
  }
  if (claimableGoals.value.length > 0) {
    void claimAllGoalRewards()
    return
  }
  if (!breakthroughDisabled.value) {
    void breakthrough()
    return
  }
  if (missingBreakthroughMaterials.value.length > 0) {
    void router.push(prepareLocation.value)
    return
  }
  void router.push(primaryRoute.value)
}

const handleBottleneckAction = () => {
  if (inCultivation.value) {
    void previewExitCultivation()
    return
  }
  if (missingBreakthroughMaterials.value.length > 0) {
    void router.push(prepareLocation.value)
    return
  }
  if (readyLongTasks.value.length > 0) {
    void claimReadyLongTasks()
    return
  }
  if (player.value && (player.value.hp < Math.ceil(player.value.maxHp * 0.35) || player.value.mp < Math.ceil(player.value.maxMp * 0.35))) {
    void router.push('/inventory')
    return
  }
  if (nextFacility.value) {
    void router.push('/facilities')
    return
  }
  void router.push('/records')
}

const claimReadyLongTasks = async () => {
  if (readyLongTasks.value.length === 0) return
  for (const task of readyLongTasks.value) {
    actingLongTaskId.value = task.id
    try {
      const result = await api.claimLongTask(task.id)
      playerStore.setPlayer(result.player)
      emit('profile-updated', result.player)
      messages.value.unshift(...result.messages)
    } catch (err) {
      error.value = err instanceof Error ? err.message : '领取派遣失败'
      break
    }
  }
  actingLongTaskId.value = ''
  longTasks.value = await api.longTasks()
  await playerStore.refreshRecentRewards(true)
  window.dispatchEvent(new CustomEvent('xiuxian:long-task-changed'))
}

const handleHomekeeping = () => {
  if (readyLongTasks.value.length > 0) {
    void claimReadyLongTasks()
    return
  }
  void router.push(homekeepingRoute.value)
}

const handleMainLoopCard = (card: DashboardLoopCard) => {
  if (card.key === 'cultivation') {
    handleCultivationLoop()
    return
  }
  if (card.key === 'world') {
    void router.push('/world')
    return
  }
  if (card.key === 'action') {
    void router.push(actionRoute.value)
    return
  }
  if (card.key === 'return') {
    handleNextLoop()
    return
  }
  if (card.key === 'homekeeping') {
    handleHomekeeping()
  }
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:player-updated', queueRefresh)
  window.addEventListener('xiuxian:goals-updated', queueRefresh)
  window.addEventListener('xiuxian:explore-updated', queueRefresh)
  window.addEventListener('xiuxian:facility-updated', queueRefresh)
  window.addEventListener('xiuxian:long-task-changed', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:player-updated', queueRefresh)
  window.removeEventListener('xiuxian:goals-updated', queueRefresh)
  window.removeEventListener('xiuxian:explore-updated', queueRefresh)
  window.removeEventListener('xiuxian:facility-updated', queueRefresh)
  window.removeEventListener('xiuxian:long-task-changed', queueRefresh)
})
</script>

<template>
  <SplitLayout v-if="player && cultivation" :error="error" narrow-title="修仙境地">
    <template #aside>
        <div class="flex-col gap-2">
          <h1>{{ player.nickname }}</h1>
          <div class="text-row">
            <span class="has-tooltip" v-tooltip="`灵根：${formatSpiritRoot(player.spiritRoot)}`">
              {{ formatRealmWithLevel(player.realm, player.realmLevel) }}
            </span>
            <span class="tag" :class="inCultivation ? 'tag-primary' : 'tag-warning'">
              {{ inCultivation ? '闭关中' : '在线游历' }}
            </span>
          </div>
        </div>

        <hr />

        <div class="flex-col gap-3">
          <InfoRow label="破境进度" :value="`${progress}%`" />
          <InfoRow label="气血池" :value="`${player.hp} / ${player.maxHp}`" />
          <InfoRow label="灵力海" :value="`${player.mp} / ${player.maxMp}`" />
          <InfoRow label="储备灵石" :value="player.spiritStone" />
          <InfoRow label="洞府内务" :value="`${unlockedFacilities.length}/${facilities.length} 设施 · ${activeLongTasks.length} 派遣`" />
          <InfoRow label="周天运转" :value="`${cultivation.ratePerHour} / 时辰`">
            <template #label>
              <span class="has-tooltip" v-tooltip="cultivation.toxicityPenaltyPercent > 0 ? `丹毒压制 ${cultivation.toxicityPenaltyPercent}%` : '基础修炼速率'">
                周天运转
              </span>
            </template>
          </InfoRow>
        </div>

        <div class="dashboard-aside-exit">
          <span class="text-label">当前出口</span>
          <strong>{{ commandActionText }}</strong>
          <small>{{ commandMeta }} · {{ nextLoopTitle }}</small>
          <button class="btn btn-primary" type="button" @click="handlePrimaryCommand">
            {{ commandActionText }}
          </button>
        </div>
    </template>

    <template #default>
      <div class="scroll-area flex-col" style="gap: 16px;">
        <section class="dashboard-playflow">
          <div class="dashboard-command-main">
            <span class="text-label has-tooltip" v-tooltip="worldBuffsTooltip">天象：{{ worldState?.name || '平稳' }}</span>
            <h2>{{ commandTitle }}</h2>
            <p>{{ commandDescription }}</p>
            <div class="dashboard-command-meta">
              <span class="tag tag-primary">{{ commandMeta }}</span>
              <span class="tag">{{ formatRealmWithLevel(player.realm, player.realmLevel) }}</span>
              <span class="tag">破境 {{ progress }}%</span>
            </div>
            <div class="dashboard-command-actions">
              <button class="btn btn-primary" type="button" @click="handlePrimaryCommand">
                {{ commandActionText }}
              </button>
              <button class="btn btn-ghost" type="button" @click="router.push(prepareLocation)">
                {{ prepareTitle }}
              </button>
            </div>
          </div>

          <div class="dashboard-command-side">
            <button class="dashboard-bottleneck" type="button" :disabled="Boolean(actingLongTaskId)" @click="handleBottleneckAction">
              <span class="text-label">当前瓶颈</span>
              <strong>{{ bottleneckTitle }}</strong>
              <small>{{ bottleneckDescription }}</small>
              <em>{{ actingLongTaskId ? '处理中' : bottleneckActionText }}</em>
            </button>

            <button class="dashboard-next-loop" type="button" :disabled="Boolean(actingLongTaskId)" @click="handleNextLoop">
              <span class="text-label">下一轮回流</span>
              <strong>{{ nextLoopTitle }}</strong>
              <small>{{ nextLoopDescription }}</small>
              <em>{{ actingLongTaskId ? '处理中' : nextLoopActionText }}</em>
            </button>
          </div>
        </section>

        <section class="dashboard-loop-panel" aria-label="当前主线循环">
          <header class="dashboard-loop-panel__head">
            <div>
              <span class="text-label">玩法主线</span>
              <strong>{{ nextLoopTitle }}</strong>
              <small>{{ nextLoopDescription }}</small>
            </div>
            <button class="btn btn-small btn-primary" type="button" :disabled="Boolean(actingLongTaskId)" @click="handleNextLoop">
              {{ actingLongTaskId ? '处理中' : nextLoopActionText }}
            </button>
          </header>

          <div class="dashboard-loop-inline">
            <button
              v-for="card in mainLoopCards"
              :key="card.key"
              class="dashboard-loop-step"
              :class="[`tone-${card.tone || 'default'}`, { recommended: card.recommended }]"
              type="button"
              :disabled="card.disabled"
              @click="handleMainLoopCard(card)">
              <span>{{ card.stage }}</span>
              <strong>{{ card.title }}</strong>
              <small>{{ card.description }}</small>
              <em>{{ card.recommended ? `推荐：${card.action}` : card.action }}</em>
            </button>
          </div>
        </section>

        <details class="homekeeping-details compact-details" :open="readyLongTasks.length > 0">
          <summary class="homekeeping-details__head">
            <div>
              <span class="text-label">洞府内务</span>
              <strong>{{ homekeepingTitle }}</strong>
            </div>
            <span class="tag">{{ unlockedFacilities.length }}/{{ facilities.length }} 设施 · {{ activeLongTasks.length }} 派遣</span>
          </summary>
          <div class="homekeeping-detail-grid">
            <button class="homekeeping-card" type="button" @click="router.push('/facilities')">
              <span class="text-label">设施</span>
              <strong>{{ unlockedFacilities.length }} / {{ facilities.length }}</strong>
              <small>{{ nextFacility ? `下一项：${nextFacility.name}` : '营造已跟上当前进度' }}</small>
              <em v-if="homekeepingRoute === '/facilities'">推荐处理</em>
            </button>
            <button class="homekeeping-card" type="button" @click="router.push('/long-tasks')">
              <span class="text-label">派遣</span>
              <strong>{{ activeLongTasks.length }} 执行中</strong>
              <small>{{ readyLongTasks.length ? `${readyLongTasks.length} 个可领取` : `${availableLongTaskTemplates.length} 个目标可安排` }}</small>
              <em v-if="homekeepingRoute === '/long-tasks' || readyLongTasks.length">推荐处理</em>
            </button>
          </div>
        </details>

        <details class="objective-strip compact-details" :open="claimableGoals.length > 0">
          <summary class="objective-strip__head">
            <div>
              <span class="text-label">支线与提醒</span>
              <strong>只保留需要处理的下一步</strong>
            </div>
            <span class="tag">{{ objectives.length + claimableGoals.length }}</span>
          </summary>
          <div v-if="claimableGoals.length" class="claim-strip">
            <button
              v-for="task in claimableGoals.slice(0, 2)"
              :key="task.code"
              class="claim-chip"
              type="button"
              :disabled="inCultivation"
              @click="claimGoal(task.code)">
              <span>{{ task.name }}</span>
              <strong>领取</strong>
            </button>
          </div>
          <div v-if="objectives.length" class="objective-strip__list compact">
            <button
              v-for="objective in objectives.slice(0, 3)"
              :key="`${objective.sourceType}:${objective.sourceId}:${objective.title}`"
              class="objective-card"
              type="button"
              @click="router.push(objective.routeTarget || '/')">
              <span>
                <strong>{{ objective.title }}</strong>
                <small>{{ objective.description }}</small>
              </span>
              <small>{{ objective.objectiveTypeName }} · {{ objective.riskText }}</small>
            </button>
          </div>
          <span v-else-if="!claimableGoals.length" class="text-label">没有必须单独处理的支线，按上方主循环推进即可。</span>
        </details>

        <details class="dashboard-brief-panel compact-details">
          <summary class="dashboard-brief-panel__head">
            <div>
              <span class="text-label">今日简报</span>
              <strong>只看主循环之外的背景和记录</strong>
            </div>
            <span class="tag">{{ (goals?.tasks.length || 0) + recentChronicles.length + recentRecords.length }}</span>
          </summary>

          <div class="dashboard-brief-grid">
            <article class="dashboard-brief-card">
              <header>
                <div>
                  <span class="text-label">日常目标</span>
                  <strong>{{ claimableGoals.length ? `${claimableGoals.length} 项可领取` : '按主循环顺手完成' }}</strong>
                </div>
                <span v-if="hiddenGoalCount" class="tag">+{{ hiddenGoalCount }}</span>
              </header>
              <div v-if="latestRewards.length" class="dashboard-reward-chips">
                <span v-for="reward in latestRewards" :key="reward.id" class="tag tag-success">{{ reward.sourceName }}</span>
              </div>
              <div v-if="briefGoals.length" class="dashboard-brief-list">
                <div v-for="task in briefGoals" :key="task.code" class="dashboard-brief-row">
                  <span>
                    <strong>{{ task.name }}</strong>
                    <small>{{ formatTaskType(task.taskType) }} · {{ task.progress }}/{{ task.targetCount }}</small>
                  </span>
                  <button v-if="task.completed && !task.claimed" class="btn btn-small btn-primary" :disabled="inCultivation" @click="claimGoal(task.code)">领取</button>
                  <span v-else-if="task.claimed" class="tag tag-success">已得</span>
                </div>
              </div>
              <span v-else class="text-label dashboard-brief-empty">暂无日常目标。</span>
            </article>

            <article class="dashboard-brief-card">
              <header>
                <div>
                  <span class="text-label">世界风云</span>
                  <strong>{{ briefChronicles[0]?.title || '近期天下太平' }}</strong>
                </div>
                <button v-if="recentChronicles.length" class="btn btn-small btn-ghost" @click="router.push('/chronicle')">更多</button>
              </header>
              <div v-if="briefChronicles.length" class="dashboard-brief-list">
                <button
                  v-for="item in briefChronicles"
                  :key="item.id"
                  class="dashboard-brief-row dashboard-brief-row--button"
                  type="button"
                  @click="router.push('/chronicle')">
                  <span>
                    <strong>{{ item.title }}</strong>
                    <small>{{ item.content }}</small>
                  </span>
                  <small>{{ formatRecordTime(item.createdAt) }}</small>
                </button>
              </div>
              <span v-else class="text-label dashboard-brief-empty">近期天下太平。</span>
            </article>

            <article class="dashboard-brief-card">
              <header>
                <div>
                  <span class="text-label">个人记录</span>
                  <strong>{{ briefRecords[0] ? recordTypeLabel(briefRecords[0].type) : '暂无修行记录' }}</strong>
                </div>
                <button v-if="recentRecords.length" class="btn btn-small btn-ghost" @click="router.push('/records')">手札</button>
              </header>
              <div v-if="briefRecords.length" class="dashboard-brief-list">
                <button
                  v-for="record in briefRecords"
                  :key="record.id"
                  class="dashboard-brief-row dashboard-brief-row--button"
                  type="button"
                  @click="router.push('/records')">
                  <span>
                    <strong>{{ record.title }}</strong>
                    <small>{{ record.summary }}</small>
                  </span>
                  <small>{{ formatRecordTime(record.createdAt) }}</small>
                </button>
              </div>
              <span v-else class="text-label dashboard-brief-empty">暂无修行记录。</span>
            </article>
          </div>
        </details>
      </div>
    </template>
  </SplitLayout>

  <!-- 弹窗：离线/闭关收益预览 -->
  <Modal v-if="showOfflinePreview && cultivation" :show="true" @update:show="showOfflinePreview = false"
         title="修仙岁月" :tag="formatEventType(cultivation.eventType) || '闭关静修'">
    <div class="flex-col gap-2">
      <InfoRow label="流逝时长" :value="`${Math.floor((cultivation.offlineSeconds || 0) / 60)} 分钟`" />
      <InfoRow label="沉淀修为" :value="`+${cultivation.gainedExp}`" value-color="var(--color-success)" />
      <InfoRow label="运转周天" :value="`${cultivation.ratePerHour} / 时辰`" />
    </div>

    <div v-if="cultivation.narrative?.length" class="scroll-area flex-col gap-1" style="max-height: 120px; background: var(--color-surface-muted); padding: 12px; border-radius: 6px; margin-top: 8px;">
      <span v-for="(line, idx) in cultivation.narrative" :key="idx" class="text-label" style="font-size: 13px;">{{ line }}</span>
    </div>

    <template #footer>
      <button class="btn btn-ghost" @click="showOfflinePreview = false">暂且搁置</button>
      <button class="btn btn-primary" @click="exitCultivation">纳入丹田 (结算)</button>
    </template>
  </Modal>

  <!-- 弹窗：突破结果 -->
  <Modal v-if="breakthroughResult" :show="true" @update:show="breakthroughResult = null"
         :title="breakthroughResult.success ? '破境成功' : '冲关受阻'" :tag="breakthroughResult.event">
    <p class="text-label" v-for="(line, idx) in breakthroughResult.narrative" :key="idx">{{ line }}</p>
    <template #footer>
      <button class="btn btn-primary" @click="breakthroughResult = null">收起玉简</button>
    </template>
  </Modal>
</template>
