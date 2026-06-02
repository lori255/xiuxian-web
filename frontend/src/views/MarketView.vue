<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, type InventoryItem, type MarketBuyOrder, type MarketCatalogItem, type MarketListing, type MarketPriceSignal } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { addXiuxianEventListener, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatItemType, formatRarity } from '../utils/format'
import { readMaterialIntent } from '../utils/materialIntent'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import InfoRow from '../components/InfoRow.vue'
import CompactLog from '../components/CompactLog.vue'
import MaterialIntentStrip from '../components/MaterialIntentStrip.vue'
import SkeletonBlock from '../components/SkeletonBlock.vue'
import Tabs from '../components/Tabs.vue'

const playerStore = usePlayerStore()
const router = useRouter()
const route = useRoute()
const player = playerStore.player
const inventory = ref<InventoryItem[]>([])
const listings = ref<MarketListing[]>([])
const myListings = ref<MarketListing[]>([])
const buyOrders = ref<MarketBuyOrder[]>([])
const myBuyOrders = ref<MarketBuyOrder[]>([])
const catalog = ref<MarketCatalogItem[]>([])
const priceSignals = ref<MarketPriceSignal[]>([])
const selectedItemTemplateId = ref<number | null>(null)
const buyOrderItemTemplateId = ref<number | null>(null)
const quantity = ref(1)
const unitPrice = ref(20)
const buyOrderQuantity = ref(1)
const buyOrderUnitPrice = ref(20)
const buyOrderIntentType = ref('ALCHEMY')
const buyOrderIntentText = ref('炼丹缺药材')
const messages = ref<string[]>([])
const error = ref('')
const activeIntent = ref('ALL')
const activeMarketTab = ref('listings')
const showSellPanel = ref(false)
const showBuyOrderPanel = ref(false)
const pendingCancelListing = ref<MarketListing | null>(null)
const pendingCancelBuyOrder = ref<MarketBuyOrder | null>(null)
const loading = ref(true)
const actingListingId = ref<string | null>(null)
const actingBuyOrderId = ref<string | null>(null)
const creatingListing = ref(false)
const creatingBuyOrder = ref(false)
let refreshInFlight = false

const professionMaterialIntent = computed(() => readMaterialIntent(route.query))

const intentFilters = [
  { key: 'ALL', label: '全部', description: '不限制交易用途，快速浏览坊市全量机会。' },
  { key: 'SUPPLY', label: '补给', description: '优先处理探索、秘境和斗法会直接消耗的丹药。' },
  { key: 'ALCHEMY', label: '炼制', description: '围绕副业炼制材料和丹药缺口筛选。' },
  { key: 'BREAKTHROUGH', label: '破境', description: '只看有助于冲关、稀有材料和高阶丹药的交易。' },
  { key: 'SECT_BUILD', label: '宗门', description: '关注宗门建设和资源点经营相关材料。' }
]

const tradeableItems = computed(() => inventory.value.filter((item) => ['PILL', 'MATERIAL'].includes(item.itemType) && item.quantity > 0))
const selectedItem = computed(() => tradeableItems.value.find((item) => item.templateId === selectedItemTemplateId.value) || null)
const buyOrderItem = computed(() => catalog.value.find((item) => item.itemTemplateId === buyOrderItemTemplateId.value) || null)
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const allListedItems = computed(() => listings.value.filter((listing) => listing.status === 'LISTED'))
const allOpenBuyOrders = computed(() => buyOrders.value.filter((order) => order.status === 'OPEN'))
const listedItems = computed(() => allListedItems.value.filter((listing) => matchesIntent(listing) && matchesMaterialTarget(listing)))
const openBuyOrders = computed(() => allOpenBuyOrders.value.filter((order) => matchesIntent(order) && matchesMaterialTarget(order)))
const activeIntentFilter = computed(() => intentFilters.find((intent) => intent.key === activeIntent.value) || intentFilters[0])
const activeMarketCount = computed(() => listedItems.value.length + openBuyOrders.value.length)
const activeMyListings = computed(() => myListings.value.filter((listing) => listing.status === 'LISTED'))
const activeMyBuyOrders = computed(() => myBuyOrders.value.filter((order) => order.status === 'OPEN'))
const marketTabs = computed(() => [
  { key: 'listings', label: `现货 ${listedItems.value.length}` },
  { key: 'orders', label: `求购 ${openBuyOrders.value.length}` },
  { key: 'mine', label: `我的 ${activeMyListings.value.length + activeMyBuyOrders.value.length}` },
  { key: 'ledger', label: `账本 ${messages.value.length}` }
])
const estimatedUnitPrice = computed(() => selectedItem.value ? estimateUnitPrice(selectedItem.value) : 20)
const maxUnitPrice = computed(() => Math.max(50, estimatedUnitPrice.value * 5))
const buyOrderMaxUnitPrice = computed(() => buyOrderItem.value?.maxUnitPrice || 50)
const ownedByTemplateId = computed(() => new Map(inventory.value.map((item) => [item.templateId, item.quantity])))
const signalByTemplateId = computed(() => new Map(priceSignals.value.map((signal) => [signal.itemTemplateId, signal])))
const selectedPriceSignal = computed(() => selectedItemTemplateId.value ? signalByTemplateId.value.get(selectedItemTemplateId.value) || null : null)
const buyOrderPriceSignal = computed(() => buyOrderItemTemplateId.value ? signalByTemplateId.value.get(buyOrderItemTemplateId.value) || null : null)
const fulfillableBuyOrders = computed(() => allOpenBuyOrders.value.filter((order) => {
  if (order.buyerPlayerId === player.value?.id) return false
  return (ownedByTemplateId.value.get(order.itemTemplateId) || 0) >= order.quantity
}))
const hotPriceSignals = computed(() => priceSignals.value
  .filter((signal) => signal.minListingUnitPrice !== null || signal.maxBuyOrderUnitPrice !== null || signal.latestTradeUnitPrice !== null)
  .sort((left, right) => {
    const leftDemand = left.demandedQuantity - left.listedQuantity
    const rightDemand = right.demandedQuantity - right.listedQuantity
    if (rightDemand !== leftDemand) return rightDemand - leftDemand
    return (right.latestTradeUnitPrice || 0) - (left.latestTradeUnitPrice || 0)
  })
  .slice(0, 4))
const supplyListings = computed(() => allListedItems.value.filter((listing) => listing.itemType === 'PILL').length)
const gapListings = computed(() => allListedItems.value.filter((listing) => listing.itemType === 'PILL' || listing.itemType === 'MATERIAL').length)
const sellableStacks = computed(() => tradeableItems.value.length)

const primaryMarketAction = computed(() => {
  if (inCultivation.value) {
    return {
      label: '行动锁定',
      title: '闭关中不能交易',
      description: '坊市交易会改变库存和灵石，闭关时先回洞府出关再处理。',
      action: '回洞府',
      intent: activeIntent.value,
      command: 'route',
      route: '/'
    }
  }
  const materialIntent = professionMaterialIntent.value
  if (materialIntent) {
    return {
      label: materialIntent.originLabel,
      title: `补齐 ${materialIntent.materialName}`,
      description: materialIntent.recipeName ? `用于 ${materialIntent.recipeName}，优先查看挂单；没有挂单就发布求购。` : materialIntent.fallbackText,
      action: '按此求购',
      intent: materialIntent.intentType,
      command: 'buy-order',
      route: '/market'
    }
  }
  if (fulfillableBuyOrders.value.length > 0) {
    return {
      label: '卖出多余',
      title: `${fulfillableBuyOrders.value.length} 单求购可直接交付`,
      description: '战利品先对照坊市求购，能交付就直接换灵石，减少背包滞留。',
      action: '交付求购',
      intent: 'ALL',
      command: 'filter',
      route: '/market'
    }
  }
  if (sellableStacks.value > 0) {
    return {
      label: '库存变现',
      title: `${sellableStacks.value} 类物品可流转`,
      description: '没有现成求购时，把多余丹药和材料上架，灵石再回到破境、补给和炼制。',
      action: '摆摊出售',
      intent: 'ALL',
      command: 'sell',
      route: '/market'
    }
  }
  if (supplyListings.value > 0) {
    return {
      label: '补齐缺口',
      title: `${supplyListings.value} 单补给可采购`,
      description: '背包没有可处理物品时，先补齐探索、秘境和斗法会消耗的恢复补给。',
      action: '补给采购',
      intent: 'SUPPLY',
      command: 'filter',
      route: '/market'
    }
  }
  if (gapListings.value > 0) {
    return {
      label: '补齐缺口',
      title: `${gapListings.value} 单材料或丹药在售`,
      description: '查看现货补齐炼制、宗门或破境缺口，处理完再回到主线。',
      action: '看现货',
      intent: 'ALCHEMY',
      command: 'filter',
      route: '/market'
    }
  }
  return {
    label: '继续获取',
    title: '坊市暂无明确处理项',
    description: '先回世界、探索或战斗获取材料和丹药，再回坊市变现或补缺口。',
    action: '回世界',
    intent: 'ALL',
    command: 'route',
    route: '/world'
  }
})

const applyProfessionMaterialIntent = () => {
  const intent = professionMaterialIntent.value
  if (!intent) return
  activeIntent.value = intent.intentType
  buyOrderIntentType.value = intent.intentType
  buyOrderQuantity.value = intent.quantity
  buyOrderIntentText.value = intent.recipeName ? `补齐 ${intent.recipeName} 所需 ${intent.materialName}` : `${intent.fallbackText}：${intent.materialName}`
  const targetItem = catalog.value.find((item) => item.code === intent.material || item.name === intent.materialName)
  if (targetItem) {
    buyOrderItemTemplateId.value = targetItem.itemTemplateId
    buyOrderUnitPrice.value = targetItem.estimateUnitPrice
  }
}

const normalizeBuyOrderIntent = (intentType: string) => {
  if (['ALCHEMY', 'SECT_BUILD', 'BREAKTHROUGH', 'SPECULATION', 'GENERAL'].includes(intentType)) return intentType
  if (intentType === 'SUPPLY') return 'BREAKTHROUGH'
  return 'ALCHEMY'
}

const openBuyOrderPanel = (intentType = activeIntent.value, intentText = '补齐当前修行缺口') => {
  if (professionMaterialIntent.value) {
    applyProfessionMaterialIntent()
  } else {
    buyOrderIntentType.value = normalizeBuyOrderIntent(intentType)
    buyOrderIntentText.value = intentText
  }
  showBuyOrderPanel.value = true
}

const clearMaterialIntent = async () => {
  await router.replace({ path: '/market' })
}

const handlePrimaryMarketAction = async () => {
  const command = primaryMarketAction.value
  activeIntent.value = command.intent
  if (command.command === 'buy-order') {
    openBuyOrderPanel(command.intent, command.title)
    return
  }
  if (command.command === 'sell') {
    showSellPanel.value = true
    return
  }
  if (command.command === 'filter') return
  await router.push(command.route)
}

const createDisabledReason = computed(() => {
  if (loading.value) return '坊市加载中'
  if (creatingListing.value) return '上架中'
  if (inCultivation.value) return '闭关中不能交易'
  if (!selectedItem.value) return '请选择物品'
  if (quantity.value < 1 || quantity.value > selectedItem.value.quantity) return '数量超出背包库存'
  if (unitPrice.value < 1) return '单价必须大于 0'
  if (unitPrice.value > maxUnitPrice.value) return `超过熔断价 ${maxUnitPrice.value}`
  return ''
})

const createBuyOrderDisabledReason = computed(() => {
  if (loading.value) return '坊市加载中'
  if (creatingBuyOrder.value) return '发布中'
  if (inCultivation.value) return '闭关中不能求购'
  if (!buyOrderItem.value) return '请选择求购物品'
  if (buyOrderQuantity.value < 1) return '数量必须大于 0'
  if (buyOrderUnitPrice.value < 1) return '单价必须大于 0'
  if (buyOrderUnitPrice.value > buyOrderMaxUnitPrice.value) return `超过熔断价 ${buyOrderMaxUnitPrice.value}`
  if ((player.value?.spiritStone || 0) < buyOrderQuantity.value * buyOrderUnitPrice.value) return '灵石不足'
  return ''
})

const buyDisabledReason = (listing: MarketListing) => {
  if (actingListingId.value === listing.id) return '交易中'
  if (inCultivation.value) return '闭关中不能交易'
  if (listing.sellerPlayerId === player.value?.id) return '不能购买自己上架的物品'
  if ((player.value?.spiritStone || 0) < listing.totalPrice) return '灵石不足'
  return ''
}

const matchesIntent = (item: MarketListing | MarketBuyOrder) => {
  if (activeIntent.value === 'ALL') return true
  if (activeIntent.value === 'SUPPLY') return item.itemType === 'PILL'
  if ('intentType' in item) return item.intentType === activeIntent.value
  const signal = signalFor(item.itemTemplateId)
  if (activeIntent.value === 'ALCHEMY') return item.itemType === 'MATERIAL' || item.itemType === 'PILL'
  if (activeIntent.value === 'BREAKTHROUGH') return item.rarity !== 'COMMON' || signal?.signalText.includes('破境')
  if (activeIntent.value === 'SECT_BUILD') return signal?.signalText.includes('宗门') || item.itemType === 'MATERIAL'
  return true
}

const matchesMaterialTarget = (item: Pick<MarketListing | MarketBuyOrder, 'code' | 'name'>) => {
  const intent = professionMaterialIntent.value
  if (!intent) return true
  const codeMatched = Boolean(intent.material && item.code === intent.material)
  const nameMatched = Boolean(intent.materialName && (item.name === intent.materialName || item.name.includes(intent.materialName)))
  return codeMatched || nameMatched
}

const fulfillDisabledReason = (order: MarketBuyOrder) => {
  if (actingBuyOrderId.value === order.id) return '交付中'
  if (inCultivation.value) return '闭关中不能交付'
  if (order.buyerPlayerId === player.value?.id) return '不能完成自己的求购'
  const owned = ownedByTemplateId.value.get(order.itemTemplateId) || 0
  if (owned < order.quantity) return `库存不足 ${owned}/${order.quantity}`
  return ''
}

const cancelDisabledReason = (listing: MarketListing) => {
  if (actingListingId.value === listing.id) return '下架中'
  if (inCultivation.value) return '闭关中不能下架'
  return ''
}

const cancelBuyOrderDisabledReason = (order: MarketBuyOrder) => {
  if (actingBuyOrderId.value === order.id) return '撤销中'
  if (inCultivation.value) return '闭关中不能撤销'
  return ''
}

const rarityLabel = (rarity: string) => formatRarity(rarity)

const estimateUnitPrice = (item: InventoryItem) => {
  const base = item.itemType === 'PILL' ? 35 : 18
  const rarity = item.rarity === 'UNCOMMON' ? 2 : item.rarity === 'RARE' ? 4 : item.rarity === 'EPIC' ? 8 : item.rarity === 'LEGENDARY' ? 16 : 1
  const realm = item.realmRequired === 'FOUNDATION' ? 2 : item.realmRequired === 'GOLDEN_CORE' ? 3 : item.realmRequired === 'NASCHANT_SOUL' ? 4 : 1
  return base * rarity * realm
}

const intentLabel = (value: string) => {
  const labels: Record<string, string> = {
    ALCHEMY: '炼丹缺口',
    SECT_BUILD: '宗门建设',
    BREAKTHROUGH: '破境准备',
    SPECULATION: '行情投机',
    GENERAL: '普通求购'
  }
  return labels[value] || labels.GENERAL
}

const priceText = (value: number | null | undefined) => value ? `${value}` : '-'
const spiritStoneText = (value: number | null | undefined) => value ? `${value} 灵石` : '暂无'

const signalFor = (itemTemplateId: number) => signalByTemplateId.value.get(itemTemplateId) || null

const priceSignalLine = (itemTemplateId: number) => {
  const signal = signalFor(itemTemplateId)
  if (!signal) return '行情读取中'
  return `卖 ${priceText(signal.minListingUnitPrice)} · 求 ${priceText(signal.maxBuyOrderUnitPrice)} · 成 ${priceText(signal.latestTradeUnitPrice)}`
}

const signalBadge = (itemTemplateId: number) => signalFor(itemTemplateId)?.signalText || '参考估值'

const marketSignalBadge = (signal: MarketPriceSignal) => {
  if (signal.signalText !== '参考估值') return signal.signalText
  if (signal.minListingUnitPrice !== null && signal.maxBuyOrderUnitPrice !== null) return '供需并存'
  if (signal.minListingUnitPrice !== null) return '仅有在售'
  if (signal.maxBuyOrderUnitPrice !== null) return '仅有求购'
  return '参考估值'
}

const load = async () => {
  error.value = ''
  loading.value = true
  try {
    const [profile, bag, market, mine, orders, myOrders, itemCatalog, signals] = await Promise.all([
      playerStore.refreshPlayer(),
      api.inventory(),
      api.marketListings(),
      api.myMarketListings(),
      api.marketBuyOrders(),
      api.myMarketBuyOrders(),
      api.marketCatalog(),
      api.marketPriceSignals()
    ])
    playerStore.setPlayer(profile)
    inventory.value = bag
    listings.value = market
    myListings.value = mine
    buyOrders.value = orders
    myBuyOrders.value = myOrders
    catalog.value = itemCatalog
    priceSignals.value = signals
    if (!selectedItemTemplateId.value && tradeableItems.value.length > 0) {
      selectedItemTemplateId.value = tradeableItems.value[0].templateId
      unitPrice.value = estimateUnitPrice(tradeableItems.value[0])
    }
    if (!buyOrderItemTemplateId.value && itemCatalog.length > 0) {
      buyOrderItemTemplateId.value = itemCatalog[0].itemTemplateId
      buyOrderUnitPrice.value = itemCatalog[0].estimateUnitPrice
    }
    applyProfessionMaterialIntent()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '坊市加载失败'
  } finally {
    loading.value = false
  }
}

const refreshMarket = async () => {
  if (refreshInFlight) return
  refreshInFlight = true
  try {
    const [market, mine, orders, myOrders, signals] = await Promise.all([
      api.marketListings(),
      api.myMarketListings(),
      api.marketBuyOrders(),
      api.myMarketBuyOrders(),
      api.marketPriceSignals()
    ])
    listings.value = market
    myListings.value = mine
    buyOrders.value = orders
    myBuyOrders.value = myOrders
    priceSignals.value = signals
  } finally {
    refreshInFlight = false
  }
}

const createListing = async () => {
  if (!selectedItem.value) return
  creatingListing.value = true
  try {
    const result = await api.createMarketListing(selectedItem.value.templateId, quantity.value, unitPrice.value)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    await refreshMarket()
    showSellPanel.value = false
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '上架失败')
  } finally {
    creatingListing.value = false
  }
}

const createBuyOrder = async () => {
  if (!buyOrderItem.value) return
  creatingBuyOrder.value = true
  try {
    const result = await api.createMarketBuyOrder(buyOrderItem.value.itemTemplateId, buyOrderQuantity.value, buyOrderUnitPrice.value, buyOrderIntentType.value, buyOrderIntentText.value)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    await refreshMarket()
    showBuyOrderPanel.value = false
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '求购发布失败')
  } finally {
    creatingBuyOrder.value = false
  }
}

const buyListing = async (listing: MarketListing) => {
  actingListingId.value = listing.id
  try {
    const result = await api.buyMarketListing(listing.id)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    await refreshMarket()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '购买失败')
    await refreshMarket()
  } finally {
    actingListingId.value = null
  }
}

const fulfillBuyOrder = async (order: MarketBuyOrder) => {
  actingBuyOrderId.value = order.id
  try {
    const result = await api.fulfillMarketBuyOrder(order.id)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    await refreshMarket()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '交付求购失败')
    await refreshMarket()
  } finally {
    actingBuyOrderId.value = null
  }
}

const cancelListing = async (listing: MarketListing) => {
  actingListingId.value = listing.id
  try {
    const result = await api.cancelMarketListing(listing.id)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    pendingCancelListing.value = null
    await refreshMarket()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '下架失败')
    await refreshMarket()
  } finally {
    actingListingId.value = null
  }
}

const cancelBuyOrder = async (order: MarketBuyOrder) => {
  actingBuyOrderId.value = order.id
  try {
    const result = await api.cancelMarketBuyOrder(order.id)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    pendingCancelBuyOrder.value = null
    await refreshMarket()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '撤销求购失败')
    await refreshMarket()
  } finally {
    actingBuyOrderId.value = null
  }
}

const syncBuyOrderPrice = () => {
  if (buyOrderItem.value) {
    buyOrderUnitPrice.value = buyOrderItem.value.estimateUnitPrice
  }
}

const handleMarketUpdated = () => {
  void refreshMarket()
}

onMounted(() => {
  load()
  addXiuxianEventListener(xiuxianEvents.marketUpdated, handleMarketUpdated)
})

onUnmounted(() => {
  removeXiuxianEventListener(xiuxianEvents.marketUpdated, handleMarketUpdated)
})
</script>

<template>
  <SplitLayout :error="error">
    <template #aside>
      <div class="flex-row items-center justify-between">
        <h2>仙城坊市</h2>
      </div>
      <hr />

      <div v-if="player" class="flex-col gap-2">
        <InfoRow label="身家灵石" :value="player.spiritStone" value-color="var(--color-warning)" />
        <InfoRow label="可交易物品" :value="`${tradeableItems.length} 种`" />
        <InfoRow label="我的求购" :value="`${activeMyBuyOrders.length} 单`" />
      </div>

      <h3 class="text-label">行情信号</h3>
      <div class="scroll-area flex-col gap-2 scroll-sm">
        <div class="market-signal-card" v-for="signal in hotPriceSignals" :key="signal.itemTemplateId">
          <div class="market-signal-card__header">
            <strong>{{ signal.name }}</strong>
            <span class="tag tag-primary">{{ marketSignalBadge(signal) }}</span>
          </div>
          <div class="market-signal-grid">
            <span class="text-label">最低在售</span>
            <span class="text-label">最高求购</span>
            <span class="text-label">近期成交</span>
            <strong>{{ spiritStoneText(signal.minListingUnitPrice) }}</strong>
            <strong>{{ spiritStoneText(signal.maxBuyOrderUnitPrice) }}</strong>
            <strong>{{ spiritStoneText(signal.latestTradeUnitPrice) }}</strong>
          </div>
          <div class="market-signal-grid market-signal-grid--meta">
            <span class="text-label">在售数量</span>
            <span class="text-label">求购数量</span>
            <span class="text-label">系统估值</span>
            <span>{{ signal.listedQuantity }}</span>
            <span>{{ signal.demandedQuantity }}</span>
            <span>{{ spiritStoneText(signal.estimateUnitPrice) }}</span>
          </div>
        </div>
        <div v-if="!loading && hotPriceSignals.length === 0" class="state-panel state-panel--tiny">
          <strong>暂无活跃行情</strong>
          <span>成交或挂单后会形成价格信号。</span>
        </div>
      </div>

      <section class="market-side-details">
        <div class="market-side-details__head">
          <strong>我的托管</strong>
          <span class="tag">{{ activeMyListings.length + activeMyBuyOrders.length }}</span>
        </div>
        <div class="market-signal-grid market-signal-grid--meta">
          <span class="text-label">摊位</span>
          <span class="text-label">求购</span>
          <span class="text-label">账本</span>
          <span>{{ activeMyListings.length }}</span>
          <span>{{ activeMyBuyOrders.length }}</span>
          <span>{{ messages.length }}</span>
        </div>
      </section>
    </template>

    <template #default>
      <section class="market-flow-panel">
        <MaterialIntentStrip
          v-if="professionMaterialIntent"
          :origin-label="professionMaterialIntent.originLabel"
          :material-name="professionMaterialIntent.materialName"
          :description="professionMaterialIntent.recipeName ? `用于 ${professionMaterialIntent.recipeName}` : professionMaterialIntent.fallbackText">
            <button class="btn btn-small btn-primary" :disabled="loading || inCultivation" @click="openBuyOrderPanel(professionMaterialIntent.intentType, professionMaterialIntent.materialName)">按此求购</button>
            <button class="btn btn-small btn-ghost" type="button" @click="clearMaterialIntent">看全部</button>
        </MaterialIntentStrip>

        <div class="market-command-bar">
          <div>
            <span class="text-label">坊市处理</span>
            <strong>{{ primaryMarketAction.title }}</strong>
            <small>{{ primaryMarketAction.description }}</small>
          </div>
          <div class="market-command-bar__actions">
            <button class="btn btn-primary" type="button" :disabled="loading" @click="handlePrimaryMarketAction">{{ primaryMarketAction.action }}</button>
            <button class="btn btn-ghost" type="button" :disabled="loading || inCultivation" @click="openBuyOrderPanel('ALCHEMY', '补齐炼制或破境缺口')">发布求购</button>
            <button class="btn btn-ghost" type="button" :disabled="loading || inCultivation || tradeableItems.length === 0" @click="showSellPanel = true">摆摊出售</button>
          </div>
        </div>
      </section>

      <div class="market-board-control market-board-control--single">
        <div>
          <span class="text-label">坊市筛选</span>
          <strong>{{ activeIntentFilter.label }} · 现货 {{ listedItems.length }} · 求购 {{ openBuyOrders.length }} · 共 {{ activeMarketCount }} 单</strong>
          <small>{{ activeIntentFilter.description }}</small>
        </div>
        <label class="market-mode-select">
          <span class="text-label">用途</span>
          <select v-model="activeIntent" aria-label="切换交易用途">
            <option v-for="filter in intentFilters" :key="filter.key" :value="filter.key">{{ filter.label }}</option>
          </select>
        </label>
      </div>
      <hr />

      <div class="market-section-stack">
        <div v-if="loading" class="loading-skeleton" aria-busy="true" aria-label="坊市数据加载中">
          <SkeletonBlock height="28px" width="34%" />
          <div class="loading-skeleton__grid" style="--skeleton-columns: 3">
            <SkeletonBlock height="92px" />
            <SkeletonBlock height="92px" />
            <SkeletonBlock height="92px" />
          </div>
          <SkeletonBlock height="156px" />
        </div>

        <template v-else>
          <div class="market-tabs-bar">
            <Tabs v-model="activeMarketTab" :tabs="marketTabs" :border="false" />
          </div>

          <section v-if="activeMarketTab === 'listings'" class="market-board-section">
            <div class="compact-panel__head">
              <div>
                <h2>在售现货</h2>
                <span class="text-label">{{ listedItems.length }} 单可采购 · 按用途筛选后保留现货列表</span>
              </div>
            </div>
            <div class="scroll-area item-list market-board-list">
              <div class="item-row" v-for="listing in listedItems" :key="listing.id">
                <div class="item-row__main">
                  <div class="item-row__title">
                    <strong>{{ listing.name }} x{{ listing.quantity }}</strong>
                    <span class="tag tag-primary" v-if="signalBadge(listing.itemTemplateId)">{{ signalBadge(listing.itemTemplateId) }}</span>
                  </div>
                  <small class="text-label">{{ formatItemType(listing.itemType) }} · {{ rarityLabel(listing.rarity) }} · 卖家 {{ listing.sellerName }}</small>
                </div>

                <div class="price-column">
                  <strong class="text-warning">{{ listing.totalPrice }} 灵石</strong>
                  <small class="text-label">单价 {{ listing.unitPrice }}</small>
                </div>

                <div class="market-item-actions">
                  <button class="btn-link" :disabled="Boolean(buyDisabledReason(listing))" :title="buyDisabledReason(listing)" @click="buyListing(listing)">
                    {{ actingListingId === listing.id ? '交易中' : '[购买]' }}
                  </button>
                </div>
              </div>

              <div v-if="listedItems.length === 0" class="state-panel">
                <strong>{{ professionMaterialIntent ? `暂无 ${professionMaterialIntent.materialName} 挂单` : '暂无在售现货' }}</strong>
                <span>{{ professionMaterialIntent ? '可发布求购，或去世界、派遣补材料。' : '暂无人在售卖物品。可摆摊出售自己的丹药或材料。' }}</span>
              </div>
            </div>
          </section>

          <section v-else-if="activeMarketTab === 'orders'" class="market-board-section">
            <div class="compact-panel__head">
              <div>
                <h2>求购委托</h2>
                <span class="text-label">{{ openBuyOrders.length }} 单可交付 · 背包有货时直接换灵石</span>
              </div>
            </div>
            <div class="scroll-area item-list market-board-list">
              <div class="item-row" v-for="order in openBuyOrders" :key="order.id">
                <div class="item-row__main">
                  <div class="item-row__title">
                    <strong>{{ order.name }} x{{ order.quantity }}</strong>
                    <span class="tag tag-primary" v-if="intentLabel(order.intentType)">{{ intentLabel(order.intentType) }}</span>
                  </div>
                  <small class="text-label">{{ formatItemType(order.itemType) }} · 买家 {{ order.buyerName }} · {{ order.intentText }}</small>
                </div>

                <div class="price-column">
                  <strong class="text-warning">{{ order.totalPrice }} 灵石</strong>
                  <small class="text-label">单价 {{ order.unitPrice }}</small>
                </div>

                <div class="market-item-actions">
                  <button class="btn-link" :disabled="Boolean(fulfillDisabledReason(order))" :title="fulfillDisabledReason(order)" @click="fulfillBuyOrder(order)">
                    {{ actingBuyOrderId === order.id ? '交付中' : '[交付]' }}
                  </button>
                </div>
              </div>

              <div v-if="openBuyOrders.length === 0" class="state-panel">
                <strong>{{ professionMaterialIntent ? `暂无 ${professionMaterialIntent.materialName} 求购` : '暂无求购委托' }}</strong>
                <span>{{ professionMaterialIntent ? '还没有其他修士求购此材料，可先发布自己的求购单。' : '可发布炼丹、宗门建设或破境材料需求。' }}</span>
              </div>
            </div>
          </section>

          <section v-else-if="activeMarketTab === 'mine'" class="market-owned-grid">
            <div class="market-board-section">
              <div class="compact-panel__head">
                <div>
                  <h2>我的摊位</h2>
                  <span class="text-label">{{ activeMyListings.length }} 单上架中</span>
                </div>
              </div>
              <div class="market-owned-list">
                <div v-for="listing in activeMyListings" :key="listing.id" class="text-row">
                  <div class="flex-col gap-1">
                    <strong>{{ listing.name }} x{{ listing.quantity }}</strong>
                    <span class="text-label">总价 {{ listing.totalPrice }} · {{ priceSignalLine(listing.itemTemplateId) }}</span>
                  </div>
                  <button class="btn-link link-danger" :disabled="Boolean(cancelDisabledReason(listing))" :title="cancelDisabledReason(listing)" @click="pendingCancelListing = listing">
                    {{ actingListingId === listing.id ? '处理中' : '[下架]' }}
                  </button>
                </div>
                <div v-if="activeMyListings.length === 0" class="state-panel state-panel--short">
                  <strong>当前没有上架商品</strong>
                  <span>可上架丹药或材料。</span>
                </div>
              </div>
            </div>

            <div class="market-board-section">
              <div class="compact-panel__head">
                <div>
                  <h2>我的求购</h2>
                  <span class="text-label">{{ activeMyBuyOrders.length }} 单托管中</span>
                </div>
              </div>
              <div class="market-owned-list">
                <div v-for="order in activeMyBuyOrders" :key="order.id" class="text-row">
                  <div class="flex-col gap-1">
                    <strong>{{ order.name }} x{{ order.quantity }}</strong>
                    <span class="text-label">托管 {{ order.escrowAmount }} · {{ priceSignalLine(order.itemTemplateId) }}</span>
                  </div>
                  <button class="btn-link link-danger" :disabled="Boolean(cancelBuyOrderDisabledReason(order))" :title="cancelBuyOrderDisabledReason(order)" @click="pendingCancelBuyOrder = order">
                    {{ actingBuyOrderId === order.id ? '处理中' : '[撤销]' }}
                  </button>
                </div>
                <div v-if="activeMyBuyOrders.length === 0" class="state-panel state-panel--short">
                  <strong>当前没有求购</strong>
                  <span>可发布材料、丹药或破境补给需求。</span>
                </div>
              </div>
            </div>
          </section>

          <section v-else-if="activeMarketTab === 'ledger'" class="market-board-section">
            <div class="compact-panel__head">
              <div>
                <h2>交易账本</h2>
                <span class="text-label">{{ messages.length ? `最近 ${messages.length} 条记录` : '本次会话暂无交易记录' }}</span>
              </div>
            </div>
            <CompactLog title="交易账本" :messages="messages" empty-text="暂无交易记录。" :limit="8" open />
          </section>
        </template>
      </div>
    </template>
  </SplitLayout>

  <Modal v-if="showSellPanel" :show="true" @update:show="showSellPanel = false" title="寄售物品">
    <span class="text-label">超过熔断价将无法上架，交易成功扣除因果税。</span>
    <hr />

    <div class="flex-col gap-3">
      <label class="flex-col gap-1">
        <span class="text-label">选择物品</span>
        <select v-model.number="selectedItemTemplateId" class="form-control">
          <option v-for="item in tradeableItems" :key="item.templateId" :value="item.templateId">
            {{ item.name }} (库存: {{ item.quantity }})
          </option>
        </select>
      </label>

      <div class="flex-row gap-4">
        <label class="flex-col gap-1 flex-1">
          <span class="text-label">数量</span>
          <input v-model.number="quantity" class="form-control" type="number" min="1" :max="selectedItem?.quantity || 1" />
        </label>
        <label class="flex-col gap-1 flex-1">
          <span class="text-label">单价</span>
          <input v-model.number="unitPrice" class="form-control" type="number" min="1" :max="maxUnitPrice" />
        </label>
      </div>

      <div class="metric-strip">
        <div class="flex-col gap-1">
          <span class="text-label">系统估值</span>
          <span class="text-value">{{ estimatedUnitPrice }}</span>
        </div>
        <div class="flex-col gap-1">
          <span class="text-label">熔断上限</span>
          <span class="text-value">{{ maxUnitPrice }}</span>
        </div>
        <div class="flex-col gap-1">
          <span class="text-label">预计总价</span>
          <span class="text-value text-warning">{{ Math.max(1, quantity) * Math.max(1, unitPrice) }}</span>
        </div>
        <div class="flex-col gap-1">
          <span class="text-label">最低卖价</span>
          <span class="text-value">{{ priceText(selectedPriceSignal?.minListingUnitPrice) }}</span>
        </div>
        <div class="flex-col gap-1">
          <span class="text-label">最高求购</span>
          <span class="text-value">{{ priceText(selectedPriceSignal?.maxBuyOrderUnitPrice) }}</span>
        </div>
      </div>
    </div>

    <template #footer>
      <button class="btn btn-ghost" @click="showSellPanel = false">取消</button>
      <button class="btn btn-primary" :disabled="Boolean(createDisabledReason)" :title="createDisabledReason" @click="createListing">
        {{ creatingListing ? '上架中' : '确认上架' }}
      </button>
    </template>
  </Modal>

  <Modal v-if="showBuyOrderPanel" :show="true" @update:show="showBuyOrderPanel = false" title="发布求购">
    <span class="text-label">发布后会立即托管灵石，其他玩家交付物品时结算税费。</span>
    <hr />

    <div class="flex-col gap-3">
      <label class="flex-col gap-1">
        <span class="text-label">求购物品</span>
        <select v-model.number="buyOrderItemTemplateId" class="form-control" @change="syncBuyOrderPrice">
          <option v-for="item in catalog" :key="item.itemTemplateId" :value="item.itemTemplateId">
            {{ item.name }} · {{ formatItemType(item.itemType) }} · 估值 {{ item.estimateUnitPrice }}
          </option>
        </select>
      </label>

      <div class="flex-row gap-4">
        <label class="flex-col gap-1 flex-1">
          <span class="text-label">数量</span>
          <input v-model.number="buyOrderQuantity" class="form-control" type="number" min="1" />
        </label>
        <label class="flex-col gap-1 flex-1">
          <span class="text-label">单价</span>
          <input v-model.number="buyOrderUnitPrice" class="form-control" type="number" min="1" :max="buyOrderMaxUnitPrice" />
        </label>
      </div>

      <div class="flex-row gap-4">
        <label class="flex-col gap-1 flex-1">
          <span class="text-label">意图</span>
          <select v-model="buyOrderIntentType" class="form-control">
            <option value="ALCHEMY">炼丹缺口</option>
            <option value="SECT_BUILD">宗门建设</option>
            <option value="BREAKTHROUGH">破境准备</option>
            <option value="SPECULATION">行情投机</option>
            <option value="GENERAL">普通求购</option>
          </select>
        </label>
        <label class="flex-col gap-1 flex-15">
          <span class="text-label">备注</span>
          <input v-model="buyOrderIntentText" class="form-control" maxlength="128" />
        </label>
      </div>

      <div class="metric-strip">
        <div class="flex-col gap-1">
          <span class="text-label">系统估值</span>
          <span class="text-value">{{ buyOrderItem?.estimateUnitPrice || '-' }}</span>
        </div>
        <div class="flex-col gap-1">
          <span class="text-label">熔断上限</span>
          <span class="text-value">{{ buyOrderMaxUnitPrice }}</span>
        </div>
        <div class="flex-col gap-1">
          <span class="text-label">托管灵石</span>
          <span class="text-value text-warning">{{ Math.max(1, buyOrderQuantity) * Math.max(1, buyOrderUnitPrice) }}</span>
        </div>
        <div class="flex-col gap-1">
          <span class="text-label">最低卖价</span>
          <span class="text-value">{{ priceText(buyOrderPriceSignal?.minListingUnitPrice) }}</span>
        </div>
        <div class="flex-col gap-1">
          <span class="text-label">最近成交</span>
          <span class="text-value">{{ priceText(buyOrderPriceSignal?.latestTradeUnitPrice) }}</span>
        </div>
      </div>
    </div>

    <template #footer>
      <button class="btn btn-ghost" @click="showBuyOrderPanel = false">取消</button>
      <button class="btn btn-primary" :disabled="Boolean(createBuyOrderDisabledReason)" :title="createBuyOrderDisabledReason" @click="createBuyOrder">
        {{ creatingBuyOrder ? '发布中' : '确认求购' }}
      </button>
    </template>
  </Modal>

  <Modal v-if="pendingCancelListing" :show="true" @update:show="pendingCancelListing = null" title="确认下架商品" tag="危险操作">
    <div class="text-flow">
      <span class="text-label">下架后商品会从坊市撤回，并返还到背包。</span>
      <div class="confirm-card">
        <span class="text-label">下架商品</span>
        <span class="text-value">{{ pendingCancelListing.name }} x{{ pendingCancelListing.quantity }}</span>
        <span class="text-label">总价 {{ pendingCancelListing.totalPrice }} 灵石</span>
      </div>
    </div>
    <template #footer>
      <button class="btn btn-ghost" @click="pendingCancelListing = null">取消</button>
      <button class="btn btn-danger" :disabled="Boolean(cancelDisabledReason(pendingCancelListing))" :title="cancelDisabledReason(pendingCancelListing)" @click="cancelListing(pendingCancelListing)">
        {{ actingListingId === pendingCancelListing.id ? '下架中' : '确认下架' }}
      </button>
    </template>
  </Modal>

  <Modal v-if="pendingCancelBuyOrder" :show="true" @update:show="pendingCancelBuyOrder = null" title="确认撤销求购" tag="危险操作">
    <div class="text-flow">
      <span class="text-label">撤销后托管灵石会返还到你的身上。</span>
      <div class="confirm-card">
        <span class="text-label">求购物品</span>
        <span class="text-value">{{ pendingCancelBuyOrder.name }} x{{ pendingCancelBuyOrder.quantity }}</span>
        <span class="text-label">托管 {{ pendingCancelBuyOrder.escrowAmount }} 灵石</span>
      </div>
    </div>
    <template #footer>
      <button class="btn btn-ghost" @click="pendingCancelBuyOrder = null">取消</button>
      <button class="btn btn-danger" :disabled="Boolean(cancelBuyOrderDisabledReason(pendingCancelBuyOrder))" :title="cancelBuyOrderDisabledReason(pendingCancelBuyOrder)" @click="cancelBuyOrder(pendingCancelBuyOrder)">
        {{ actingBuyOrderId === pendingCancelBuyOrder.id ? '撤销中' : '确认撤销' }}
      </button>
    </template>
  </Modal>
</template>

<style scoped>
.market-command-bar strong,
.market-command-bar small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.market-signal-card {
  display: grid;
  gap: 8px;
  width: 100%;
  padding: 8px 0;
}

.market-signal-card + .market-signal-card {
  border-top: 1px solid var(--color-border);
}

.market-signal-card__header {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px;
}

.market-signal-card__header strong {
  min-width: 0;
  overflow: hidden;
  color: var(--color-primary-strong);
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.market-signal-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 3px 8px;
  align-items: baseline;
}

.market-signal-grid > strong,
.market-signal-grid > span:not(.text-label) {
  min-width: 0;
  overflow: hidden;
  color: var(--color-text);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.market-signal-grid--meta > span:not(.text-label) {
  color: var(--color-muted);
}

.market-command-bar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.market-command-bar > div:first-child {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.market-command-bar strong {
  color: var(--color-text);
  font-size: 15px;
}

.market-command-bar small {
  color: var(--color-muted);
  font-size: 12px;
}

.market-command-bar__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}

.market-section-stack {
  display: grid;
  gap: 14px;
}

.market-tabs-bar {
  padding: 4px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.market-board-control--single {
  grid-template-columns: minmax(0, 1fr) minmax(150px, 220px);
}

.market-board-section {
  display: grid;
  gap: 10px;
  min-width: 0;
}

.market-board-section h2 {
  font-size: 16px;
}

.market-board-list {
  max-height: min(34vh, 360px);
}

.market-owned-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.market-owned-list {
  display: grid;
  gap: 8px;
  max-height: min(28vh, 280px);
  overflow-y: auto;
}

@media (max-width: 760px) {
  .market-command-bar {
    grid-template-columns: 1fr;
  }

  .market-command-bar__actions {
    justify-content: flex-start;
  }

  .market-board-control--single,
  .market-owned-grid {
    grid-template-columns: 1fr;
  }
}
</style>
