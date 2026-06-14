<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CircleDot, ClipboardList, Compass, Home, Landmark, MessageSquare, Route, ScrollText, Search, ShieldAlert, Skull, Sprout, Store, UsersRound, Waypoints } from '@lucide/vue'
import { api, type ApiId, type GameResultCard, type MapNode, type NodeWorldMap, type NodeAction, type SkyPhenomenonToday } from '../services/api'
import CompactLog from '../components/CompactLog.vue'
import ResultFlowCard from '../components/ResultFlowCard.vue'
import SideDrawer from '../components/SideDrawer.vue'
import { readMaterialIntent } from '../utils/materialIntent'
import MaterialIntentStrip from '../components/MaterialIntentStrip.vue'
import { resultActionRoute } from '../utils/resultRoute'

const router = useRouter()
const route = useRoute()
const world = ref<NodeWorldMap | null>(null)
const skyPhenomenon = ref<SkyPhenomenonToday | null>(null)
const loading = ref(false)
const traveling = ref<ApiId | null>(null)
const acting = ref('')
const selectedContinent = ref('全部')
const selectedZone = ref('全部')
const selectedNodeId = ref<ApiId | null>(null)
const error = ref('')
const notice = ref('')
const log = ref<string[]>([])
const resultCard = ref<GameResultCard | null>(null)
const activeDrawer = ref<'actions' | 'log' | ''>('')
const travelRemainingSeconds = ref(0)
let travelCountdownTimer: number | undefined
let applyingRouteNodeFocus = false

type LocationAction = {
  key: string
  label: string
  description: string
  intent?: LocationIntent
  route?: string
  meta: string
  primary?: boolean
  enabled: boolean
  disabledReason: string
}

type LocationIntent = 'RESOURCE' | 'CLUE' | 'ENCOUNTER' | 'PREPARE'
type WorldPageIntent = LocationIntent | 'SECRET_REALM'

const currentNode = computed(() => world.value?.currentNode || null)
const activeTraveling = computed(() => Boolean(world.value?.traveling))
const activeTravelDestination = computed(() => (world.value?.destinationNodeId ? world.value.nodes.find((node) => node.id === world.value?.destinationNodeId) || null : null))
const activeTravelDestinationName = computed(() => world.value?.destinationName || activeTravelDestination.value?.name || '目的地')

const queryString = (value: unknown) => {
  if (Array.isArray(value)) return value[0] ? String(value[0]) : ''
  return value ? String(value) : ''
}

const intentActionCodes: Record<LocationIntent, string[]> = {
  RESOURCE: ['GATHER', 'IDENTIFY_HERB', 'REGISTER', 'SEARCH'],
  CLUE: ['SEARCH', 'BREAK_ARRAY', 'ENTER_LOCATION', 'SCOUT'],
  ENCOUNTER: ['TRACK', 'CHALLENGE', 'SCOUT'],
  PREPARE: ['NEGOTIATE', 'CAMP', 'REGISTER', 'SCOUT']
}

const intentName = (intent: LocationIntent) => ({
  RESOURCE: '资源',
  CLUE: '线索',
  ENCOUNTER: '敌踪',
  PREPARE: '整备'
}[intent])

const intentState = (intent: LocationIntent) => {
  const actions = currentNode.value?.actions ?? []
  const candidates = intentActionCodes[intent]
    .map((code) => actions.find((action) => action.code === code))
    .filter((action): action is NodeAction => Boolean(action))
  if (candidates.some((action) => action.enabled)) {
    return { enabled: true, disabledReason: '' }
  }
  if (candidates.some((action) => action.disabledReason.includes('今日已在此地执行过'))) {
    return { enabled: false, disabledReason: '今日此类地点行动已处理完毕，地点日志保留结果，明日可再次获取收益。' }
  }
  return {
    enabled: false,
    disabledReason: candidates.find((action) => action.disabledReason)?.disabledReason || `当前地点没有可执行的${intentName(intent)}行动。`
  }
}
const professionMaterialIntent = computed(() => readMaterialIntent(route.query))
const routeWorldIntent = computed<WorldPageIntent | null>(() => {
  const raw = typeof route.query.intent === 'string' ? route.query.intent.toUpperCase() : ''
  if (raw === 'RESOURCE' || raw === 'CLUE' || raw === 'ENCOUNTER' || raw === 'PREPARE' || raw === 'SECRET_REALM') return raw
  return professionMaterialIntent.value ? 'RESOURCE' : null
})
const requestedLocationIntent = computed<LocationIntent | null>(() => {
  if (routeWorldIntent.value === 'SECRET_REALM') return 'CLUE'
  return routeWorldIntent.value
})
const selectedNode = computed(() => world.value?.nodes.find((node) => node.id === selectedNodeId.value) || currentNode.value)

// 产出原型说明:让玩家一眼明白"这张图适合刷什么、怎么刷"。
const ARCHETYPE_HINTS: Record<string, string> = {
  STEADY: '稳产管饱：低风险、量大稳定，缺基础材料就来这里，但当日重复探幽收益会明显递减。',
  JACKPOT: '搏稀有：越深越险，多数层只有小额保底，但有低概率爆出稀有材料与大笔灵石；当日衰减平缓，适合搏一把。',
  SET_COLLECT: '集碎片：稳定掉落残卷碎片，攒够即可兑换成套大件（功法/图纸/丹方），毕业后可转图。',
  MILESTONE: '进度打卡：逐层产出克制，核心首通给一次性大奖与门票，重复价值低。',
  DYNAMIC: '灵机波动：当日天象顺时整体产出抬升，看准好天再来收益最高。',
}
const archetypeHint = computed(() => ARCHETYPE_HINTS[selectedNode.value?.archetype || ''] || '')

// 今日推荐:在当前可达(可前往或当前位置)的可探幽地标里,挑出原型各异的若干张,
// 直接引导玩家"换图就是换刷法",对抗只盯着一张图反复刷。
const recommendedNodes = computed(() => {
  const nodes = world.value?.nodes || []
  const candidates = nodes.filter((node) => (node.current || node.reachable) && !!node.archetypeLabel)
  const seen = new Set<string>()
  const picks: typeof candidates = []
  for (const node of candidates) {
    if (seen.has(node.archetype)) continue
    seen.add(node.archetype)
    picks.push(node)
    if (picks.length >= 3) break
  }
  return picks
})
const continents = computed(() => ['全部', ...(world.value?.continents || [])])
const zones = computed(() => {
  const nodes = world.value?.nodes || []
  const source = selectedContinent.value === '全部' ? nodes : nodes.filter((node) => node.continentName === selectedContinent.value)
  return ['全部', ...Array.from(new Set(source.map((node) => node.zoneName)))]
})
const filteredNodes = computed(() => (world.value?.nodes || []).filter((node) => {
  const continentOk = selectedContinent.value === '全部' || node.continentName === selectedContinent.value
  const zoneOk = selectedZone.value === '全部' || node.zoneName === selectedZone.value
  return continentOk && zoneOk
}))
const nodesByZone = computed(() => {
  const groups: { zone: string; continent: string; nodes: MapNode[] }[] = []
  const byKey = new Map<string, { zone: string; continent: string; nodes: MapNode[] }>()
  for (const node of filteredNodes.value) {
    const key = `${node.continentName}:${node.zoneName}`
    let group = byKey.get(key)
    if (!group) {
      group = { zone: node.zoneName, continent: node.continentName, nodes: [] }
      byKey.set(key, group)
      groups.push(group)
    }
    group.nodes.push(node)
  }
  return groups
})
const selectedRegionText = computed(() => {
  const continent = selectedContinent.value === '全部' ? '全部大洲' : selectedContinent.value
  const zone = selectedZone.value === '全部' ? '全部地界' : selectedZone.value
  return `${continent} · ${zone}`
})
const destinationSummary = computed(() => {
  const nodes = filteredNodes.value
  const reachable = nodes.filter((node) => node.reachable && !node.current).length
  const current = nodes.find((node) => node.current)
  const travel = activeTraveling.value ? ` · 赶往 ${activeTravelDestinationName.value}` : ''
  return `${nodes.length} 处地标 · ${reachable} 条可行路线${current ? ` · 当前 ${current.name}` : ''}${travel}`
})
const selectedNodeContext = computed(() => {
  const node = selectedNode.value
  if (!node) return '选择一个地标查看可做事项'
  if (activeTraveling.value && node.id === world.value?.destinationNodeId) return `旅途中 · 尚余 ${formatTravelDuration(travelRemainingSeconds.value)}`
  if (activeTraveling.value) return `赶路中，暂不能改道 · 目的地 ${activeTravelDestinationName.value}`
  if (node.current) return '当前位置'
  if (node.reachable) return `可前往 · ${travelText(node)}`
  return node.disabledReason || '路线未明'
})

const coreEntryReady = computed(() => Boolean(selectedNode.value?.current && selectedNode.value?.fullyExplored && selectedNode.value?.coreEntryRoute))

const navigateCoreEntry = async () => {
  const node = selectedNode.value
  if (!node?.coreEntryRoute) return
  await router.push(node.coreEntryRoute)
}

const delve = computed(() => world.value?.delve || null)
const activeDelve = computed(() => (delve.value && delve.value.status === 'ACTIVE') ? delve.value : null)
const delveBusy = ref(false)

const applyWorldMap = () => {
  if (!world.value) return
  resultCard.value = world.value.resultCard
  selectedNodeId.value = world.value.currentNode.id
  if (world.value.messages.length) log.value.unshift(...world.value.messages)
}

const runDelve = async (op: () => Promise<NodeWorldMap>, fallback: string) => {
  if (delveBusy.value || activeTraveling.value) return
  delveBusy.value = true
  error.value = ''
  notice.value = ''
  try {
    world.value = await op()
    applyWorldMap()
  } catch (err) {
    error.value = err instanceof Error ? err.message : fallback
  } finally {
    delveBusy.value = false
  }
}

const beginDelve = () => runDelve(() => api.startDelve(), '探幽失败')
const goDeeper = async () => {
  const current = activeDelve.value
  if (!current) return
  // 抵达战斗核心：先结算本次探幽（落袋暂存收获、标记探明到底），再直接转入迎战守关。
  const toBattleCore = current.atCore && Boolean(current.coreRoute) && current.coreRoute.includes('/battle')
  await runDelve(() => api.delveDeeper(current.currentDepth), toBattleCore ? '迎战失败' : '深入失败')
  if (toBattleCore && !error.value) await router.push(current.coreRoute)
}
const bankHaul = () => runDelve(() => api.bankDelve(), '收手失败')
const chooseDelveEvent = (choiceCode: string) => {
  const current = activeDelve.value
  if (!current || !current.awaitingChoice) return
  return runDelve(() => api.chooseDelveEvent(current.currentDepth, choiceCode), '决策失败')
}

const withNodeContext = (path: string) => {
  const node = selectedNode.value
  if (!node) return path
  return {
    path,
    query: {
      sourceType: 'WORLD_NODE',
      sourceId: String(node.id),
      sourceName: node.name
    }
  }
}

const locationActions = computed<LocationAction[]>(() => {
  const node = selectedNode.value
  if (!node?.current) return []
  const nodeType = node.nodeType.toUpperCase()
  const hasEncounters = node.encounterTags.length > 0 || node.dangerLevel >= 3
  const hasResources = node.resourceTags.length > 0
  const isMarket = nodeType.includes('MARKET') || node.code.includes('MARKET')
  const isRuins = nodeType.includes('RUINS') || node.code.includes('RUINS') || node.description.includes('遗迹')
  const hasSpecialLocation = ['MARKET', 'FERRY', 'PORT', 'HERB_FIELD', 'MINE', 'RUINS', 'CAVE', 'SECT', 'SKY_CITY', 'VOID_RIFT', 'ABYSS', 'NECROPOLIS'].some((type) => nodeType.includes(type))
  const resourceState = intentState('RESOURCE')
  const clueState = intentState('CLUE')
  const encounterState = intentState('ENCOUNTER')
  const prepareState = intentState('PREPARE')
  const actions: LocationAction[] = [
    {
      key: 'resource',
      label: '采集资源',
      description: hasResources ? `自动处理${node.resourceTags.slice(0, 2).join('、')}等材料线索。` : '尝试从当前位置整理可用材料或资源线索。',
      intent: 'RESOURCE',
      meta: '资源',
      ...resourceState
    },
    {
      key: 'clue',
      label: isRuins || hasSpecialLocation ? '寻找入口' : '寻找线索',
      description: '自动处理侦查、搜索、破阵和特殊地点入口。',
      intent: 'CLUE',
      meta: isRuins || hasSpecialLocation ? '秘境/线索' : '线索',
      ...clueState
    },
    {
      key: 'encounter',
      label: '处理敌踪',
      description: hasEncounters ? (node.encounterTags.length ? node.encounterTags.join('、') : '高风险地标会优先转入斗法准备。') : '没有明确敌踪时会先侦查周边风险。',
      intent: 'ENCOUNTER',
      meta: '斗法',
      ...encounterState
    },
    {
      key: 'prepare',
      label: isMarket ? '整备交易' : '整备交互',
      description: isMarket ? '自动处理交涉、交易线索和补给准备。' : '自动处理扎营、登记、交涉等低压行动。',
      intent: 'PREPARE',
      meta: isMarket ? '坊市' : '整备',
      ...prepareState
    }
  ]
  return actions
})

const primaryLocationAction = computed<LocationAction | null>(() => {
  const actions = locationActions.value
  if (!actions.length) return null
  const node = selectedNode.value
  if (!node) return actions[0]
  const nodeType = node.nodeType.toUpperCase()
  const hasEncounters = node.encounterTags.length > 0 || node.dangerLevel >= 3
  const hasResources = node.resourceTags.length > 0
  let preferred: LocationAction | undefined

  if (requestedLocationIntent.value) {
    preferred = actions.find((action) => action.intent === requestedLocationIntent.value)
  } else if (professionMaterialIntent.value && hasResources) {
    preferred = actions.find((action) => action.intent === 'RESOURCE')
  } else if (hasEncounters) {
    preferred = actions.find((action) => action.intent === 'ENCOUNTER')
  } else if (nodeType.includes('MARKET') || node.code.includes('MARKET')) {
    preferred = actions.find((action) => action.intent === 'PREPARE')
  } else if (nodeType.includes('RUINS') || node.description.includes('秘境')) {
    preferred = actions.find((action) => action.intent === 'CLUE')
  } else if (hasResources) {
    preferred = actions.find((action) => action.intent === 'RESOURCE')
  } else {
    preferred = actions.find((action) => action.intent === 'CLUE')
  }
  if (preferred?.enabled) return preferred
  return actions.find((action) => action.enabled) || preferred || actions[0]
})

const supportLocationActions = computed(() => locationActions.value.filter((action) => action.key !== primaryLocationAction.value?.key))
const requestedWorldAction = computed(() => {
  const node = selectedNode.value
  if (!node?.current) return null
  if (routeWorldIntent.value === 'SECRET_REALM' && coreEntryReady.value && node.coreEntryRoute === '/secret-realm') {
    return {
      label: node.coreEntryLabel,
      description: '当前地标已探明核心，可从世界入口进入秘境执行页。'
    }
  }
  if (!requestedLocationIntent.value) return null
  return locationActions.value.find((action) => action.intent === requestedLocationIntent.value && action.enabled) || null
})

const locationLoopTitle = computed(() => {
  const node = selectedNode.value
  if (!node) return '选择地标后再行动'
  if (!node.current) return node.reachable ? '先抵达该地标' : '路线未明，先换目标'
  if (!primaryLocationAction.value) return '当前地标暂无主行动'
  return `${primaryLocationAction.value.label} -> 后续去向`
})

const locationLoopDescription = computed(() => {
  const node = selectedNode.value
  if (!node) return '世界地图负责决定探索、斗法、秘境和经营从哪里开始。'
  if (!node.current) return node.reachable ? `抵达后会按 ${node.name} 的资源、敌踪和风险给出主行动。` : node.disabledReason || '需要先发现或打通路线。'
  if (!primaryLocationAction.value) return '可查看高级地块行动，或换一个资源/敌踪更明确的地标。'
  return primaryLocationAction.value.description
})

const worldCommandTitle = computed(() => {
  const node = selectedNode.value
  if (resultCard.value) return resultCard.value.title
  if (activeTraveling.value) return `赶往 ${activeTravelDestinationName.value}`
  if (loading.value) return '观测世界地标'
  if (!node) return '先选择一个地标'
  if (!node.current) return node.reachable ? `前往 ${node.name}` : `${node.name} 路线未明`
  if (activeDelve.value) return `探幽 · 第 ${activeDelve.value.currentDepth} / ${activeDelve.value.maxDepth} 层`
  if (requestedWorldAction.value) return requestedWorldAction.value.label
  return `在 ${node.name} 探幽`
})

const worldCommandDescription = computed(() => {
  const node = selectedNode.value
  if (resultCard.value) return resultCard.value.summary
  if (activeTraveling.value) return `你仍在${currentNode.value?.name || '当前位置'}，到达前不能再次前往或执行地标行动。尚余 ${formatTravelDuration(travelRemainingSeconds.value)}。`
  if (!node) return '世界页只负责定点和转入；抵达地标后再进入探索、斗法、秘境、坊市或宗门。'
  if (!node.current) {
    return node.reachable
      ? `${travelText(node)} 后接入 ${node.nodeTypeName} 的主行动。`
      : node.disabledReason || '需要先发现路线或从相邻地标推进。'
  }
  if (activeDelve.value) {
    const current = activeDelve.value
    return current.atCore
      ? `已抵达核心边缘，下一步可${current.coreLabel}。`
      : `本层：${current.lastEventDetail || '继续深入'}。下一步风险 ${current.riskPercent}%，可继续深入或收手结算。`
  }
  if (requestedWorldAction.value) return requestedWorldAction.value.description
  return '在此地探幽：每深入一层都有更高的风险与收获，随时可收手落袋；探明到底可冲击核心。'
})

const worldCommandMeta = computed(() => {
  const node = selectedNode.value
  if (resultCard.value) return resultCard.value.resultTypeName
  if (activeTraveling.value) return '赶路中'
  if (!node) return '世界'
  if (!node.current) return node.reachable ? '赶路' : '未连通'
  if (activeDelve.value) return activeDelve.value.atCore ? '核心' : `风险 ${activeDelve.value.riskPercent}%`
  return '探幽'
})

const worldResultActionRoute = computed(() => {
  return resultActionRoute(resultCard.value)
})

const worldCommandActionText = computed(() => {
  const node = selectedNode.value
  if (resultCard.value) return '查看后续去向'
  if (delveBusy.value) return '探查中'
  if (acting.value) return '行动中'
  if (activeTraveling.value) return `尚余 ${formatTravelDuration(travelRemainingSeconds.value)}`
  if (loading.value) return '观测中'
  if (!node) return '选择当前地标'
  if (!node.current) return node.reachable ? travelText(node) : '路线未明'
  if (activeDelve.value) return activeDelve.value.atCore ? activeDelve.value.coreLabel : `深入 ${activeDelve.value.riskPercent}%`
  if (requestedWorldAction.value) return requestedWorldAction.value.label
  return '探幽'
})

const worldCommandDisabled = computed(() => {
  const node = selectedNode.value
  if (loading.value || traveling.value || activeTraveling.value || acting.value || delveBusy.value) return true
  if (resultCard.value) return !worldResultActionRoute.value
  if (!node) return false
  if (!node.current) return !node.reachable
  return false
})

const worldHeaderRegion = computed(() => {
  const node = currentNode.value
  return node ? `${node.continentName} · ${node.zoneName}` : '地标地图'
})

const worldHeaderChips = computed(() => {
  const chips: string[] = []
  if (currentNode.value) chips.push(`当前位置 ${currentNode.value.name}`)
  if (selectedNode.value && selectedNode.value.id !== currentNode.value?.id) chips.push(`选中 ${selectedNode.value.name}`)
  if (activeTraveling.value) chips.push(`赶往 ${activeTravelDestinationName.value}`, `剩余 ${formatTravelDuration(travelRemainingSeconds.value)}`)
  if (resultCard.value) chips.push(resultCard.value.resultTypeName)
  if (activeDelve.value) chips.push(`探幽 ${activeDelve.value.currentDepth}/${activeDelve.value.maxDepth}`)
  if (selectedNode.value?.encounterTags.length) chips.push(selectedNode.value.encounterTags[0])
  if (selectedNode.value?.resourceTags.length) chips.push(selectedNode.value.resourceTags[0])
  return chips.slice(0, 5)
})
const skyNames = computed(() => {
  const names = skyPhenomenon.value?.phenomena.map(item => item.name) || []
  return names.length ? names.join(' · ') : '天象未明'
})
const skyEffectText = computed(() => {
  const effects = skyPhenomenon.value?.phenomena.flatMap(item => item.effectSummaries) || []
  return effects.length ? effects.join(' · ') : '暂无可见天象效果'
})

function formatTravelDuration(seconds: number) {
  const safeSeconds = Math.max(0, Math.floor(seconds || 0))
  if (safeSeconds < 60) return `${safeSeconds} 秒`
  const minutes = Math.floor(safeSeconds / 60)
  const rest = safeSeconds % 60
  return rest > 0 ? `${minutes} 分 ${rest} 秒` : `${minutes} 分`
}

const load = async () => {
  loading.value = true
  error.value = ''
  notice.value = ''
  try {
    const [worldMap, sky] = await Promise.all([
      api.nodeWorldMap(),
      api.skyPhenomenonToday()
    ])
    world.value = worldMap
    skyPhenomenon.value = sky
    applyRouteNodeFocus()
    resultCard.value = world.value.resultCard
    log.value.unshift(...world.value.messages)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '世界地图加载失败'
  } finally {
    loading.value = false
  }
}

const applyRouteNodeFocus = () => {
  if (!world.value) return
  applyingRouteNodeFocus = true
  const routeNodeId = queryString(route.query.nodeId)
  const fallbackNodeId = world.value.traveling ? world.value.destinationNodeId || world.value.currentNode.id : world.value.currentNode.id
  const routeNode = routeNodeId
    ? world.value.nodes.find((node) => String(node.id) === routeNodeId)
    : null
  const nextNode = routeNode || world.value.nodes.find((node) => String(node.id) === String(fallbackNodeId)) || world.value.currentNode
  selectedNodeId.value = nextNode.id
  selectedContinent.value = nextNode.continentName || '全部'
  selectedZone.value = nextNode.zoneName || '全部'
  void nextTick(() => {
    applyingRouteNodeFocus = false
  })
}

const travel = async (node: MapNode) => {
  if (traveling.value || activeTraveling.value || node.current || !node.reachable) return
  traveling.value = node.id
  error.value = ''
  notice.value = ''
  try {
    world.value = await api.travelWorldNode(node.id)
    selectedNodeId.value = world.value.traveling ? world.value.destinationNodeId || node.id : world.value.currentNode.id
    resultCard.value = world.value.resultCard
    log.value.unshift(...world.value.messages)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '前往地标失败'
  } finally {
    traveling.value = null
  }
}

const teleport = async (node: MapNode) => {
  if (traveling.value || activeTraveling.value || node.current || !node.hasTeleport) return
  if (!currentNode.value?.hasTeleport) {
    notice.value = '当前位置没有传送阵，需先前往有传送阵的地标'
    return
  }
  if (node.discoveryLevel === 'DISCOVERED' && node.teleportCost == null) {
    notice.value = '尚未发现该传送阵，先走一次再传送'
    return
  }
  traveling.value = node.id
  error.value = ''
  notice.value = ''
  try {
    world.value = await api.teleportWorldNode(node.id)
    selectedNodeId.value = world.value.currentNode.id
    resultCard.value = world.value.resultCard
    log.value.unshift(...world.value.messages)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '传送失败'
  } finally {
    traveling.value = null
  }
}

const executeIntentAction = async (action: LocationAction) => {
  if (!action.intent || acting.value || activeTraveling.value) return
  if (!action.enabled) {
    notice.value = action.disabledReason || '当前地点暂无可执行行动'
    return
  }
  acting.value = action.intent
  error.value = ''
  notice.value = ''
  try {
    const result = await api.actWorldIntent(action.intent)
    resultCard.value = result.resultCard
    log.value.unshift(...result.messages)
    if (!result.resultCard && result.messages.length) {
      notice.value = result.messages[0]
    }
    world.value = await api.nodeWorldMap()
    selectedNodeId.value = world.value.currentNode.id
    activeDrawer.value = ''
  } catch (err) {
    error.value = err instanceof Error ? err.message : '行动失败'
  } finally {
    acting.value = ''
  }
}

const nodeClass = (node: MapNode) => [
  'map-node-card',
  node.current ? 'current' : '',
  activeTraveling.value && node.id === world.value?.destinationNodeId ? 'travel-target' : '',
  selectedNode.value?.id === node.id ? 'selected' : '',
  node.hasTeleport ? 'has-teleport' : '',
  !node.reachable && !node.current ? 'locked' : ''
]

const locationActionIcon = (action: LocationAction) => {
  if (action.intent === 'RESOURCE') return Sprout
  if (action.intent === 'CLUE') return Search
  if (action.intent === 'ENCOUNTER') return ShieldAlert
  if (action.intent === 'PREPARE') return ClipboardList
  if (action.route === '/market') return Store
  if (action.route === '/sect') return UsersRound
  if (action.route === '/social') return MessageSquare
  if (action.route === '/battle') return ShieldAlert
  if (action.route === '/secret-realm') return Landmark
  if (action.route === '/' || action.route === '/facilities' || action.route === '/long-tasks') return Home
  return Compass
}

const navigateLocationAction = async (action: LocationAction) => {
  if (action.intent) {
    await executeIntentAction(action)
    return
  }
  if (!action.route) return
  if (action.route === '/explore' || action.route === '/battle' || action.route === '/secret-realm') {
    await router.push(withNodeContext(action.route))
    return
  }
  await router.push(action.route)
}

const handleWorldCommand = async () => {
  if (activeTraveling.value) return
  if (resultCard.value) {
    await router.push(worldResultActionRoute.value)
    return
  }
  const node = selectedNode.value
  if (!node) {
    selectedNodeId.value = currentNode.value?.id || null
    return
  }
  if (!node.current) {
    await travel(node)
    return
  }
  if (activeDelve.value) {
    await goDeeper()
    return
  }
  if (routeWorldIntent.value === 'SECRET_REALM' && coreEntryReady.value && node.coreEntryRoute === '/secret-realm') {
    await navigateCoreEntry()
    return
  }
  if (requestedLocationIntent.value && primaryLocationAction.value?.intent === requestedLocationIntent.value) {
    await executeIntentAction(primaryLocationAction.value)
    return
  }
  await beginDelve()
}

const travelText = (node: MapNode) => {
  if (node.current) return '驻足中'
  if (activeTraveling.value && node.id === world.value?.destinationNodeId) return `旅途中 · ${formatTravelDuration(travelRemainingSeconds.value)}`
  if (activeTraveling.value) return '赶路中'
  if (!node.reachable) return node.disabledReason || '路线未明'
  const parts: string[] = []
  if (node.travelSeconds > 0) parts.push(`${node.travelSeconds} 秒`)
  if (node.spiritStoneCost > 0) parts.push(`${node.spiritStoneCost} 灵石`)
  return parts.length ? parts.join(' / ') : '立即前往'
}

watch(selectedContinent, () => {
  if (applyingRouteNodeFocus) return
  selectedZone.value = '全部'
})

watch(() => [route.query.nodeId, route.query.intent], () => {
  applyRouteNodeFocus()
})

watch(
  () => [world.value?.traveling, world.value?.remainingTravelSeconds] as const,
  ([isTraveling, seconds]) => {
    if (travelCountdownTimer !== undefined) {
      window.clearInterval(travelCountdownTimer)
      travelCountdownTimer = undefined
    }
    travelRemainingSeconds.value = Math.max(0, Number(seconds || 0))
    if (!isTraveling || travelRemainingSeconds.value <= 0) return
    travelCountdownTimer = window.setInterval(() => {
      travelRemainingSeconds.value = Math.max(0, travelRemainingSeconds.value - 1)
      if (travelRemainingSeconds.value === 0) {
        if (travelCountdownTimer !== undefined) {
          window.clearInterval(travelCountdownTimer)
          travelCountdownTimer = undefined
        }
        void load()
      }
    }, 1000)
  }
)

onMounted(load)

onBeforeUnmount(() => {
  if (travelCountdownTimer !== undefined) {
    window.clearInterval(travelCountdownTimer)
  }
})
</script>

<template>
  <div class="node-world-shell">
    <section class="world-compact-header">
      <div class="world-compact-header__title">
        <span class="text-label">大千世界</span>
        <h2>{{ worldHeaderRegion }}</h2>
      </div>
      <div class="world-compact-header__command">
        <strong>{{ worldCommandTitle }}</strong>
        <small>{{ worldCommandDescription }}</small>
      </div>
      <div class="world-compact-header__chips">
        <span v-for="chip in worldHeaderChips" :key="chip" class="tag">{{ chip }}</span>
      </div>
      <div class="world-compact-header__actions">
        <button class="btn btn-small btn-primary" type="button" :disabled="worldCommandDisabled" @click="handleWorldCommand">
          {{ traveling || activeTraveling ? '赶路中' : worldCommandActionText }}
        </button>
        <button class="btn btn-small btn-ghost" type="button" @click="selectedNodeId = currentNode?.id || null">当前位置</button>
        <button class="btn btn-small btn-ghost" type="button" @click="router.push('/world-boss')">
          <Skull :size="14" />
          世界Boss
        </button>
        <button class="btn btn-small btn-ghost" type="button" :disabled="loading" @click="load">
          {{ loading ? '观测中' : '刷新' }}
        </button>
      </div>
    </section>

    <div class="node-world-page">
    <section class="node-map-panel">
      <div v-if="error" class="error-banner">{{ error }}</div>
      <div v-if="notice" class="info-banner">{{ notice }}</div>

      <div v-if="skyPhenomenon" class="world-sky-banner">
        <span>天象</span>
        <div>
          <strong>{{ skyNames }}</strong>
          <small>{{ skyEffectText }}</small>
        </div>
      </div>

      <div v-if="activeTraveling" class="travel-status-banner" aria-live="polite">
        <Route :size="18" />
        <div>
          <strong>正在赶往 {{ activeTravelDestinationName }}</strong>
          <span>当前位置仍为 {{ currentNode?.name || '原地' }}，尚余 {{ formatTravelDuration(travelRemainingSeconds) }}，到达前不能再次前往。</span>
        </div>
        <button class="btn btn-small btn-ghost" type="button" :disabled="loading" @click="load">刷新</button>
      </div>

      <MaterialIntentStrip
        v-if="professionMaterialIntent"
        :origin-label="professionMaterialIntent.originLabel"
        :material-name="professionMaterialIntent.materialName"
        :description="professionMaterialIntent.source || (professionMaterialIntent.recipeName ? `用于 ${professionMaterialIntent.recipeName}` : '优先寻找资源地标和采集行动。')">
        <button class="btn btn-small btn-primary" type="button" @click="activeDrawer = 'actions'">查看地标行动</button>
      </MaterialIntentStrip>

      <div class="node-map-control">
        <div>
          <span class="text-label">目的地范围</span>
          <strong>{{ selectedRegionText }}</strong>
          <small>{{ destinationSummary }}</small>
        </div>
        <label class="node-map-select">
          <span class="text-label">大洲</span>
          <select v-model="selectedContinent" aria-label="选择大洲">
            <option v-for="continent in continents" :key="continent" :value="continent">{{ continent }}</option>
          </select>
        </label>
        <label class="node-map-select">
          <span class="text-label">地界</span>
          <select v-model="selectedZone" aria-label="选择地界">
            <option v-for="zone in zones" :key="zone" :value="zone">{{ zone }}</option>
          </select>
        </label>
      </div>

      <div class="node-map-board" aria-label="世界地标">
        <div v-for="group in nodesByZone" :key="`${group.continent}:${group.zone}`" class="map-zone-band">
          <div class="map-zone-band__head">
            <span>{{ group.continent }}</span>
            <strong>{{ group.zone }}</strong>
          </div>
          <div class="map-zone-band__nodes">
            <button
              v-for="node in group.nodes"
              :key="node.id"
              type="button"
              :class="nodeClass(node)"
              :title="node.description"
              @click="selectedNodeId = node.id">
              <span class="map-node-card__icon">
                <CircleDot v-if="node.current" :size="18" />
                <Landmark v-else :size="18" />
                <span v-if="node.hasTeleport" class="map-node-card__teleport" title="设有传送阵" aria-label="设有传送阵">
                  <Waypoints :size="13" />
                </span>
              </span>
              <span class="map-node-card__body">
                <strong>{{ node.name }}</strong>
                <small>
                  {{ node.nodeTypeName }} · 风险 {{ node.dangerLevel }}
                  <em v-if="node.archetypeLabel" class="archetype-tag" :data-archetype="node.archetype">{{ node.archetypeLabel }}</em>
                </small>
                <small>灵气 {{ node.spiritDensity }} · {{ travelText(node) }}</small>
                <small v-if="node.current || node.exploreDepth > 0">{{ node.conquered ? '已征服' : node.fullyExplored ? '已探明 · 可深入核心' : `探明 ${node.exploreDepth}/${node.maxDepth}` }}</small>
              </span>
              <span class="map-node-card__state">{{ activeTraveling && node.id === world?.destinationNodeId ? '目的地' : node.current ? '当前' : node.reachable ? '可达' : '已知' }}</span>
            </button>
          </div>
        </div>
      </div>
    </section>

    <section class="node-detail-panel node-detail-panel--summary">
      <div v-if="recommendedNodes.length > 1" class="delve-recommend">
        <span class="text-label">今日推荐 · 换图换刷法</span>
        <div class="delve-recommend__list">
          <button
            v-for="node in recommendedNodes"
            :key="`rec-${node.id}`"
            type="button"
            class="delve-recommend__chip"
            :data-archetype="node.archetype"
            @click="selectedNodeId = node.id">
            <strong>{{ node.archetypeLabel }}</strong>
            <small>{{ node.name }}</small>
          </button>
        </div>
      </div>
      <header class="section-header">
        <div>
          <span class="text-label">地标决策</span>
          <h2>{{ selectedNode?.name || '未选择地标' }}</h2>
          <small class="text-label">{{ selectedNodeContext }}</small>
        </div>
        <span v-if="selectedNode" class="tag">{{ selectedNode.nodeTypeName }}</span>
        <span v-if="selectedNode?.archetypeLabel" class="tag archetype-tag" :data-archetype="selectedNode.archetype">{{ selectedNode.archetypeLabel }}</span>
      </header>

      <div v-if="selectedNode" class="node-summary-card">
        <p>{{ selectedNode.description }}</p>
        <div class="node-summary-facts">
          <span>风险 {{ selectedNode.dangerLevel }}</span>
          <span>灵气 {{ selectedNode.spiritDensity }}</span>
          <span :class="{ 'is-full': selectedNode.fullyExplored }">探明 {{ selectedNode.exploreDepth }}/{{ selectedNode.maxDepth }}</span>
        </div>
        <div class="node-depth-bar" :title="selectedNode.depthHint" aria-hidden="true">
          <i v-for="step in selectedNode.maxDepth" :key="step" :class="{ filled: step <= selectedNode.exploreDepth }" />
        </div>
        <div class="node-tags node-tags--compact">
          <span v-for="tag in selectedNode.resourceTags.slice(0, 2)" :key="`r-${tag}`" class="tag tag-primary">{{ tag }}</span>
          <span v-for="tag in selectedNode.encounterTags.slice(0, 2)" :key="`e-${tag}`" class="tag tag-warning">{{ tag }}</span>
          <span v-if="!selectedNode.resourceTags.length && !selectedNode.encounterTags.length" class="text-label">暂无明确资源或敌踪。</span>
        </div>
        <p v-if="archetypeHint" class="node-archetype-hint">{{ archetypeHint }}</p>
      </div>

      <div v-if="coreEntryReady" class="node-core-entry" :class="{ 'is-conquered': selectedNode?.conquered }">
        <div>
          <span class="text-label">{{ selectedNode?.conquered ? '已征服核心' : '已探明核心' }}</span>
          <strong>{{ selectedNode?.coreEntryLabel }}</strong>
          <small>{{ selectedNode?.depthHint }}</small>
        </div>
        <button class="btn btn-small btn-primary" type="button" @click="navigateCoreEntry">{{ selectedNode?.conquered ? '再次挑战' : selectedNode?.coreEntryLabel }}</button>
      </div>

      <div v-if="selectedNode && !selectedNode.current" class="node-travel-panel">
        <button class="btn btn-primary" type="button" :disabled="activeTraveling || selectedNode.current || !selectedNode.reachable || traveling === selectedNode.id" @click="travel(selectedNode)">
          {{ activeTraveling ? '赶路中' : traveling === selectedNode.id ? '赶路中' : travelText(selectedNode) }}
        </button>
        <button v-if="currentNode?.hasTeleport && selectedNode.hasTeleport && selectedNode.teleportCost != null" class="btn btn-secondary" type="button" :disabled="activeTraveling || selectedNode.current || traveling === selectedNode.id" @click="teleport(selectedNode)" :title="`传送费用 ${selectedNode.teleportCost} 灵石`">
          传送 ({{ selectedNode.teleportCost }} 石)
        </button>
        <span class="text-label">{{ activeTraveling ? `正在前往 ${activeTravelDestinationName}，尚余 ${formatTravelDuration(travelRemainingSeconds)}。` : '抵达后再显示此地可执行的主行动。' }}</span>
      </div>

      <div v-else-if="selectedNode" class="delve-panel">
        <template v-if="activeDelve">
          <div class="delve-panel__status">
            <span class="text-label">探幽中 · 第 {{ activeDelve.currentDepth }} / {{ activeDelve.maxDepth }} 层</span>
            <strong>{{ activeDelve.lastEventTitle || '继续深入' }}</strong>
            <small>{{ activeDelve.lastEventDetail }}</small>
          </div>
          <div class="delve-panel__haul">
            <span class="text-label">暂存收获</span>
            <template v-if="activeDelve.pendingHaul.length">
              <span v-for="(item, index) in activeDelve.pendingHaul" :key="index" class="tag tag-primary">{{ item }}</span>
            </template>
            <span v-else class="text-label">空</span>
          </div>
          <div v-if="!activeDelve.atCore && !activeDelve.awaitingChoice" class="delve-panel__risk">
            <span class="text-label">下一步风险 {{ activeDelve.riskPercent }}%</span>
            <div class="delve-risk-bar"><i :style="{ width: activeDelve.riskPercent + '%' }" /></div>
          </div>
          <div v-if="activeDelve.awaitingChoice && activeDelve.pendingEvent" class="delve-panel__event">
            <span class="text-label">{{ activeDelve.pendingEvent.title || '当前事件' }}</span>
            <p class="delve-event__desc">{{ activeDelve.pendingEvent.description }}</p>
            <div class="delve-event__choices">
              <button
                v-for="choice in activeDelve.pendingEvent.choices"
                :key="choice.code"
                class="btn btn-primary delve-event__choice"
                type="button"
                :disabled="delveBusy"
                @click="chooseDelveEvent(choice.code)"
              >
                <span class="delve-event__label">{{ choice.label }}</span>
                <small class="delve-event__meta">
                  风险 {{ choice.risk }}%{{ choice.costSpiritStone ? ` · 耗灵石 ${choice.costSpiritStone}` : '' }}{{ choice.rewardHint ? ` · ${choice.rewardHint}` : '' }}
                </small>
              </button>
            </div>
            <p class="text-label delve-panel__hint">先做出抉择，再继续深入或收手。</p>
          </div>
          <div v-else class="delve-panel__actions">
            <button class="btn btn-primary" type="button" :disabled="delveBusy" @click="goDeeper">
              {{ delveBusy ? '探查中' : activeDelve.atCore ? activeDelve.coreLabel : `深入（风险 ${activeDelve.riskPercent}%）` }}
            </button>
            <button class="btn btn-ghost" type="button" :disabled="delveBusy" @click="bankHaul">收手结算</button>
          </div>
        </template>
        <template v-else-if="coreEntryReady && !selectedNode.conquered">
          <p class="text-label delve-panel__hint">已探明至核心，{{ selectedNode.coreEntryLabel }}即可征服此地。</p>
          <button class="btn btn-small btn-ghost" type="button" @click="activeDrawer = 'actions'">高级行动</button>
        </template>
        <template v-else>
          <button class="btn btn-primary delve-panel__start" type="button" :disabled="delveBusy || activeTraveling" @click="beginDelve">
            {{ delveBusy ? '探查中' : (selectedNode.conquered || selectedNode.fullyExplored) ? '再探此地' : '探幽此地' }}
          </button>
          <p class="text-label delve-panel__hint">逐层深入：每一步 roll 收获与风险，随时收手落袋；探明到底可冲击核心。</p>
          <button class="btn btn-small btn-ghost" type="button" @click="activeDrawer = 'actions'">高级行动</button>
        </template>
      </div>

      <div class="node-secondary-links">
        <button type="button" title="查看地点日志" @click="activeDrawer = 'log'">
          <ScrollText :size="16" />
          <span>地点日志</span>
          <strong>{{ log.length }} 条</strong>
        </button>
      </div>
    </section>

    <SideDrawer :show="activeDrawer === 'actions' && Boolean(selectedNode)" :title="selectedNode?.current ? '当前位置行动' : '前往地标'" eyebrow="行动选择" @close="activeDrawer = ''">
      <div v-if="selectedNode" class="text-flow">
        <div v-if="!selectedNode.current" class="node-travel-panel">
          <button class="btn btn-primary" type="button" :disabled="activeTraveling || selectedNode.current || !selectedNode.reachable || traveling === selectedNode.id" @click="travel(selectedNode)">
            {{ activeTraveling ? '赶路中' : traveling === selectedNode.id ? '赶路中' : travelText(selectedNode) }}
          </button>
          <button v-if="currentNode?.hasTeleport && selectedNode.hasTeleport && selectedNode.teleportCost != null" class="btn btn-secondary" type="button" :disabled="activeTraveling || selectedNode.current || traveling === selectedNode.id" @click="teleport(selectedNode)" :title="`传送费用 ${selectedNode.teleportCost} 灵石`">
            传送 ({{ selectedNode.teleportCost }} 石)
          </button>
          <span class="text-label">{{ activeTraveling ? `正在前往 ${activeTravelDestinationName}，尚余 ${formatTravelDuration(travelRemainingSeconds)}。` : '抵达后会显示该地标可执行的探索、斗法、经营或宗门行动。' }}</span>
        </div>

        <template v-else>
          <div class="location-action-panel">
            <div class="location-action-panel__head">
              <div>
                <span class="text-label">主行动</span>
                <strong>{{ locationLoopTitle }}</strong>
                <small>{{ locationLoopDescription }}</small>
              </div>
              <span class="tag">{{ locationActions.length }}</span>
            </div>

            <button
              v-if="primaryLocationAction"
              class="location-primary-action"
              type="button"
              :disabled="Boolean(acting) || !primaryLocationAction.enabled"
              :title="primaryLocationAction.disabledReason || primaryLocationAction.description"
              @click="navigateLocationAction(primaryLocationAction)">
              <component :is="locationActionIcon(primaryLocationAction)" :size="20" />
              <span>
                <small>推荐主行动</small>
                <strong>{{ primaryLocationAction.label }}</strong>
                <em>{{ primaryLocationAction.enabled ? primaryLocationAction.description : primaryLocationAction.disabledReason }}</em>
              </span>
              <b>{{ primaryLocationAction.meta }}</b>
            </button>

            <div v-if="supportLocationActions.length" class="location-action-grid">
              <button
                v-for="action in supportLocationActions"
                :key="`drawer-${action.key}`"
                class="location-action"
                type="button"
                :disabled="Boolean(acting) || !action.enabled"
                :title="action.disabledReason || action.description"
                @click="navigateLocationAction(action)">
                <component :is="locationActionIcon(action)" :size="18" />
                <span>
                  <strong>{{ action.label }}</strong>
                  <small>{{ action.enabled ? action.description : action.disabledReason }}</small>
                </span>
                <em>{{ action.meta }}</em>
              </button>
            </div>
          </div>
        </template>
      </div>
    </SideDrawer>

    <SideDrawer :show="activeDrawer === 'log'" title="地点日志" eyebrow="行动记录" @close="activeDrawer = ''">
      <div class="text-flow">
        <ResultFlowCard v-if="resultCard" :card="resultCard" compact />
        <CompactLog class="node-log-compact" title="地点日志" :messages="log" empty-text="暂无赶路、发现或行动记录。" :limit="8" open />
      </div>
    </SideDrawer>
    </div>
  </div>
</template>

<style scoped>
.archetype-tag {
  display: inline-block;
  margin-left: 4px;
  padding: 0 6px;
  border-radius: 8px;
  font-size: 11px;
  font-style: normal;
  line-height: 1.6;
  color: #fff;
  background: #6b7280;
}
.archetype-tag[data-archetype='STEADY'] { background: #2f9e44; }
.archetype-tag[data-archetype='JACKPOT'] { background: #e8590c; }
.archetype-tag[data-archetype='SET_COLLECT'] { background: #1c7ed6; }
.archetype-tag[data-archetype='MILESTONE'] { background: #7048e8; }
.archetype-tag[data-archetype='DYNAMIC'] { background: #0ca678; }
.node-archetype-hint {
  margin: 8px 0 0;
  padding: 8px 10px;
  border-radius: 8px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-secondary, #555);
  background: rgba(120, 120, 120, 0.08);
}
.delve-recommend {
  margin-bottom: 12px;
}
.delve-recommend__list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
}
.delve-recommend__chip {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  padding: 6px 10px;
  border: 1px solid rgba(120, 120, 120, 0.25);
  border-left: 3px solid #6b7280;
  border-radius: 8px;
  background: var(--surface, #fff);
  cursor: pointer;
}
.delve-recommend__chip strong {
  font-size: 12px;
}
.delve-recommend__chip small {
  font-size: 11px;
  color: var(--text-secondary, #666);
}
.delve-recommend__chip[data-archetype='STEADY'] { border-left-color: #2f9e44; }
.delve-recommend__chip[data-archetype='JACKPOT'] { border-left-color: #e8590c; }
.delve-recommend__chip[data-archetype='SET_COLLECT'] { border-left-color: #1c7ed6; }
.delve-recommend__chip[data-archetype='MILESTONE'] { border-left-color: #7048e8; }
.delve-recommend__chip[data-archetype='DYNAMIC'] { border-left-color: #0ca678; }
.world-sky-banner {
  display: grid;
  grid-template-columns: 46px minmax(0, 1fr);
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  padding: 10px 12px;
  border: 1px solid color-mix(in srgb, var(--color-warning) 28%, var(--color-border));
  border-radius: 8px;
  background: color-mix(in srgb, var(--color-warning) 9%, var(--color-surface));
}

.world-sky-banner > span {
  display: grid;
  width: 40px;
  height: 32px;
  place-items: center;
  border-radius: 6px;
  background: color-mix(in srgb, var(--color-warning) 14%, transparent);
  color: var(--color-warning);
  font-size: 12px;
  font-weight: 700;
}

.world-sky-banner > div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.world-sky-banner strong,
.world-sky-banner small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.world-sky-banner small {
  color: var(--color-muted);
  font-size: 12px;
}

.node-depth-bar {
  display: flex;
  gap: 4px;
  margin: 6px 0 2px;
}

.node-depth-bar i {
  flex: 1;
  height: 5px;
  border-radius: 3px;
  background: currentColor;
  opacity: 0.16;
  transition: opacity 0.2s ease;
}

.node-depth-bar i.filled {
  opacity: 0.7;
}

.node-summary-facts span.is-full {
  font-weight: 600;
}

.node-core-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 10px;
  padding: 10px 12px;
  border: 1px solid currentColor;
  border-radius: 10px;
  background: rgba(125, 211, 160, 0.08);
}

.node-core-entry > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.node-core-entry strong {
  font-size: 0.95rem;
}

.node-core-entry small {
  opacity: 0.7;
}

.node-core-entry.is-conquered {
  background: rgba(212, 175, 110, 0.1);
}

.node-core-entry .btn {
  flex-shrink: 0;
}

.delve-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 10px;
  padding: 12px;
  border: 1px solid currentColor;
  border-radius: 12px;
  background: rgba(125, 211, 160, 0.06);
}

.delve-panel__status {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.delve-panel__status strong {
  font-size: 0.95rem;
}

.delve-panel__status small {
  opacity: 0.75;
}

.delve-panel__haul {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.delve-panel__risk {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.delve-panel__event {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.delve-event__desc {
  margin: 0;
  font-size: 13px;
  color: var(--color-text);
}

.delve-event__choices {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.delve-event__choice {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  width: 100%;
  min-width: 0;
  text-align: left;
  white-space: normal;
}

.delve-event__label {
  font-size: 14px;
}

.delve-event__meta {
  max-width: 100%;
  font-size: 12px;
  opacity: 0.85;
  overflow-wrap: anywhere;
}

.delve-risk-bar {
  height: 6px;
  border-radius: 4px;
  background: currentColor;
  opacity: 0.16;
  overflow: hidden;
}

.delve-risk-bar i {
  display: block;
  height: 100%;
  border-radius: 4px;
  background: #d98c6a;
  opacity: 0.9;
  transition: width 0.25s ease;
}

.delve-panel__actions {
  display: flex;
  gap: 10px;
}

.delve-panel__actions .btn {
  flex: 1;
}

.delve-panel__start {
  align-self: flex-start;
}

.delve-panel__hint {
  margin: 0;
  opacity: 0.75;
}
</style>
