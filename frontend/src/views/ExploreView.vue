<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { api, type ApiId, type EventChain, type EventChainChoice, type ExploreChoice, type ExploreEvent, type ExploreStatus, type GameResultCard, type InventoryItem, type MapRegion, type PlayerIntel } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { readMaterialIntent } from '../utils/materialIntent'
import { resultActionRoute } from '../utils/resultRoute'
import CompactLog from '../components/CompactLog.vue'
import ListItem from '../components/ListItem.vue'
import MaterialIntentStrip from '../components/MaterialIntentStrip.vue'
import ResultFlowCard from '../components/ResultFlowCard.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'

const regions = ref<MapRegion[]>([])
const router = useRouter()
const route = useRoute()
const selectedRegionId = ref<ApiId>('2002')
const event = ref<ExploreEvent | null>(null)
const playerStore = usePlayerStore()
const player = playerStore.player
const status = ref<ExploreStatus | null>(null)
const chains = ref<EventChain[]>([])
const intelRecords = ref<PlayerIntel[]>([])
const inventory = ref<InventoryItem[]>([])
const selectedSupplyCodes = ref<string[]>([])
const messages = ref<string[]>([])
const narrative = ref<string[]>([])
const rewardMessages = ref<string[]>([])
const lastResult = ref<{ eventName: string; choiceLabel: string; success: boolean } | null>(null)
const resultCard = ref<GameResultCard | null>(null)
const loading = ref(false)
const revealing = ref(false)
const buyingIntel = ref(false)
const chainLoading = ref(false)
const chainChoiceCode = ref('')
const error = ref('')
let refreshQueued = false

const selectedRegion = computed(() => regions.value.find((region) => region.id === selectedRegionId.value))
const materialIntent = computed(() => readMaterialIntent(route.query))
const materialWorldRoute = computed(() => ({ path: '/world', query: route.query }))
const materialMarketRoute = computed(() => ({ path: '/market', query: route.query }))
const materialDispatchRoute = computed(() => ({ path: '/long-tasks', query: route.query }))
const currentRegion = computed(() => regions.value.find((region) => region.id === player.value?.currentRegionId))
const requestedEventRegionId = computed<ApiId | null>(() => {
  if (route.query.event === 'MARKET_PATTERN_LEDGER_REVIEW') return '2001'
  if (route.query.event === 'FERRY_TIDEWARD_STOCK') return '2006'
  if (route.query.event === 'MINE_BRACER_CACHE') return '2007'
  if (route.query.event === 'WASTE_BONE_CACHE') return '2008'
  return null
})
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const currentLocationTitle = computed(() => status.value?.currentNodeName || currentRegion.value?.name || selectedRegion.value?.name || '未定位地标')
const currentLocationSubtitle = computed(() => {
  if (!status.value?.currentNodeId) return currentTileText.value
  return [status.value.currentContinentName, status.value.currentZoneName, status.value.currentNodeTypeName].filter(Boolean).join(' · ')
})
const currentLocationDescription = computed(() => status.value?.currentNodeDescription || currentTileText.value)
const currentTileText = computed(() => {
  if (!status.value?.currentTileId) return '尚未进入世界地图'
  const parts = [status.value.currentTerrainName || '未知地形']
  if (status.value.currentTileRiskLevel !== null) parts.push(`风险 ${status.value.currentTileRiskLevel}`)
  if (status.value.currentTileSpiritDensity !== null) parts.push(`灵气 ${status.value.currentTileSpiritDensity}`)
  if (status.value.currentTileSpecialLocationName) parts.push(status.value.currentTileSpecialLocationName)
  return parts.join(' · ')
})

const cooldownText = computed(() => {
  if (!status.value || status.value.cooldownSeconds <= 0) return ''
  return `${status.value.cooldownSeconds} 秒后可再次探索`
})

const startDisabledReason = computed(() => {
  if (loading.value) return '探索中'
  if (inCultivation.value) return '闭关中不能探索'
  if (event.value || status.value?.hasActiveSession) return '请先结算当前探索'
  if (status.value && status.value.remainingCount <= 0) return '今日探索次数已用尽'
  if (cooldownText.value) return cooldownText.value
  return ''
})

const selectedRegionHasIntel = computed(() => status.value?.intelRegionId === selectedRegionId.value && (status.value?.intelRiskReduction || 0) > 0)
const exploringCurrentRegion = computed(() => selectedRegionId.value === player.value?.currentRegionId)
const explorationTargetText = computed(() => {
  if (status.value?.currentNodeId) return currentLocationTitle.value
  if (!selectedRegion.value) return '未选择探索目标'
  return `${selectedRegion.value.name}${exploringCurrentRegion.value ? '（当前地界）' : '（高级修正）'}`
})
const exploreSourceText = computed(() => {
  if (!status.value?.currentNodeId) return '先从世界地图选择地标'
  return `${currentLocationTitle.value} · ${currentLocationSubtitle.value || currentTileText.value}`
})
const activeChain = computed(() => chains.value.find((chain) => chain.status === 'ACTIVE') || null)
const claritySupply = computed(() => inventory.value.find((item) => item.code === 'CLEAR_TOXIN_PILL') || null)
const canCarryClaritySupply = computed(() => (claritySupply.value?.quantity || 0) > 0 && !event.value && !status.value?.hasActiveSession)
const chainProgress = computed(() => {
  if (!activeChain.value || activeChain.value.maxSteps <= 0) return 0
  return Math.min(100, Math.round((activeChain.value.currentStep / activeChain.value.maxSteps) * 100))
})
const exploreCommandTitle = computed(() => {
  if (event.value) return `结算：${event.value.name}`
  if (resultCard.value) return resultCard.value.title
  if (inCultivation.value) return '闭关中，先回洞府'
  if (!status.value?.currentNodeId) return '先在世界地图定一个地标'
  if (startDisabledReason.value) return startDisabledReason.value
  return `处理 ${currentLocationTitle.value} 的事件`
})

const exploreCommandDescription = computed(() => {
  if (event.value) return event.value.description
  if (resultCard.value) return resultCard.value.summary
  if (inCultivation.value) return '闭关状态会锁住游历、斗法和事件链，出关后再继续当前路线。'
  if (!status.value?.currentNodeId) return '世界地图负责定点，探索页只处理当前位置的事件、线索和收益回流。'
  if (startDisabledReason.value) return `${exploreSourceText.value} · ${currentTileText.value}`
  return `${exploreSourceText.value} · ${currentLocationDescription.value}`
})

const exploreResultActionRoute = computed(() => {
  return resultActionRoute(resultCard.value)
})

const exploreCommandActionText = computed(() => {
  if (event.value) return '选择下方决断'
  if (resultCard.value) return '按结果回流'
  if (inCultivation.value) return '回洞府'
  if (!status.value?.currentNodeId) return '去世界定点'
  if (loading.value) return '探索中'
  return startDisabledReason.value || '处理事件'
})

const exploreCommandDisabled = computed(() => {
  if (event.value) return true
  if (resultCard.value) return !exploreResultActionRoute.value
  if (inCultivation.value) return false
  if (!status.value?.currentNodeId) return false
  return Boolean(startDisabledReason.value)
})

const exploreRouteSteps = computed(() => [
  {
    key: 'world',
    label: '来源地标',
    title: status.value?.currentNodeId ? currentLocationTitle.value : '未定位',
    active: !status.value?.currentNodeId
  },
  {
    key: 'event',
    label: '当前位置事件',
    title: event.value ? event.value.name : startDisabledReason.value || '可行动',
    active: Boolean(event.value) || Boolean(!resultCard.value && status.value?.currentNodeId)
  },
  {
    key: 'flow',
    label: '收益回流',
    title: resultCard.value?.title || activeChain.value?.chainName || '等待结果',
    active: Boolean(resultCard.value)
  }
])

const exploreFlowChips = computed(() => {
  const chips = [status.value?.currentNodeId ? '已接入世界' : '需要定点']
  if (status.value) chips.push(`今日 ${status.value.remainingCount}/${status.value.dailyLimit}`)
  chips.push(event.value ? '待决断' : resultCard.value ? '已结算' : '待触发')
  if (activeChain.value) chips.push(`线索 ${activeChain.value.currentStep}/${activeChain.value.maxSteps}`)
  return chips
})

const exploreFlowStates = computed(() => [
  {
    label: '地标',
    title: currentLocationTitle.value,
    description: currentLocationSubtitle.value || currentTileText.value
  },
  {
    label: '脚下地块',
    title: status.value?.currentTerrainName || '未明',
    description: currentTileText.value
  }
])

const exploreFlowSteps = computed(() => exploreRouteSteps.value.map((step) => ({
  ...step,
  description: step.key === 'world'
    ? '世界页负责定点，探索页只处理当前位置事件。'
    : step.key === 'event'
      ? exploreCommandDescription.value
      : resultCard.value?.summary || '事件结果会回到背包、坊市、宗门或下一处地标。',
  action: step.key === 'world'
    ? '换地标'
    : step.key === 'event'
      ? exploreCommandActionText.value
      : '按结果回流',
  disabled: step.key === 'event' ? exploreCommandDisabled.value : false
})))

const applyExploreFlow = (flow: { key: string }) => {
  if (flow.key === 'world') {
    void router.push('/world')
    return
  }
  if (flow.key === 'event') {
    void handleExploreCommand()
    return
  }
  if (flow.key === 'flow') {
    void router.push(exploreResultActionRoute.value || '/inventory')
  }
}

const intelText = computed(() => {
  if (!status.value?.intelRegionId || status.value.intelRiskReduction <= 0) return '暂无情报'
  const region = regions.value.find((item) => item.id === status.value?.intelRegionId)
  return `${region?.name || '未知区域'}：风险 -${status.value.intelRiskReduction}% · ${status.value.intelRewardHint || '收益未明'}`
})

const riskLabel = (risk: number) => {
  if (risk >= 30) return '高风险'
  if (risk >= 10) return '有风险'
  return '低风险'
}

const realmRank = (realm: string) => {
  const ranks: Record<string, number> = { QI_REFINING: 0, FOUNDATION: 1, GOLDEN_CORE: 2, NASCHANT_SOUL: 3 }
  return ranks[realm] ?? 0
}

const rewardPreview = (choice: ExploreChoice) => {
  try {
    const reward = JSON.parse(choice.rewardJson || '{}') as { exp?: number; spiritStone?: number; items?: Array<{ code?: string }> }
    const labels: string[] = []
    if (typeof reward.exp === 'number' && reward.exp > 0) labels.push('修为')
    if (typeof reward.spiritStone === 'number' && reward.spiritStone > 0) labels.push('灵石')
    if (Array.isArray(reward.items) && reward.items.length > 0) labels.push('物品')
    return labels.length > 0 ? labels : ['无固定收益']
  } catch {
    return ['奖励待辨']
  }
}

const chainEffectLabel = (effect: string) => {
  const labels: Record<string, string> = {
    CLUE: '线索',
    RESOURCE: '资源',
    REWARD: '奖励',
    BATTLE: '战斗',
    MARKET: '坊市'
  }
  return labels[effect] || '推进'
}

const chainRewardPreview = (choice: EventChainChoice) => {
  try {
    const reward = JSON.parse(choice.rewardJson || '{}') as { exp?: number; spiritStone?: number; items?: unknown[] }
    const labels: string[] = []
    if (reward.exp) labels.push('修为')
    if (reward.spiritStone) labels.push('灵石')
    if (Array.isArray(reward.items) && reward.items.length > 0) labels.push('物品')
    return labels.length ? labels.join(' / ') : chainEffectLabel(choice.effect)
  } catch {
    return chainEffectLabel(choice.effect)
  }
}

const toggleSupply = (code: string) => {
  if (selectedSupplyCodes.value.includes(code)) {
    selectedSupplyCodes.value = selectedSupplyCodes.value.filter((item) => item !== code)
  } else {
    selectedSupplyCodes.value = [code]
  }
}

const load = async () => {
  error.value = ''
  try {
    const [profile, regionList, exploreStatus, eventChains, recentIntel, items] = await Promise.all([playerStore.refreshPlayer(), api.regions(), api.exploreStatus(), api.eventChains(), api.intelRecords(), api.inventory()])
    playerStore.setPlayer(profile)
    status.value = exploreStatus
    chains.value = eventChains
    intelRecords.value = recentIntel
    inventory.value = items
    regions.value = regionList.filter((region) => realmRank(profile.realm) >= realmRank(region.minRealm))
    selectedRegionId.value = requestedEventRegionId.value
      || regions.value.find((region) => region.id === profile.currentRegionId)?.id
      || regions.value[0]?.id
      || regionList[0]?.id
      || '2002'
  } catch (err) {
    error.value = err instanceof Error ? err.message : '探索初始化失败'
  }
}

const handleExploreCommand = async () => {
  if (event.value) return
  if (resultCard.value) {
    await router.push(exploreResultActionRoute.value)
    return
  }
  if (inCultivation.value) {
    await router.push('/')
    return
  }
  if (!status.value?.currentNodeId) {
    await router.push('/world')
    return
  }
  if (!startDisabledReason.value) {
    await startExplore()
  }
}

const startChain = async () => {
  if (chainLoading.value) return
  chainLoading.value = true
  error.value = ''
  try {
    const requestedChainCode = typeof route.query.chainCode === 'string' ? route.query.chainCode : undefined
    const chain = await api.startEventChain(status.value?.currentTileId || null, requestedChainCode)
    chains.value = [chain, ...chains.value.filter((item) => item.id !== chain.id)]
    resultCard.value = chain.resultCard
    intelRecords.value = await api.intelRecords()
    messages.value.unshift(...chain.messages)
    if (requestedChainCode) {
      const nextQuery = { ...route.query }
      delete nextQuery.chainCode
      await router.replace({ path: route.path, query: nextQuery })
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '事件链触发失败'
  } finally {
    chainLoading.value = false
  }
}

const chooseChain = async (choice: EventChainChoice) => {
  if (!activeChain.value || chainChoiceCode.value) return
  chainChoiceCode.value = choice.code
  error.value = ''
  try {
    const chain = await api.chooseEventChain(activeChain.value.id, choice.code, activeChain.value.currentStep)
    chains.value = [chain, ...chains.value.filter((item) => item.id !== chain.id)]
    resultCard.value = chain.resultCard
    intelRecords.value = await api.intelRecords()
    messages.value.unshift(...chain.messages)
    if (choice.routeTarget) {
      window.setTimeout(() => {
        void router.push(choice.routeTarget)
      }, 100)
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '事件链推进失败'
  } finally {
    chainChoiceCode.value = ''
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

const startExplore = async () => {
  loading.value = true
  error.value = ''
  narrative.value = []
  rewardMessages.value = []
  lastResult.value = null
  resultCard.value = null
  try {
    const requestedEventCode = typeof route.query.event === 'string' ? route.query.event : undefined
    event.value = await api.startExplore(selectedRegionId.value, selectedSupplyCodes.value, requestedEventCode)
    selectedSupplyCodes.value = []
    if (requestedEventCode) {
      const nextQuery = { ...route.query }
      delete nextQuery.event
      await router.replace({ path: route.path, query: nextQuery })
    }
    status.value = await api.exploreStatus()
    inventory.value = await api.inventory()
    messages.value.unshift(`发现事件：${event.value.name}`)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '探索失败'
  } finally {
    loading.value = false
  }
}

const buyIntel = async () => {
  if (!selectedRegion.value || buyingIntel.value) return
  buyingIntel.value = true
  error.value = ''
  try {
    const result = await api.buyExploreIntel(selectedRegionId.value)
    status.value = result.status
    messages.value.unshift(`打听到${result.regionName}情报：风险降低 ${result.riskReduction}%，可能收获 ${result.rewardHint}`)
    playerStore.setPlayer(await playerStore.refreshPlayer(true))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '情报打听失败'
  } finally {
    buyingIntel.value = false
  }
}

const choose = async (choiceCode: string) => {
  if (!event.value) return
  loading.value = true
  revealing.value = true
  narrative.value = []
  rewardMessages.value = []
  lastResult.value = null
  resultCard.value = null
  try {
    const result = await api.resolveExplore(event.value.sessionId, choiceCode)
    await new Promise((resolve) => window.setTimeout(resolve, 450))
    playerStore.setPlayer(result.player)
    inventory.value = await api.inventory()
    narrative.value = result.narrative
    rewardMessages.value = result.reward.messages.length > 0 ? result.reward.messages : result.messages
    lastResult.value = { eventName: result.eventName, choiceLabel: result.choiceLabel, success: result.success }
    resultCard.value = result.resultCard
    messages.value.unshift(...result.messages)
    event.value = null
    status.value = await api.exploreStatus()
    chains.value = await api.eventChains()
    intelRecords.value = await api.intelRecords()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '探索结算失败')
  } finally {
    loading.value = false
    revealing.value = false
  }
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:explore-updated', queueRefresh)
  window.addEventListener('xiuxian:player-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:explore-updated', queueRefresh)
  window.removeEventListener('xiuxian:player-updated', queueRefresh)
})
</script>

<template>
  <div class="view-container explore-view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <section class="explore-command-panel">
      <MaterialIntentStrip
        v-if="materialIntent"
        :origin-label="materialIntent.originLabel"
        :material-name="materialIntent.materialName"
        :description="materialIntent.source || (materialIntent.recipeName ? `用于 ${materialIntent.recipeName}` : '通过当前位置探索尝试补齐材料。')">
        <RouterLink class="btn btn-small btn-ghost" :to="materialWorldRoute">换地标</RouterLink>
        <RouterLink class="btn btn-small btn-ghost" :to="materialMarketRoute">去坊市</RouterLink>
        <RouterLink class="btn btn-small btn-primary" :to="materialDispatchRoute">派遣</RouterLink>
      </MaterialIntentStrip>

      <ModuleFlowPanel
        eyebrow="地标事件"
        :title="exploreCommandTitle"
        :description="exploreCommandDescription"
        :chips="exploreFlowChips"
        :states="exploreFlowStates"
        :flows="exploreFlowSteps"
        :primary-action="exploreCommandActionText"
        :disabled="exploreCommandDisabled"
        @primary="handleExploreCommand"
        @flow="applyExploreFlow">
        <template #actions>
        <MainlineQuickLinks
          small
          :primary-route="exploreResultActionRoute || '/explore'"
          :routes="[exploreResultActionRoute || '', '/world', '/battle', '/inventory', '/professions']"
          :labels="{ '/world': '换地标', '/inventory': '整理收获' }" />
        <button
          class="btn btn-ghost"
          type="button"
          :disabled="chainLoading || inCultivation"
          :title="inCultivation ? '闭关中不能触发事件链' : ''"
          @click="startChain">
          {{ chainLoading ? '追踪中' : activeChain ? '另寻线索' : '追踪线索' }}
        </button>
        <button class="btn btn-ghost"
                :disabled="buyingIntel || inCultivation || selectedRegionHasIntel || !selectedRegion"
                @click="buyIntel">
          {{ selectedRegionHasIntel ? '已有情报' : buyingIntel ? '打听中' : '打听情报(18灵石)' }}
        </button>
        </template>
      </ModuleFlowPanel>
    </section>

    <div class="explore-layout">
      <main class="explore-main-panel">
        <div class="scroll-area text-flow explore-main-scroll">
          <div class="explore-action-stack">
            <!-- 当前事件选项 -->
            <div v-if="event" class="explore-event-panel">
              <div class="explore-event-panel__head">
                <div>
                  <span class="text-label">当前事件</span>
                  <h3>{{ event.name }}</h3>
                </div>
                <span v-if="event.tileId" class="tag">{{ event.terrainName || '未知地形' }}</span>
              </div>
              <div v-if="event.tileId" class="explore-event-tags">
                <span v-if="event.tileRiskLevel !== null" class="text-label">地块风险 {{ event.tileRiskLevel }}</span>
                <span v-if="event.tileSpiritDensity !== null" class="text-label">灵气 {{ event.tileSpiritDensity }}</span>
                <span v-if="event.tileSpecialLocationName" class="text-label">{{ event.tileSpecialLocationName }}</span>
              </div>
              <div v-if="event.supplies.length" class="flex-row gap-2 flex-wrap" style="font-size: 12px;">
                <span v-for="supply in event.supplies" :key="supply.code" class="tag tag-primary">{{ supply.name }} · {{ supply.effectText }}</span>
              </div>
              <p class="text-value explore-event-description">{{ event.description }}</p>
              <p v-if="revealing" class="text-label">灵识正在回拢，结果即将揭晓...</p>

              <div class="explore-choice-list">
                <ListItem v-for="choice in event.choices" :key="choice.code"
                          clickable show-arrow
                          :disabled="loading || inCultivation"
                          @click="choose(choice.code)">
                  <div class="flex-col gap-1">
                    <span class="text-value">{{ choice.label }} <span class="tag" style="margin-left: 8px;">{{ riskLabel(choice.risk) }} {{ choice.risk }}%</span></span>
                    <span class="text-label" style="font-size: 12px;">可能获得：{{ rewardPreview(choice).join(', ') }} <template v-if="choice.costSpiritStone">| 需消耗 {{ choice.costSpiritStone }} 灵石</template></span>
                  </div>
                </ListItem>
              </div>
            </div>

            <!-- 最近探索结果展示 -->
            <ResultFlowCard
              v-if="resultCard"
              class="explore-result-card"
              :card="resultCard"
              :tone="lastResult?.success === false ? 'danger' : 'default'"
              compact />

            <div v-else-if="lastResult" class="explore-result-card">
              <div class="flex-row items-center gap-2">
                <span class="tag" :class="lastResult.success ? 'tag-success' : 'tag-danger'">
                  {{ lastResult.success ? '探索有成' : '探索受阻' }} · {{ lastResult.eventName }}
                </span>
                <span class="text-label">决断：{{ lastResult.choiceLabel }}</span>
              </div>

              <div v-if="narrative.length" class="flex-col gap-1">
                <span v-for="(line, idx) in narrative" :key="idx" class="text-value">{{ line }}</span>
              </div>
              <div v-if="rewardMessages.length" class="flex-col gap-1" style="color: var(--color-warning);">
                <span v-for="(msg, idx) in rewardMessages" :key="idx">{{ msg }}</span>
              </div>
            </div>

            <CompactLog class="explore-log-inline" title="游历日志" :messages="messages" empty-text="暂无游历记录。" :limit="1" />
          </div>

          <section class="event-chain-panel">
            <header class="event-chain-panel__head">
              <div>
                <span class="text-label">{{ currentLocationTitle }} · 连续线索</span>
                <strong>{{ activeChain?.chainName || '暂无进行中的事件链' }}</strong>
              </div>
              <span class="tag">{{ activeChain ? `${activeChain.currentStep}/${activeChain.maxSteps}` : '可选' }}</span>
            </header>

            <div class="event-chain-panel__inner">
              <button
                class="btn btn-small btn-ghost"
                type="button"
                :disabled="chainLoading || inCultivation"
                :title="inCultivation ? '闭关中不能触发事件链' : ''"
                @click="startChain">
                {{ chainLoading ? '追踪中' : activeChain ? '另寻线索' : '追踪线索' }}
              </button>

              <template v-if="activeChain">
                <div class="event-chain-progress" aria-label="事件链进度">
                  <span :style="{ width: `${chainProgress}%` }" />
                </div>
                <div class="event-chain-panel__body">
                  <div class="flex-col gap-1">
                    <span class="text-value">{{ activeChain.title }}</span>
                    <span class="text-label">{{ activeChain.content }}</span>
                  </div>
                  <div class="event-chain-meta">
                    <span class="tag">{{ activeChain.currentStep }} / {{ activeChain.maxSteps }}</span>
                    <span v-for="system in activeChain.linkedSystems.slice(0, 3)" :key="system" class="tag tag-primary">{{ system }}</span>
                    <span v-for="clue in activeChain.discoveredClues.slice(-2)" :key="clue" class="text-label">{{ clue }}</span>
                  </div>
                </div>
                <div class="event-chain-choices">
                  <button
                    v-for="choice in activeChain.choices"
                    :key="choice.code"
                    class="event-chain-choice"
                    type="button"
                    :disabled="Boolean(chainChoiceCode) || inCultivation"
                    @click="chooseChain(choice)">
                    <span>
                      <strong>{{ choice.label }}</strong>
                      <small>{{ chainEffectLabel(choice.effect) }} · {{ riskLabel(choice.risk) }} {{ choice.risk }}%</small>
                    </span>
                    <small>{{ chainChoiceCode === choice.code ? '推进中' : chainRewardPreview(choice) }}</small>
                  </button>
                </div>
              </template>
              <span v-else class="text-label">当前地标若有连续线索，可从这里开启多步事件；也可回世界地图更换地标。</span>
            </div>
          </section>
        </div>
      </main>

      <aside class="explore-side-panel">
        <section class="explore-side-tools">
          <section class="intel-panel">
            <header class="intel-panel__head">
              <span class="text-label">探索补给</span>
              <span class="tag">最多 1 件</span>
            </header>
            <button
              class="intel-item"
              type="button"
              :disabled="!canCarryClaritySupply || inCultivation"
              :class="{ selected: selectedSupplyCodes.includes('CLEAR_TOXIN_PILL') }"
              :title="claritySupply ? '开始探索时消耗 1 枚，当前事件风险 -8%' : '背包暂无清灵丹，可在副业炼制或坊市求购'"
              @click="toggleSupply('CLEAR_TOXIN_PILL')">
              <span>
                <strong>清灵丹</strong>
                <small>瘴雾与心神干扰风险 -8%</small>
              </span>
              <small>x{{ claritySupply?.quantity || 0 }}</small>
            </button>
            <div class="flex-row gap-2">
              <RouterLink class="btn btn-small btn-ghost" to="/professions">炼制</RouterLink>
              <RouterLink class="btn btn-small btn-ghost" to="/market">求购</RouterLink>
            </div>
          </section>

          <section class="intel-panel">
            <header class="intel-panel__head">
              <span class="text-label">近期情报</span>
              <span class="tag">{{ intelRecords.length }}</span>
            </header>
            <div v-if="intelRecords.length" class="intel-list compact">
              <button
                v-for="intel in intelRecords.slice(0, 3)"
                :key="intel.id"
                class="intel-item"
                type="button"
                :disabled="!intel.routeTarget"
                @click="intel.routeTarget && router.push(intel.routeTarget)">
                <span>
                  <strong>{{ intel.title }}</strong>
                  <small>{{ intel.summary || intel.sourceName }}</small>
                </span>
                <small>{{ intel.intelTypeName }}</small>
              </button>
            </div>
            <span v-else class="text-label">侦查、搜索、事件链线索会沉淀在这里。</span>
          </section>

          <section class="region-picker-panel">
            <header class="intel-panel__head">
              <span class="text-label">事件池位置</span>
              <RouterLink class="btn btn-small btn-ghost" to="/world">去世界地图</RouterLink>
            </header>
            <p class="text-label region-picker-panel__hint">{{ selectedRegion ? `${selectedRegion.name} · 风险 ${selectedRegion.riskLevel}` : '默认跟随世界地图的当前地标。' }}</p>
          </section>
        </section>
      </aside>
    </div>
  </div>
</template>
