<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CircleDot, ClipboardList, Compass, Home, Landmark, ListChecks, MapPinned, MessageSquare, MoreHorizontal, Route, ScrollText, Search, ShieldAlert, Sprout, Store, UsersRound } from '@lucide/vue'
import { api, type ApiId, type GameResultCard, type MapNode, type NodeWorldMap, type NodeAction } from '../services/api'
import CompactLog from '../components/CompactLog.vue'
import ResultFlowCard from '../components/ResultFlowCard.vue'
import SideDrawer from '../components/SideDrawer.vue'
import { readMaterialIntent } from '../utils/materialIntent'
import MaterialIntentStrip from '../components/MaterialIntentStrip.vue'
import { resultActionRoute } from '../utils/resultRoute'

const router = useRouter()
const route = useRoute()
const world = ref<NodeWorldMap | null>(null)
const loading = ref(false)
const traveling = ref<ApiId | null>(null)
const acting = ref('')
const selectedAction = ref<NodeAction | null>(null)
const selectedContinent = ref('全部')
const selectedZone = ref('全部')
const selectedNodeId = ref<ApiId | null>(null)
const error = ref('')
const notice = ref('')
const log = ref<string[]>([])
const resultCard = ref<GameResultCard | null>(null)
const activeDrawer = ref<'profile' | 'actions' | 'log' | ''>('')
const travelRemainingSeconds = ref(0)
let travelCountdownTimer: number | undefined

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

const currentNode = computed(() => world.value?.currentNode || null)
const activeTraveling = computed(() => Boolean(world.value?.traveling))
const activeTravelDestination = computed(() => (world.value?.destinationNodeId ? world.value.nodes.find((node) => node.id === world.value?.destinationNodeId) || null : null))
const activeTravelDestinationName = computed(() => world.value?.destinationName || activeTravelDestination.value?.name || '目的地')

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
const materialExploreRoute = computed(() => professionMaterialIntent.value ? { path: '/explore', query: route.query } : '/explore')
const selectedNode = computed(() => world.value?.nodes.find((node) => node.id === selectedNodeId.value) || currentNode.value)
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

const currentNodeActionCount = computed(() => selectedNode.value?.current ? selectedNode.value.actions.length : 0)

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

  if (professionMaterialIntent.value && hasResources) {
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
  if (primaryLocationAction.value) return primaryLocationAction.value.label
  return '当前位置待判断'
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
  return primaryLocationAction.value?.description || '当前位置暂无明确行动，换一个资源、敌踪或特殊地点更清楚的地标。'
})

const worldCommandMeta = computed(() => {
  const node = selectedNode.value
  if (resultCard.value) return resultCard.value.resultTypeName
  if (activeTraveling.value) return '赶路中'
  if (!node) return '世界'
  if (!node.current) return node.reachable ? '赶路' : '未连通'
  return primaryLocationAction.value?.meta || node.nodeTypeName
})

const worldResultActionRoute = computed(() => {
  return resultActionRoute(resultCard.value)
})

const worldCommandActionText = computed(() => {
  const node = selectedNode.value
  if (resultCard.value) return '查看后续去向'
  if (acting.value) return '行动中'
  if (activeTraveling.value) return `尚余 ${formatTravelDuration(travelRemainingSeconds.value)}`
  if (loading.value) return '观测中'
  if (!node) return '选择当前地标'
  if (!node.current) return node.reachable ? travelText(node) : '路线未明'
  return primaryLocationAction.value?.label || '查看细节'
})

const worldCommandDisabled = computed(() => {
  const node = selectedNode.value
  if (loading.value || traveling.value || activeTraveling.value || acting.value) return true
  if (resultCard.value) return !worldResultActionRoute.value
  if (!node) return false
  if (!node.current) return !node.reachable
  return !primaryLocationAction.value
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
  if (primaryLocationAction.value) chips.push(primaryLocationAction.value.label)
  if (selectedNode.value?.encounterTags.length) chips.push(selectedNode.value.encounterTags[0])
  if (selectedNode.value?.resourceTags.length) chips.push(selectedNode.value.resourceTags[0])
  return chips.slice(0, 5)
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
    world.value = await api.nodeWorldMap()
    selectedNodeId.value = world.value.traveling ? world.value.destinationNodeId || world.value.currentNode.id : world.value.currentNode.id
    resultCard.value = world.value.resultCard
    log.value.unshift(...world.value.messages)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '世界地图加载失败'
  } finally {
    loading.value = false
  }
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

const act = async (action: NodeAction) => {
  if (acting.value) return
  if (!action.enabled) {
    notice.value = action.disabledReason || '当前行动暂不可执行'
    return
  }
  if ((action.code === 'CHALLENGE' || action.code === 'TRACK') && action.routeTarget) {
    await router.push(action.routeTarget)
    return
  }
  selectedAction.value = action
}

const confirmAction = async () => {
  if (!selectedAction.value) return
  const action = selectedAction.value
  acting.value = action.code
  error.value = ''
  notice.value = ''
  try {
    const result = await api.actWorldAction(action.code)
    resultCard.value = result.resultCard
    log.value.unshift(...result.messages)
    if (!result.resultCard && result.messages.length) {
      notice.value = result.messages[0]
    }
    world.value = await api.nodeWorldMap()
    selectedNodeId.value = world.value.currentNode.id
  } catch (err) {
    error.value = err instanceof Error ? err.message : '行动失败'
  } finally {
    acting.value = ''
    selectedAction.value = null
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
  !node.reachable && !node.current ? 'locked' : ''
]

const actionIcon = (action: NodeAction) => {
  if (action.code === 'GATHER' || action.code === 'IDENTIFY_HERB') return Sprout
  if (action.code === 'CHALLENGE' || action.code === 'TRACK') return ShieldAlert
  if (action.code === 'SEARCH' || action.code === 'BREAK_ARRAY') return Search
  if (action.code === 'ENTER_LOCATION') return MapPinned
  return Compass
}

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
  if (action.route === '/explore' && professionMaterialIntent.value) {
    await router.push(materialExploreRoute.value)
    return
  }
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
  if (primaryLocationAction.value) {
    await navigateLocationAction(primaryLocationAction.value)
  }
}

const actionTitle = (action: NodeAction) => action.enabled ? action.description : action.disabledReason || action.description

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
  selectedZone.value = '全部'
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
        <button class="btn btn-small btn-ghost" type="button" :disabled="loading" @click="load">
          {{ loading ? '观测中' : '刷新' }}
        </button>
      </div>
    </section>

    <div class="node-world-page">
    <section class="node-map-panel">
      <div v-if="error" class="error-banner">{{ error }}</div>
      <div v-if="notice" class="info-banner">{{ notice }}</div>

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
        <button class="btn btn-small btn-primary" type="button" @click="router.push(materialExploreRoute)">去探索事件</button>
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
              <span class="map-node-card__icon"><CircleDot v-if="node.current" :size="18" /><Landmark v-else :size="18" /></span>
              <span class="map-node-card__body">
                <strong>{{ node.name }}</strong>
                <small>{{ node.nodeTypeName }} · 风险 {{ node.dangerLevel }}</small>
                <small>灵气 {{ node.spiritDensity }} · {{ travelText(node) }}</small>
              </span>
              <span class="map-node-card__state">{{ activeTraveling && node.id === world?.destinationNodeId ? '目的地' : node.current ? '当前' : node.reachable ? '可达' : '已知' }}</span>
            </button>
          </div>
        </div>
      </div>
    </section>

    <section class="node-detail-panel node-detail-panel--summary">
      <header class="section-header">
        <div>
          <span class="text-label">地标决策</span>
          <h2>{{ selectedNode?.name || '未选择地标' }}</h2>
          <small class="text-label">{{ selectedNodeContext }}</small>
        </div>
        <span v-if="selectedNode" class="tag">{{ selectedNode.nodeTypeName }}</span>
      </header>

      <div v-if="selectedNode" class="node-summary-card">
        <p>{{ selectedNode.description }}</p>
        <div class="node-summary-facts">
          <span>风险 {{ selectedNode.dangerLevel }}</span>
          <span>灵气 {{ selectedNode.spiritDensity }}</span>
          <span>深度 {{ selectedNode.exploreDepth }}</span>
        </div>
        <div class="node-tags node-tags--compact">
          <span v-for="tag in selectedNode.resourceTags.slice(0, 2)" :key="`r-${tag}`" class="tag tag-primary">{{ tag }}</span>
          <span v-for="tag in selectedNode.encounterTags.slice(0, 2)" :key="`e-${tag}`" class="tag tag-warning">{{ tag }}</span>
          <span v-if="!selectedNode.resourceTags.length && !selectedNode.encounterTags.length" class="text-label">暂无明确资源或敌踪。</span>
        </div>
      </div>

      <div v-if="selectedNode && !selectedNode.current" class="node-travel-panel">
        <button class="btn btn-primary" type="button" :disabled="activeTraveling || selectedNode.current || !selectedNode.reachable || traveling === selectedNode.id" @click="travel(selectedNode)">
          {{ activeTraveling ? '赶路中' : traveling === selectedNode.id ? '赶路中' : travelText(selectedNode) }}
        </button>
        <span class="text-label">{{ activeTraveling ? `正在前往 ${activeTravelDestinationName}，尚余 ${formatTravelDuration(travelRemainingSeconds)}。` : '抵达后再显示此地可执行的主行动。' }}</span>
      </div>

      <div v-else-if="selectedNode" class="location-command-bar">
        <button
          v-if="primaryLocationAction"
          class="location-command-bar__primary"
          type="button"
          :disabled="Boolean(acting) || !primaryLocationAction.enabled"
          :title="primaryLocationAction.disabledReason || primaryLocationAction.description"
          @click="navigateLocationAction(primaryLocationAction)">
          <component :is="locationActionIcon(primaryLocationAction)" :size="20" />
          <span>
            <strong>{{ primaryLocationAction.label }}</strong>
            <small>{{ primaryLocationAction.meta }}</small>
          </span>
        </button>

        <div class="location-command-bar__quick">
          <button
            v-for="action in supportLocationActions.slice(0, 2)"
            :key="action.key"
            class="location-command-bar__quick-action"
            type="button"
            :title="action.disabledReason || action.description"
            :disabled="Boolean(acting) || !action.enabled"
            @click="navigateLocationAction(action)">
            <component :is="locationActionIcon(action)" :size="18" />
            <span>{{ action.label }}</span>
          </button>
          <button class="location-command-bar__quick-action" type="button" @click="activeDrawer = 'actions'">
            <MoreHorizontal :size="18" />
            <span>全部</span>
          </button>
        </div>
      </div>

      <div class="node-secondary-links">
        <button type="button" :disabled="!selectedNode" title="查看地标档案" @click="activeDrawer = 'profile'">
          <ClipboardList :size="16" />
          <span>档案</span>
          <strong>{{ selectedNode?.zoneName || '未选' }}</strong>
        </button>
        <button type="button" :disabled="!selectedNode?.current" title="查看采集、搜索、挑战等细粒度行动" @click="activeDrawer = 'actions'">
          <ListChecks :size="16" />
          <span>细项</span>
          <strong>{{ currentNodeActionCount }} 个</strong>
        </button>
        <button type="button" title="查看地点日志" @click="activeDrawer = 'log'">
          <ScrollText :size="16" />
          <span>日志</span>
          <strong>{{ log.length }} 条</strong>
        </button>
      </div>
    </section>

    <SideDrawer :show="activeDrawer === 'profile' && Boolean(selectedNode)" :title="selectedNode?.name || '地标档案'" eyebrow="地标档案" @close="activeDrawer = ''">
      <div v-if="selectedNode" class="text-flow">
        <p class="text-value">{{ selectedNode.description }}</p>
        <div class="node-detail-stats">
          <span>大洲：{{ selectedNode.continentName }}</span>
          <span>地界：{{ selectedNode.zoneName }}</span>
          <span>探索深度：{{ selectedNode.exploreDepth }}</span>
          <span>地标类型：{{ selectedNode.nodeTypeName || '地标' }}</span>
        </div>
        <div class="node-tags">
          <span v-for="tag in selectedNode.resourceTags" :key="`drawer-r-${tag}`" class="tag tag-primary">{{ tag }}</span>
          <span v-for="tag in selectedNode.encounterTags" :key="`drawer-e-${tag}`" class="tag tag-warning">{{ tag }}</span>
          <span v-if="!selectedNode.resourceTags.length && !selectedNode.encounterTags.length" class="text-label">暂无明确资源或敌踪。</span>
        </div>
      </div>
    </SideDrawer>

    <SideDrawer :show="activeDrawer === 'actions' && Boolean(selectedNode)" :title="selectedNode?.current ? '当前位置行动' : '前往地标'" eyebrow="行动选择" @close="activeDrawer = ''">
      <div v-if="selectedNode" class="text-flow">
        <div v-if="!selectedNode.current" class="node-travel-panel">
          <button class="btn btn-primary" type="button" :disabled="activeTraveling || selectedNode.current || !selectedNode.reachable || traveling === selectedNode.id" @click="travel(selectedNode)">
            {{ activeTraveling ? '赶路中' : traveling === selectedNode.id ? '赶路中' : travelText(selectedNode) }}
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

          <div v-if="currentNodeActionCount" class="world-advanced-actions">
            <div class="world-advanced-actions__body">
              <span class="text-label">地标行动</span>
              <strong>{{ currentNodeActionCount }} 个可选行动</strong>
              <p class="text-label world-advanced-actions__hint">采集、搜索、挑战等细项行动可直接处理。</p>
            </div>

            <div v-if="selectedAction" class="world-prepare">
              <div class="world-prepare__head">
                <div>
                  <span class="text-label">行动准备</span>
                  <strong>{{ selectedAction.name }}</strong>
                </div>
                <button class="btn btn-small btn-ghost" type="button" @click="selectedAction = null">收起</button>
              </div>
              <div class="world-prepare__body">
                <div>
                  <span class="text-label">准备清单</span>
                  <span v-for="hint in selectedAction.preparationHints" :key="hint">{{ hint }}</span>
                </div>
                <div>
                  <span class="text-label">关联系统</span>
                  <span v-for="system in selectedAction.linkedSystems" :key="system" class="tag tag-primary">{{ system }}</span>
                </div>
                <div>
                  <span class="text-label">失败风险</span>
                  <span v-for="risk in selectedAction.failureRisks" :key="risk">{{ risk }}</span>
                </div>
              </div>
              <div class="world-prepare__footer">
                <button class="btn btn-primary" type="button" :disabled="Boolean(acting)" @click="confirmAction">
                  {{ acting === selectedAction.code ? '执行中' : '确认行动' }}
                </button>
              </div>
            </div>

            <div class="world-actions node-actions">
              <button
                v-for="action in selectedNode.actions"
                :key="action.code"
                :class="['world-action', { selected: selectedAction?.code === action.code }]"
                type="button"
                :disabled="!action.enabled || Boolean(acting)"
                :title="actionTitle(action)"
                @click="act(action)">
                <component :is="actionIcon(action)" :size="18" />
                <span>
                  <strong>{{ action.name }}</strong>
                  <small>{{ acting === action.code ? '执行中' : action.enabled ? `${action.riskLabel} · ${action.costText}` : '今日已完成' }}</small>
                  <small>{{ action.enabled ? action.rewardHint : action.disabledReason }}</small>
                </span>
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
