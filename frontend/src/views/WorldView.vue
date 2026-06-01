<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CircleDot, Compass, Home, Landmark, MapPinned, MessageSquare, Route, Search, ShieldAlert, Sprout, Store, UsersRound } from '@lucide/vue'
import { api, type ApiId, type GameResultCard, type MapNode, type NodeWorldMap, type TileAction } from '../services/api'
import CompactLog from '../components/CompactLog.vue'
import ResultFlowCard from '../components/ResultFlowCard.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'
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
const selectedAction = ref<TileAction | null>(null)
const selectedContinent = ref('全部')
const selectedZone = ref('全部')
const selectedNodeId = ref<ApiId | null>(null)
const error = ref('')
const log = ref<string[]>([])
const resultCard = ref<GameResultCard | null>(null)
const activeDrawer = ref<'profile' | 'actions' | 'log' | ''>('')

type LocationAction = {
  key: string
  label: string
  description: string
  route: string
  meta: string
  primary?: boolean
}

const currentNode = computed(() => world.value?.currentNode || null)
const currentTile = computed(() => world.value?.currentTile || null)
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
  return `${nodes.length} 处地标 · ${reachable} 条可行路线${current ? ` · 当前 ${current.name}` : ''}`
})
const selectedNodeContext = computed(() => {
  const node = selectedNode.value
  if (!node) return '选择一个地标查看可做事项'
  if (node.current) return '当前位置'
  if (node.reachable) return `可前往 · ${travelText(node)}`
  return node.disabledReason || '路线未明'
})

const currentTileActionCount = computed(() => selectedNode.value?.current ? selectedNode.value.actions.length : 0)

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
  const actions: LocationAction[] = []
  const nodeType = node.nodeType.toUpperCase()
  const hasEncounters = node.encounterTags.length > 0 || node.dangerLevel >= 3
  const hasResources = node.resourceTags.length > 0
  const isMarket = nodeType.includes('MARKET') || node.code.includes('MARKET')
  const isRuins = nodeType.includes('RUINS') || node.code.includes('RUINS') || node.description.includes('遗迹')
  const isCave = nodeType.includes('CAVE') || node.description.includes('洞府')
  const isSectResource = nodeType.includes('HERB') || node.description.includes('宗门') || node.resourceTags.some((tag) => tag.includes('灵草') || tag.includes('材料'))

  if (isMarket) {
    actions.push({ key: 'market', label: '采购补给', description: '买卖丹药、材料和破境缺口。', route: '/market', meta: '坊市' })
    actions.push({ key: 'social', label: '打听消息', description: '把行商传闻和事件链线索接到社交情报。', route: '/social', meta: '情报' })
  }

  if (isCave) {
    actions.push({ key: 'homekeeping', label: '回洞府整备', description: '洞府首页统一处理闭关、设施、派遣和破境准备。', route: '/', meta: '洞府' })
  }

  actions.push({ key: 'explore', label: isRuins ? '探入遗迹' : '深入探索', description: '触发当前位置的文字事件、资源和线索。', route: '/explore', meta: '探索', primary: true })

  if (hasEncounters) {
    actions.push({ key: 'battle', label: '追踪敌踪', description: node.encounterTags.length ? node.encounterTags.join('、') : '此地风险较高，适合寻找斗法目标。', route: '/battle', meta: '斗法' })
  }

  if (isRuins || node.description.includes('秘境')) {
    actions.push({ key: 'secret', label: '查看秘境', description: '遗迹和异常灵机可能开启秘境推进。', route: '/secret-realm', meta: '秘境' })
  }

  if (isSectResource) {
    actions.push({ key: 'sect', label: '宗门备案', description: hasResources ? `提交或经营${node.resourceTags.slice(0, 2).join('、')}线索。` : '把当前位置线索接到宗门资源。', route: '/sect', meta: '宗门' })
  }

  if (!isMarket && hasResources) {
    actions.push({ key: 'market-sell', label: '查看行情', description: '把采集和战利品带回坊市判断价格。', route: '/market', meta: '经营' })
  }

  const deduped = actions.filter((action, index, list) => list.findIndex((item) => item.route === action.route) === index)
  return deduped.slice(0, 5)
})

const primaryLocationAction = computed<LocationAction | null>(() => {
  const actions = locationActions.value
  if (!actions.length) return null
  const node = selectedNode.value
  if (!node) return actions[0]
  const nodeType = node.nodeType.toUpperCase()
  const hasEncounters = node.encounterTags.length > 0 || node.dangerLevel >= 3
  const hasResources = node.resourceTags.length > 0

  if (professionMaterialIntent.value && hasResources) {
    return actions.find((action) => action.route === '/explore') || actions[0]
  }
  if (hasEncounters) {
    return actions.find((action) => action.route === '/battle') || actions.find((action) => action.route === '/explore') || actions[0]
  }
  if (nodeType.includes('MARKET') || node.code.includes('MARKET')) {
    return actions.find((action) => action.route === '/market') || actions[0]
  }
  if (nodeType.includes('RUINS') || node.description.includes('秘境')) {
    return actions.find((action) => action.route === '/secret-realm') || actions.find((action) => action.route === '/explore') || actions[0]
  }
  return actions.find((action) => action.primary) || actions[0]
})

const supportLocationActions = computed(() => locationActions.value.filter((action) => action.key !== primaryLocationAction.value?.key))

const locationLoopTitle = computed(() => {
  const node = selectedNode.value
  if (!node) return '选择地标后再行动'
  if (!node.current) return node.reachable ? '先抵达该地标' : '路线未明，先换目标'
  if (!primaryLocationAction.value) return '当前地标暂无主行动'
  return `${primaryLocationAction.value.label} -> 结果回流`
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
  if (loading.value) return '观测世界地标'
  if (!node) return '先选择一个地标'
  if (!node.current) return node.reachable ? `前往 ${node.name}` : `${node.name} 路线未明`
  if (primaryLocationAction.value) return primaryLocationAction.value.label
  return '当前位置待判断'
})

const worldCommandDescription = computed(() => {
  const node = selectedNode.value
  if (resultCard.value) return resultCard.value.summary
  if (!node) return '世界页只负责定点和分流；抵达地标后再进入探索、斗法、秘境、坊市或宗门。'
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
  if (!node) return '世界'
  if (!node.current) return node.reachable ? '赶路' : '未连通'
  return primaryLocationAction.value?.meta || node.nodeTypeName
})

const worldResultActionRoute = computed(() => {
  return resultActionRoute(resultCard.value)
})

const worldCommandActionText = computed(() => {
  const node = selectedNode.value
  if (resultCard.value) return '按结果回流'
  if (loading.value) return '观测中'
  if (!node) return '选择当前地标'
  if (!node.current) return node.reachable ? travelText(node) : '路线未明'
  return primaryLocationAction.value?.label || '查看细节'
})

const worldCommandDisabled = computed(() => {
  const node = selectedNode.value
  if (loading.value || traveling.value) return true
  if (resultCard.value) return !worldResultActionRoute.value
  if (!node) return false
  if (!node.current) return !node.reachable
  return !primaryLocationAction.value
})

const worldRouteSteps = computed(() => {
  const node = selectedNode.value
  return [
    {
      key: 'select',
      label: '定点',
      title: node ? node.name : currentNode.value?.name || '选择地标',
      active: Boolean(node && !node.current)
    },
    {
      key: 'action',
      label: '分流',
      title: node?.current ? (primaryLocationAction.value?.label || '查看行动') : '抵达后分流',
      active: Boolean(node?.current && !resultCard.value)
    },
    {
      key: 'return',
      label: '回流',
      title: resultCard.value?.title || '奖励/线索回整备',
      active: Boolean(resultCard.value)
    }
  ]
})

const worldFlowChips = computed(() => {
  const chips = [worldCommandMeta.value]
  if (selectedNode.value) chips.push(`风险 ${selectedNode.value.dangerLevel}`, `灵气 ${selectedNode.value.spiritDensity}`)
  if (selectedNode.value?.resourceTags.length) chips.push(`资源 ${selectedNode.value.resourceTags.slice(0, 2).join('、')}`)
  if (selectedNode.value?.encounterTags.length) chips.push(`敌踪 ${selectedNode.value.encounterTags.slice(0, 2).join('、')}`)
  if (resultCard.value?.linkedSystems.length) chips.push(...resultCard.value.linkedSystems.slice(0, 2).map((system) => `回流到 ${system}`))
  return chips
})

const worldFlowStates = computed(() => [
  {
    label: '当前地标',
    title: currentNode.value?.name || '未定位',
    description: currentNode.value ? `${currentNode.value.continentName} / ${currentNode.value.zoneName}` : '先从地图选择可达地标。'
  },
  {
    label: '选中目标',
    title: selectedNode.value?.name || '待选择',
    description: selectedNodeContext.value
  }
])

const applyWorldFlow = (flow: { key: string }) => {
  if (flow.key === 'select') {
    selectedNodeId.value = currentNode.value?.id || null
    return
  }
  if (flow.key === 'action') {
    void handleWorldCommand()
    return
  }
  if (flow.key === 'return') {
    void router.push(resultCard.value ? worldResultActionRoute.value : '/')
  }
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    world.value = await api.nodeWorldMap()
    selectedNodeId.value = world.value.currentNode.id
    resultCard.value = world.value.resultCard
    log.value.unshift(...world.value.messages)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '世界地图加载失败'
  } finally {
    loading.value = false
  }
}

const travel = async (node: MapNode) => {
  if (traveling.value || node.current || !node.reachable) return
  traveling.value = node.id
  error.value = ''
  try {
    world.value = await api.travelWorldNode(node.id)
    selectedNodeId.value = world.value.currentNode.id
    resultCard.value = world.value.resultCard
    log.value.unshift(...world.value.messages)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '前往地标失败'
  } finally {
    traveling.value = null
  }
}

const act = async (action: TileAction) => {
  if (acting.value || !action.enabled) return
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
  try {
    const result = await api.actWorldTile(action.code)
    resultCard.value = result.resultCard
    log.value.unshift(...result.messages)
    world.value = await api.nodeWorldMap()
    selectedNodeId.value = world.value.currentNode.id
  } catch (err) {
    error.value = err instanceof Error ? err.message : '行动失败'
  } finally {
    acting.value = ''
    selectedAction.value = null
  }
}

const nodeClass = (node: MapNode) => [
  'map-node-card',
  node.current ? 'current' : '',
  selectedNode.value?.id === node.id ? 'selected' : '',
  !node.reachable && !node.current ? 'locked' : ''
]

const actionIcon = (action: TileAction) => {
  if (action.code === 'GATHER' || action.code === 'IDENTIFY_HERB') return Sprout
  if (action.code === 'CHALLENGE' || action.code === 'TRACK') return ShieldAlert
  if (action.code === 'SEARCH' || action.code === 'BREAK_ARRAY') return Search
  if (action.code === 'ENTER_LOCATION') return MapPinned
  return Compass
}

const locationActionIcon = (action: LocationAction) => {
  if (action.route === '/market') return Store
  if (action.route === '/sect') return UsersRound
  if (action.route === '/social') return MessageSquare
  if (action.route === '/battle') return ShieldAlert
  if (action.route === '/secret-realm') return Landmark
  if (action.route === '/' || action.route === '/facilities' || action.route === '/long-tasks') return Home
  return Compass
}

const navigateLocationAction = async (action: LocationAction) => {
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

const actionTitle = (action: TileAction) => action.enabled ? action.description : action.disabledReason || action.description

const travelText = (node: MapNode) => {
  if (node.current) return '驻足中'
  if (!node.reachable) return node.disabledReason || '路线未明'
  const parts: string[] = []
  if (node.travelSeconds > 0) parts.push(`${node.travelSeconds} 秒`)
  if (node.spiritStoneCost > 0) parts.push(`${node.spiritStoneCost} 灵石`)
  return parts.length ? parts.join(' / ') : '立即前往'
}

watch(selectedContinent, () => {
  selectedZone.value = '全部'
})

onMounted(load)
</script>

<template>
  <div class="node-world-shell">
    <ModuleFlowPanel
      eyebrow="世界主行动"
      :title="worldCommandTitle"
      :description="worldCommandDescription"
      :chips="worldFlowChips"
      :states="worldFlowStates"
      :flows="worldRouteSteps.map((step) => ({ ...step, description: step.active ? '当前阶段' : locationLoopDescription, action: step.key === 'select' ? '看当前位置' : step.key === 'action' ? worldCommandActionText : '回洞府' }))"
      :primary-action="traveling ? '赶路中' : worldCommandActionText"
      :busy="Boolean(traveling)"
      :disabled="worldCommandDisabled"
      @primary="handleWorldCommand"
      @flow="applyWorldFlow">
      <template #actions>
        <MainlineQuickLinks
          small
          :primary-route="worldResultActionRoute || primaryLocationAction?.route || '/world'"
          :routes="[worldResultActionRoute || '', primaryLocationAction?.route || '', '/explore', '/battle', '/inventory', '/']"
          :labels="{ '/': '回洞府', '/inventory': '回流整备' }" />
        <button class="btn btn-ghost" type="button" @click="selectedNodeId = currentNode?.id || null">当前位置</button>
      </template>
    </ModuleFlowPanel>

    <div class="node-world-page">
    <section class="node-map-panel">
      <header class="section-header">
        <div>
          <span class="text-label">大千世界</span>
          <h2>{{ currentNode ? `${currentNode.continentName} · ${currentNode.zoneName}` : '地标地图' }}</h2>
        </div>
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="load">
          {{ loading ? '观测中' : '刷新' }}
        </button>
      </header>

      <div v-if="error" class="error-banner">{{ error }}</div>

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
              <span class="map-node-card__state">{{ node.current ? '当前' : node.reachable ? '可达' : '已知' }}</span>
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
        <button class="btn btn-primary" type="button" :disabled="selectedNode.current || !selectedNode.reachable || traveling === selectedNode.id" @click="travel(selectedNode)">
          {{ traveling === selectedNode.id ? '赶路中' : travelText(selectedNode) }}
        </button>
        <span class="text-label">抵达后再显示此地可执行的主行动。</span>
      </div>

      <div v-else-if="selectedNode" class="location-action-panel location-action-panel--compact">
        <div class="location-action-panel__head">
          <div>
            <span class="text-label">当前位置行动</span>
            <strong>{{ locationLoopTitle }}</strong>
            <small>{{ locationLoopDescription }}</small>
          </div>
          <button class="btn btn-small btn-ghost" type="button" @click="activeDrawer = 'actions'">全部行动</button>
        </div>

        <button
          v-if="primaryLocationAction"
          class="location-primary-action"
          type="button"
          @click="navigateLocationAction(primaryLocationAction)">
          <component :is="locationActionIcon(primaryLocationAction)" :size="20" />
          <span>
            <small>推荐主行动</small>
            <strong>{{ primaryLocationAction.label }}</strong>
            <em>{{ primaryLocationAction.description }}</em>
          </span>
          <b>{{ primaryLocationAction.meta }}</b>
        </button>

        <div v-if="supportLocationActions.length" class="location-action-grid location-action-grid--compact">
          <button
            v-for="action in supportLocationActions.slice(0, 2)"
            :key="action.key"
            class="location-action"
            type="button"
            @click="navigateLocationAction(action)">
            <component :is="locationActionIcon(action)" :size="18" />
            <span>
              <strong>{{ action.label }}</strong>
              <small>{{ action.meta }}</small>
            </span>
          </button>
        </div>
      </div>

      <div class="node-secondary-links">
        <button type="button" :disabled="!selectedNode" @click="activeDrawer = 'profile'">
          <span>地标档案</span>
          <strong>{{ selectedNode ? `${selectedNode.continentName} / ${selectedNode.zoneName}` : '未选择' }}</strong>
        </button>
        <button type="button" :disabled="!selectedNode?.current" @click="activeDrawer = 'actions'">
          <span>底层行动</span>
          <strong>{{ currentTileActionCount }} 个可选</strong>
        </button>
        <button type="button" @click="activeDrawer = 'log'">
          <span>地点日志</span>
          <strong>{{ log.length }} 条</strong>
        </button>
      </div>

      <ResultFlowCard v-if="resultCard" :card="resultCard" compact />
    </section>

    <SideDrawer :show="activeDrawer === 'profile' && Boolean(selectedNode)" :title="selectedNode?.name || '地标档案'" eyebrow="地标档案" @close="activeDrawer = ''">
      <div v-if="selectedNode" class="text-flow">
        <p class="text-value">{{ selectedNode.description }}</p>
        <div class="node-detail-stats">
          <span>大洲：{{ selectedNode.continentName }}</span>
          <span>地界：{{ selectedNode.zoneName }}</span>
          <span>探索深度：{{ selectedNode.exploreDepth }}</span>
          <span>底层地块：{{ currentTile?.terrainName || '未定位' }}</span>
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
          <button class="btn btn-primary" type="button" :disabled="selectedNode.current || !selectedNode.reachable || traveling === selectedNode.id" @click="travel(selectedNode)">
            {{ traveling === selectedNode.id ? '赶路中' : travelText(selectedNode) }}
          </button>
          <span class="text-label">抵达后会显示该地标可执行的探索、斗法、经营或宗门行动。</span>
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
              @click="navigateLocationAction(primaryLocationAction)">
              <component :is="locationActionIcon(primaryLocationAction)" :size="20" />
              <span>
                <small>推荐主行动</small>
                <strong>{{ primaryLocationAction.label }}</strong>
                <em>{{ primaryLocationAction.description }}</em>
              </span>
              <b>{{ primaryLocationAction.meta }}</b>
            </button>

            <div v-if="supportLocationActions.length" class="location-action-grid">
              <button
                v-for="action in supportLocationActions"
                :key="`drawer-${action.key}`"
                class="location-action"
                type="button"
                @click="navigateLocationAction(action)">
                <component :is="locationActionIcon(action)" :size="18" />
                <span>
                  <strong>{{ action.label }}</strong>
                  <small>{{ action.description }}</small>
                </span>
                <em>{{ action.meta }}</em>
              </button>
            </div>
          </div>

          <div v-if="currentTileActionCount" class="world-advanced-actions">
            <div class="world-advanced-actions__body">
              <span class="text-label">高级地块行动</span>
              <strong>{{ currentTileActionCount }} 个底层行动</strong>
              <p class="text-label world-advanced-actions__hint">这里保留采集、搜索、挑战等细粒度操作。</p>
            </div>
            <div class="world-actions node-actions">
              <button
                v-for="action in selectedNode.actions"
                :key="action.code"
                class="world-action"
                type="button"
                :disabled="!action.enabled || Boolean(acting)"
                :title="actionTitle(action)"
                @click="act(action)">
                <component :is="actionIcon(action)" :size="18" />
                <span>
                  <strong>{{ action.name }}</strong>
                  <small>{{ acting === action.code ? '执行中' : `${action.riskLabel} · ${action.costText}` }}</small>
                  <small>{{ action.rewardHint }}</small>
                </span>
              </button>
            </div>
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
        </template>
      </div>
    </SideDrawer>

    <SideDrawer :show="activeDrawer === 'log'" title="地点日志" eyebrow="行动记录" @close="activeDrawer = ''">
      <div class="text-flow">
        <ResultFlowCard v-if="resultCard" :card="resultCard" compact />
        <CompactLog class="node-log-compact" title="地点日志" :messages="log" empty-text="赶路、发现和行动结果会显示在这里。" :limit="8" open />
      </div>
    </SideDrawer>
    </div>
  </div>
</template>
