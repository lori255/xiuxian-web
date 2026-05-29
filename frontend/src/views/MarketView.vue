<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type InventoryItem, type MarketListing } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatItemType, formatRarity, formatRealmWithLevel } from '../utils/format'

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

const tradeableItems = computed(() => inventory.value.filter((item) => ['PILL', 'MATERIAL'].includes(item.itemType) && item.quantity > 0))
const selectedItem = computed(() => tradeableItems.value.find((item) => item.templateId === selectedItemTemplateId.value) || null)
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const listedItems = computed(() => listings.value.filter((listing) => listing.status === 'LISTED'))
const activeMyListings = computed(() => myListings.value.filter((listing) => listing.status === 'LISTED'))
const estimatedUnitPrice = computed(() => selectedItem.value ? estimateUnitPrice(selectedItem.value) : 20)
const maxUnitPrice = computed(() => Math.max(50, estimatedUnitPrice.value * 5))
const createDisabledReason = computed(() => {
  if (inCultivation.value) return '闭关中不能交易'
  if (!selectedItem.value) return '请选择物品'
  if (quantity.value < 1 || quantity.value > selectedItem.value.quantity) return '数量超出背包库存'
  if (unitPrice.value < 1) return '单价必须大于 0'
  if (unitPrice.value > maxUnitPrice.value) return `超过熔断价 ${maxUnitPrice.value}`
  return ''
})

const rarityLabel = (rarity: string) => {
  return formatRarity(rarity)
}

const estimateUnitPrice = (item: InventoryItem) => {
  const base = item.itemType === 'PILL' ? 35 : 18
  const rarity = item.rarity === 'UNCOMMON' ? 2 : item.rarity === 'RARE' ? 4 : item.rarity === 'EPIC' ? 8 : item.rarity === 'LEGENDARY' ? 16 : 1
  const realm = item.realmRequired === 'FOUNDATION' ? 2 : item.realmRequired === 'GOLDEN_CORE' ? 3 : item.realmRequired === 'NASCHANT_SOUL' ? 4 : 1
  return base * rarity * realm
}

const formatTime = (value: string | null) => {
  if (!value) return '-'
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value))
}

const load = async () => {
  error.value = ''
  try {
    const [profile, bag, market, mine] = await Promise.all([
      playerStore.refreshPlayer(),
      api.inventory(),
      api.marketListings(),
      api.myMarketListings()
    ])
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
  }
}

const refreshMarket = async () => {
  const [market, mine] = await Promise.all([api.marketListings(), api.myMarketListings()])
  listings.value = market
  myListings.value = mine
}

const createListing = async () => {
  if (!selectedItem.value) return
  try {
    const result = await api.createMarketListing(selectedItem.value.templateId, quantity.value, unitPrice.value)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    await refreshMarket()
    showSellPanel.value = false
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '上架失败')
  }
}

const buyListing = async (listing: MarketListing) => {
  try {
    const result = await api.buyMarketListing(listing.id)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    await refreshMarket()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '购买失败')
  }
}

const cancelListing = async (listing: MarketListing) => {
  try {
    const result = await api.cancelMarketListing(listing.id)
    playerStore.setPlayer(result.player)
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
    await refreshMarket()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '下架失败')
  }
}

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>坊市</strong>
    <span>{{ error || '丹药和材料可上架交易；价格超过系统估值上限会触发熔断，成交收入会扣除因果税。' }}</span>
  </section>

  <section class="market-terminal">
    <aside class="market-account-panel">
      <div class="panel-title">
        <h2>坊市账户</h2>
        <button type="button" class="small-button" @click="showSellPanel = true">出售</button>
      </div>
      <div v-if="player" class="sect-metrics">
        <span>灵石<strong>{{ player.spiritStone }}</strong></span>
        <span>境界<strong>{{ formatRealmWithLevel(player.realm, player.realmLevel) }}</strong></span>
        <span>可售<strong>{{ tradeableItems.length }}</strong></span>
        <span>在售<strong>{{ activeMyListings.length }}</strong></span>
      </div>
      <ol class="sect-feed">
        <li v-for="message in messages" :key="message">{{ message }}</li>
        <li v-if="messages.length === 0">暂无交易记录。</li>
      </ol>
    </aside>

    <article class="market-board">
      <div class="panel-title">
        <h2>在售商品</h2>
        <div class="panel-actions">
          <span>{{ listedItems.length }} 单</span>
        </div>
      </div>
      <div class="market-table">
        <article v-for="listing in listedItems" :key="listing.id" class="market-row">
          <div>
            <strong>{{ listing.name }}</strong>
            <span>{{ rarityLabel(listing.rarity) }} · {{ formatItemType(listing.itemType) }} · {{ listing.sellerName }}</span>
          </div>
          <em>{{ listing.quantity }} 件</em>
          <em>{{ listing.unitPrice }} / 件</em>
          <strong>{{ listing.totalPrice }}</strong>
          <span>{{ formatTime(listing.listedAt) }}</span>
          <button
            type="button"
            :disabled="inCultivation || listing.sellerPlayerId === player?.id || (player?.spiritStone || 0) < listing.totalPrice"
            :title="inCultivation ? '闭关中不能交易' : listing.sellerPlayerId === player?.id ? '不能购买自己的商品' : (player?.spiritStone || 0) < listing.totalPrice ? '灵石不足' : ''"
            @click="buyListing(listing)"
          >
            购买
          </button>
        </article>
        <p v-if="listedItems.length === 0" class="empty-hint">坊市暂无在售商品。</p>
      </div>
    </article>

    <aside class="market-side-panel">
      <div class="panel-title">
        <h2>我的摊位</h2>
        <span>{{ activeMyListings.length }} 单在售</span>
      </div>
      <div v-if="activeMyListings.length" class="market-stall-list">
        <article v-for="listing in activeMyListings" :key="listing.id" class="market-stall-row">
          <div>
            <strong>{{ listing.name }} x{{ listing.quantity }}</strong>
            <span>总价 {{ listing.totalPrice }} · 估值 {{ listing.estimateUnitPrice }} / 件</span>
          </div>
          <button type="button" class="small-button" :disabled="inCultivation" @click="cancelListing(listing)">下架</button>
        </article>
      </div>
      <p v-else class="empty-hint">当前没有上架商品。</p>
    </aside>
  </section>

  <div v-if="showSellPanel" class="modal-backdrop" @click.self="showSellPanel = false">
    <article class="modal-panel sell-modal">
      <div class="panel-title">
        <h2>上架物品</h2>
        <span>{{ tradeableItems.length }} 类可交易</span>
      </div>
      <div class="form-stack sell-form">
        <label>
          <span>物品</span>
          <select v-model.number="selectedItemTemplateId">
            <option v-for="item in tradeableItems" :key="item.templateId" :value="item.templateId">
              {{ item.name }} · {{ item.quantity }} 件
            </option>
          </select>
        </label>
        <div class="form-inline">
          <label>
            <span>数量</span>
            <input v-model.number="quantity" type="number" min="1" :max="selectedItem?.quantity || 1">
          </label>
          <label>
            <span>单价</span>
            <input v-model.number="unitPrice" type="number" min="1" :max="maxUnitPrice">
          </label>
        </div>
        <div class="summary-grid market-price-grid">
          <span>系统估值<strong>{{ estimatedUnitPrice }}</strong></span>
          <span>熔断上限<strong>{{ maxUnitPrice }}</strong></span>
          <span>预计总价<strong>{{ Math.max(1, quantity) * Math.max(1, unitPrice) }}</strong></span>
        </div>
        <div class="inline-actions modal-actions">
          <button type="button" class="link-button" @click="showSellPanel = false">取消</button>
          <button type="button" class="primary-button" :disabled="Boolean(createDisabledReason)" :title="createDisabledReason" @click="createListing">
            上架
          </button>
        </div>
      </div>
    </article>
  </div>
</template>
