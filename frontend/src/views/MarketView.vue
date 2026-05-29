<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { api, type InventoryItem, type MarketListing } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatItemType, formatRarity, formatRealmWithLevel } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'

const playerStore = usePlayerStore()
const player = playerStore.player
const inventory = ref<InventoryItem[]>([])
const listings = ref<MarketListing[]>([])
const myListings = ref<MarketListing[]>([])
const selectedItemTemplateId = ref<number | null>(null)
const quantity = ref(1)
const unitPrice = ref(20)
const messages = ref<string[]>([])
const error = ref('')
const showSellPanel = ref(false)
const pendingCancelListing = ref<MarketListing | null>(null)
const loading = ref(true)
const actingListingId = ref<string | null>(null)
const creatingListing = ref(false)
let refreshInFlight = false

const tradeableItems = computed(() => inventory.value.filter((item) => ['PILL', 'MATERIAL'].includes(item.itemType) && item.quantity > 0))
const selectedItem = computed(() => tradeableItems.value.find((item) => item.templateId === selectedItemTemplateId.value) || null)
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const listedItems = computed(() => listings.value.filter((listing) => listing.status === 'LISTED'))
const activeMyListings = computed(() => myListings.value.filter((listing) => listing.status === 'LISTED'))
const estimatedUnitPrice = computed(() => selectedItem.value ? estimateUnitPrice(selectedItem.value) : 20)
const maxUnitPrice = computed(() => Math.max(50, estimatedUnitPrice.value * 5))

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

const buyDisabledReason = (listing: MarketListing) => {
  if (actingListingId.value === listing.id) return '交易中'
  if (inCultivation.value) return '闭关中不能交易'
  if (listing.sellerPlayerId === player.value?.id) return '不能购买自己上架的物品'
  if ((player.value?.spiritStone || 0) < listing.totalPrice) return '灵石不足'
  return ''
}

const cancelDisabledReason = (listing: MarketListing) => {
  if (actingListingId.value === listing.id) return '下架中'
  if (inCultivation.value) return '闭关中不能下架'
  return ''
}

const rarityLabel = (rarity: string) => formatRarity(rarity)

const estimateUnitPrice = (item: InventoryItem) => {
  const base = item.itemType === 'PILL' ? 35 : 18
  const rarity = item.rarity === 'UNCOMMON' ? 2 : item.rarity === 'RARE' ? 4 : item.rarity === 'EPIC' ? 8 : item.rarity === 'LEGENDARY' ? 16 : 1
  const realm = item.realmRequired === 'FOUNDATION' ? 2 : item.realmRequired === 'GOLDEN_CORE' ? 3 : item.realmRequired === 'NASCHANT_SOUL' ? 4 : 1
  return base * rarity * realm
}

const formatTime = (value: string | null) => {
  if (!value) return '-'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const load = async () => {
  error.value = ''
  loading.value = true
  try {
    const [profile, bag, market, mine] = await Promise.all([playerStore.refreshPlayer(), api.inventory(), api.marketListings(), api.myMarketListings()])
    playerStore.setPlayer(profile)
    inventory.value = bag
    listings.value = market
    myListings.value = mine
    if (!selectedItemTemplateId.value && tradeableItems.value.length > 0) {
      selectedItemTemplateId.value = tradeableItems.value[0].templateId
      unitPrice.value = estimateUnitPrice(tradeableItems.value[0])
    }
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
    const [market, mine] = await Promise.all([api.marketListings(), api.myMarketListings()])
    listings.value = market
    myListings.value = mine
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

const handleMarketUpdated = () => {
  void refreshMarket()
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:market-updated', handleMarketUpdated)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:market-updated', handleMarketUpdated)
})
</script>

<template>
  <SplitLayout :error="error">
    <template #aside>
      <div class="flex-row items-center justify-between">
        <h2>仙城坊市</h2>
        <button class="btn btn-small btn-primary" :disabled="loading || inCultivation" :title="loading ? '坊市加载中' : inCultivation ? '闭关中不能交易' : ''" @click="showSellPanel = true">摆摊出售</button>
      </div>
      <hr />

      <div v-if="player" class="flex-col gap-2">
        <InfoRow label="身家灵石" :value="player.spiritStone" value-color="var(--color-warning)" />
        <InfoRow label="可交易物品" :value="`${tradeableItems.length} 种`" />
      </div>

      <h3 class="text-label" style="margin-top: 16px;">我的摊位 ({{ activeMyListings.length }})</h3>
      <div class="scroll-area flex-col gap-2" style="max-height: 200px;">
        <ListItem v-for="listing in activeMyListings" :key="listing.id" style="margin-bottom: 12px;">
          <div class="flex-col gap-1">
            <span class="text-value">{{ listing.name }} x{{ listing.quantity }}</span>
            <span class="text-label" style="font-size: 12px;">总价 {{ listing.totalPrice }} · 估值 {{ listing.estimateUnitPrice }}/件</span>
          </div>
          <button class="btn btn-small btn-danger" style="margin-left: 8px;" :disabled="Boolean(cancelDisabledReason(listing))" :title="cancelDisabledReason(listing)" @click="pendingCancelListing = listing">
            {{ actingListingId === listing.id ? '处理中' : '下架' }}
          </button>
        </ListItem>
          <div v-if="loading" class="state-panel" style="min-height: 96px; padding: 16px;">
            <strong>正在核对摊位</strong>
            <span>读取你当前上架的物品。</span>
          </div>
          <div v-else-if="activeMyListings.length === 0" class="state-panel" style="min-height: 96px; padding: 16px;">
            <strong>当前没有上架商品</strong>
            <span>点击右上角“摆摊出售”可上架丹药或材料。</span>
          </div>
        </div>

        <h3 class="text-label" style="margin-top: 16px;">交易账本</h3>
        <div class="scroll-area text-flow">
          <div v-for="(msg, index) in messages" :key="index" class="text-row" style="font-size: 13px; opacity: 0.8;">
            <span class="text-label">·</span>
            <span>{{ msg }}</span>
          </div>
        <div v-if="messages.length === 0" class="text-label" style="font-size: 12px;">暂无交易记录。</div>
      </div>
    </template>

    <!-- 右侧：全局集市 -->
    <template #default>
        <div class="flex-row items-center justify-between" style="margin-bottom: 16px;">
          <h2>坊市商铺</h2>
          <span class="text-label">共 {{ listedItems.length }} 种奇珍异宝</span>
        </div>
        <hr style="margin-top: 0;" />

      <div class="scroll-area text-flow">
        <div v-if="loading" class="state-panel">
          <strong>正在巡视坊市</strong>
          <span>读取在售物品和你的灵石状态。</span>
        </div>

        <ListItem v-for="listing in listedItems" v-else :key="listing.id" style="margin-bottom: 12px;">
          <div class="flex-row items-center gap-4" style="flex: 1;">

              <div class="flex-col gap-1" style="min-width: 200px;">
                <div class="text-row items-center">
                  <span class="text-value">{{ listing.name }}</span>
                  <span class="tag" style="margin-left: 8px;">{{ rarityLabel(listing.rarity) }}</span>
                </div>
                <span class="text-label" style="font-size: 12px;">{{ formatItemType(listing.itemType) }} · 卖家: {{ listing.sellerName }}</span>
              </div>

              <div class="flex-row gap-4 items-center" style="flex: 1; justify-content: center;">
                <span class="text-value">x{{ listing.quantity }}</span>
                <div class="flex-col gap-1 items-end">
                  <span class="text-value" style="color: var(--color-warning);">{{ listing.totalPrice }} 灵石</span>
                  <span class="text-label" style="font-size: 12px;">单价 {{ listing.unitPrice }}</span>
                </div>
              </div>

              <div class="flex-row gap-2">
                <button class="btn btn-primary"
                        :disabled="Boolean(buyDisabledReason(listing))"
                        :title="buyDisabledReason(listing)"
                        @click="buyListing(listing)">
                  {{ actingListingId === listing.id ? '交易中' : '购买' }}
                </button>
              </div>
            </div>
          </ListItem>

        <div v-if="!loading && listedItems.length === 0" class="state-panel">
          <strong>坊市冷清</strong>
          <span>暂无人在售卖物品。可从右上角摆摊出售自己的丹药或材料。</span>
        </div>
      </div>
    </template>
  </SplitLayout>

  <!-- 弹窗：上架物品 -->
  <Modal v-if="showSellPanel" :show="true" @update:show="showSellPanel = false" title="寄售物品">
    <span class="text-label">超过熔断价将无法上架，交易成功扣除因果税。</span>
    <hr />

        <div class="flex-col gap-3">
          <label class="flex-col gap-1">
            <span class="text-label">选择物品</span>
            <select v-model.number="selectedItemTemplateId" style="padding: 8px; border-radius: 4px; border: 1px solid var(--color-border); background: var(--color-surface); color: var(--color-text);">
              <option v-for="item in tradeableItems" :key="item.templateId" :value="item.templateId">
                {{ item.name }} (库存: {{ item.quantity }})
              </option>
            </select>
          </label>

          <div class="flex-row gap-4">
            <label class="flex-col gap-1" style="flex: 1;">
              <span class="text-label">数量</span>
              <input v-model.number="quantity" type="number" min="1" :max="selectedItem?.quantity || 1" style="padding: 8px; border-radius: 4px; border: 1px solid var(--color-border); background: var(--color-surface); color: var(--color-text);" />
            </label>
            <label class="flex-col gap-1" style="flex: 1;">
              <span class="text-label">单价</span>
              <input v-model.number="unitPrice" type="number" min="1" :max="maxUnitPrice" style="padding: 8px; border-radius: 4px; border: 1px solid var(--color-border); background: var(--color-surface); color: var(--color-text);" />
            </label>
          </div>

      <div class="flex-row gap-4" style="font-size: 13px; margin-top: 8px; background: var(--color-surface-muted); padding: 12px; border-radius: 4px;">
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
          <span class="text-value" style="color: var(--color-warning);">{{ Math.max(1, quantity) * Math.max(1, unitPrice) }}</span>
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

  <Modal v-if="pendingCancelListing" :show="true" @update:show="pendingCancelListing = null" title="确认下架商品" tag="危险操作">
    <div class="text-flow">
      <span class="text-label">下架后商品会从坊市撤回，并返还到背包。</span>
      <div class="flex-col gap-1" style="padding: 12px; border: 1px solid var(--color-border); border-radius: 6px; background: var(--color-surface-muted);">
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
</template>
