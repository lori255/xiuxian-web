<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type MerchantOffer, type MerchantOverview, type MerchantSellableItem, type MerchantTradeRecord } from '../services/api'
import type { ItemDetail } from '../types/item'
import { usePlayerStore } from '../stores/player'
import { formatItemType, formatRarity, formatSources } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import InfoRow from '../components/InfoRow.vue'
import SkeletonBlock from '../components/SkeletonBlock.vue'
import Tabs from '../components/Tabs.vue'
import CompactLog from '../components/CompactLog.vue'
import ItemDetailModal from '../components/ItemDetailModal.vue'

const playerStore = usePlayerStore()
const player = playerStore.player
const overview = ref<MerchantOverview | null>(null)
const trades = ref<MerchantTradeRecord[]>([])
const messages = ref<string[]>([])
const error = ref('')
const loading = ref(true)
const activeTab = ref('normal')
const actingOfferId = ref<string | null>(null)
const sellingItemId = ref<number | null>(null)
const selectedItemDetail = ref<ItemDetail | null>(null)
const buyQuantities = ref<Record<string, number>>({})
const sellQuantities = ref<Record<number, number>>({})

const merchant = computed(() => overview.value?.merchant || null)
const normalOffers = computed(() => overview.value?.normalOffers || [])
const specialOffers = computed(() => overview.value?.dailySpecialOffers || [])
const sellableItems = computed(() => overview.value?.sellableItems || [])
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const activeOfferCount = computed(() => normalOffers.value.length + specialOffers.value.length)
const todaySpecialCount = computed(() => specialOffers.value.filter((offer) => offer.remainingStock > 0).length)
const sellableCount = computed(() => sellableItems.value.length)
const tabs = computed(() => [
  { key: 'normal', label: `常驻 ${normalOffers.value.length}` },
  { key: 'special', label: `特供 ${specialOffers.value.length}` },
  { key: 'sell', label: `出售 ${sellableItems.value.length}` },
  { key: 'trades', label: `记录 ${trades.value.length}` }
])

const buyQuantity = (offer: MerchantOffer) => Math.min(offer.remainingStock, Math.max(1, buyQuantities.value[offer.offerId] || 1))
const sellQuantity = (item: MerchantSellableItem) => Math.min(item.quantity, Math.max(1, sellQuantities.value[item.itemTemplateId] || 1))

const setBuyQuantity = (offer: MerchantOffer, value: number) => {
  buyQuantities.value = {
    ...buyQuantities.value,
    [offer.offerId]: Math.min(offer.remainingStock, Math.max(1, Number.isFinite(value) ? value : 1))
  }
}

const setSellQuantity = (item: MerchantSellableItem, value: number) => {
  sellQuantities.value = {
    ...sellQuantities.value,
    [item.itemTemplateId]: Math.min(item.quantity, Math.max(1, Number.isFinite(value) ? value : 1))
  }
}

const handleBuyQuantityInput = (offer: MerchantOffer, event: Event) => {
  const input = event.target as HTMLInputElement | null
  setBuyQuantity(offer, input ? Number(input.value) : 1)
}

const handleSellQuantityInput = (item: MerchantSellableItem, event: Event) => {
  const input = event.target as HTMLInputElement | null
  setSellQuantity(item, input ? Number(input.value) : 1)
}

const buyDisabledReason = (offer: MerchantOffer) => {
  if (actingOfferId.value === offer.offerId) return '购买中'
  if (inCultivation.value) return '闭关中不能交易'
  if (offer.remainingStock <= 0) return '今日售罄'
  if ((player.value?.spiritStone || 0) < offer.buyPrice * buyQuantity(offer)) return '灵石不足'
  return ''
}

const sellDisabledReason = (item: MerchantSellableItem) => {
  if (sellingItemId.value === item.itemTemplateId) return '出售中'
  if (inCultivation.value) return '闭关中不能交易'
  if (item.quantity <= 0) return '库存不足'
  return ''
}

const priceRatioText = (price: number, estimate: number) => {
  if (estimate <= 0) return '-'
  return `${Math.round((price / estimate) * 100)}%`
}

const tradeTypeLabel = (value: string) => value === 'SELL' ? '卖出' : '买入'
const tradeMessages = computed(() => trades.value.map((trade) => `${tradeTypeLabel(trade.tradeType)} ${trade.name} x${trade.quantity}，${trade.totalPrice} 灵石`))

const showItemDetail = (item: MerchantOffer | MerchantSellableItem) => {
  selectedItemDetail.value = {
    ...item,
    quantity: 'quantity' in item ? item.quantity : undefined
  }
}

const load = async () => {
  error.value = ''
  loading.value = true
  try {
    const [profile, data, tradeRows] = await Promise.all([
      playerStore.refreshPlayer(),
      api.merchantOverview(),
      api.merchantTrades()
    ])
    playerStore.setPlayer(profile)
    overview.value = data
    trades.value = tradeRows
    buyQuantities.value = Object.fromEntries([...data.normalOffers, ...data.dailySpecialOffers].map((offer) => [offer.offerId, buyQuantities.value[offer.offerId] || 1]))
    sellQuantities.value = Object.fromEntries(data.sellableItems.map((item) => [item.itemTemplateId, sellQuantities.value[item.itemTemplateId] || 1]))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '商人货单加载失败'
  } finally {
    loading.value = false
  }
}

const refreshData = async () => {
  const [data, tradeRows] = await Promise.all([api.merchantOverview(), api.merchantTrades()])
  overview.value = data
  trades.value = tradeRows
}

const buyOffer = async (offer: MerchantOffer) => {
  if (buyDisabledReason(offer)) return
  actingOfferId.value = offer.offerId
  try {
    const result = await api.buyMerchantOffer(offer.offerId, buyQuantity(offer))
    playerStore.setPlayer(result.player)
    messages.value.unshift(...result.messages)
    await refreshData()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '购买失败')
  } finally {
    actingOfferId.value = null
  }
}

const sellItem = async (item: MerchantSellableItem) => {
  if (sellDisabledReason(item)) return
  sellingItemId.value = item.itemTemplateId
  try {
    const result = await api.sellToMerchant(item.itemTemplateId, sellQuantity(item))
    playerStore.setPlayer(result.player)
    messages.value.unshift(...result.messages)
    await refreshData()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '出售失败')
  } finally {
    sellingItemId.value = null
  }
}

onMounted(load)
</script>

<template>
  <SplitLayout :error="error">
    <template #aside>
      <div class="flex-row items-center justify-between">
        <h2>系统商人</h2>
      </div>
      <hr />

      <div v-if="merchant" class="flex-col gap-2">
        <InfoRow label="商人" :value="merchant.name" />
        <InfoRow label="买入倍率" :value="`${merchant.buyMarkupPercent}%`" value-color="var(--color-warning)" />
        <InfoRow label="收购折价" :value="`${merchant.sellDiscountPercent}%`" />
        <InfoRow label="今日特供" :value="`${todaySpecialCount} 件可购`" />
      </div>

      <section class="merchant-note">
        <strong>{{ merchant?.name || '青云行商' }}</strong>
        <span>{{ merchant?.description || '系统商人高价售卖补给，低价回收库存。' }}</span>
      </section>

      <div class="merchant-stats">
        <div>
          <span class="text-label">在售</span>
          <strong>{{ activeOfferCount }}</strong>
        </div>
        <div>
          <span class="text-label">可售</span>
          <strong>{{ sellableCount }}</strong>
        </div>
      </div>

      <CompactLog title="本次账本" :messages="messages" empty-text="暂无本次交易。" :limit="6" open />
    </template>

    <template #default>
      <section class="merchant-command-bar">
        <div>
          <span class="text-label">系统交易</span>
          <strong>{{ inCultivation ? '闭关中不能交易' : '系统商人高卖低收' }}</strong>
          <small>向系统购买会高于估值，出售给系统会低于估值；每日特供有概率刷新稀有物品。</small>
        </div>
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="load">刷新</button>
      </section>

      <div v-if="loading" class="loading-skeleton" aria-busy="true" aria-label="商人数据加载中">
        <SkeletonBlock height="28px" width="34%" />
        <div class="loading-skeleton__grid" style="--skeleton-columns: 3">
          <SkeletonBlock height="92px" />
          <SkeletonBlock height="92px" />
          <SkeletonBlock height="92px" />
        </div>
        <SkeletonBlock height="180px" />
      </div>

      <template v-else>
        <div class="merchant-tabs-bar">
          <Tabs v-model="activeTab" :tabs="tabs" :border="false" />
        </div>

        <section v-if="activeTab === 'normal'" class="merchant-section">
          <div class="compact-panel__head">
            <div>
              <h2>常驻货物</h2>
              <span class="text-label">稳定补给每日重置库存，售价高于估值。</span>
            </div>
          </div>
          <div class="merchant-list">
            <div class="merchant-row" v-for="offer in normalOffers" :key="offer.offerId">
              <div class="merchant-row__main">
                <div class="item-row__title">
                  <button class="item-name-button" type="button" @click="showItemDetail(offer)">{{ offer.name }}</button>
                  <span class="tag">{{ formatItemType(offer.itemType) }}</span>
                  <span class="tag tag-primary">{{ formatRarity(offer.rarity) }}</span>
                </div>
                <small class="text-label">{{ offer.description }}</small>
              </div>
              <div class="merchant-price-box">
                <strong>{{ offer.buyPrice * buyQuantity(offer) }} 灵石</strong>
                <span>单价 {{ offer.buyPrice }} · 估值 {{ offer.estimateUnitPrice }} · {{ priceRatioText(offer.buyPrice, offer.estimateUnitPrice) }}</span>
              </div>
              <label class="merchant-quantity">
                <span class="text-label">数量</span>
                <input class="form-control" type="number" min="1" :max="offer.remainingStock" :value="buyQuantity(offer)" @input="handleBuyQuantityInput(offer, $event)" />
              </label>
              <div class="merchant-actions">
                <small class="text-label">库存 {{ offer.remainingStock }}/{{ offer.stockLimit }}</small>
                <button class="btn-link" :disabled="Boolean(buyDisabledReason(offer))" :title="buyDisabledReason(offer)" @click="buyOffer(offer)">
                  {{ actingOfferId === offer.offerId ? '购买中' : '[购买]' }}
                </button>
              </div>
            </div>
          </div>
        </section>

        <section v-else-if="activeTab === 'special'" class="merchant-section">
          <div class="compact-panel__head">
            <div>
              <h2>今日特供</h2>
              <span class="text-label">每日懒刷新，低概率出现稀有材料和高阶补给。</span>
            </div>
          </div>
          <div class="merchant-list">
            <div class="merchant-row merchant-row--special" v-for="offer in specialOffers" :key="offer.offerId">
              <div class="merchant-row__main">
                <div class="item-row__title">
                  <button class="item-name-button" type="button" @click="showItemDetail(offer)">{{ offer.name }}</button>
                  <span class="tag tag-primary">{{ formatRarity(offer.rarity) }}</span>
                  <span class="tag">权重 {{ offer.rarityWeight }}</span>
                </div>
                <small class="text-label">{{ formatSources(offer.sources) }} · {{ offer.description }}</small>
              </div>
              <div class="merchant-price-box">
                <strong>{{ offer.buyPrice * buyQuantity(offer) }} 灵石</strong>
                <span>单价 {{ offer.buyPrice }} · 估值 {{ offer.estimateUnitPrice }} · {{ priceRatioText(offer.buyPrice, offer.estimateUnitPrice) }}</span>
              </div>
              <label class="merchant-quantity">
                <span class="text-label">数量</span>
                <input class="form-control" type="number" min="1" :max="offer.remainingStock" :value="buyQuantity(offer)" @input="handleBuyQuantityInput(offer, $event)" />
              </label>
              <div class="merchant-actions">
                <small class="text-label">库存 {{ offer.remainingStock }}/{{ offer.stockLimit }}</small>
                <button class="btn-link" :disabled="Boolean(buyDisabledReason(offer))" :title="buyDisabledReason(offer)" @click="buyOffer(offer)">
                  {{ actingOfferId === offer.offerId ? '购买中' : '[购买]' }}
                </button>
              </div>
            </div>
            <div v-if="specialOffers.length === 0" class="state-panel">
              <strong>今日暂无特供</strong>
              <span>明日刷新时可能出现稀有物品。</span>
            </div>
          </div>
        </section>

        <section v-else-if="activeTab === 'sell'" class="merchant-section">
          <div class="compact-panel__head">
            <div>
              <h2>出售给商人</h2>
              <span class="text-label">系统收购价低于估值，适合快速清理背包。</span>
            </div>
          </div>
          <div class="merchant-list">
            <div class="merchant-row" v-for="item in sellableItems" :key="item.itemTemplateId">
              <div class="merchant-row__main">
                <div class="item-row__title">
                  <button class="item-name-button" type="button" @click="showItemDetail(item)">{{ item.name }}</button>
                  <span class="tag">{{ formatItemType(item.itemType) }}</span>
                  <span class="tag tag-primary">{{ formatRarity(item.rarity) }}</span>
                </div>
                <small class="text-label">{{ item.description }}</small>
              </div>
              <div class="merchant-price-box merchant-price-box--sell">
                <strong>{{ item.sellPrice * sellQuantity(item) }} 灵石</strong>
                <span>单价 {{ item.sellPrice }} · 估值 {{ item.estimateUnitPrice }} · {{ priceRatioText(item.sellPrice, item.estimateUnitPrice) }}</span>
              </div>
              <label class="merchant-quantity">
                <span class="text-label">数量</span>
                <input class="form-control" type="number" min="1" :max="item.quantity" :value="sellQuantity(item)" @input="handleSellQuantityInput(item, $event)" />
              </label>
              <div class="merchant-actions">
                <small class="text-label">库存 {{ item.quantity }}</small>
                <button class="btn-link" :disabled="Boolean(sellDisabledReason(item))" :title="sellDisabledReason(item)" @click="sellItem(item)">
                  {{ sellingItemId === item.itemTemplateId ? '出售中' : '[出售]' }}
                </button>
              </div>
            </div>
            <div v-if="sellableItems.length === 0" class="state-panel">
              <strong>暂无可出售物品</strong>
              <span>探索、斗法或派遣获得物品后可在这里快速变现。</span>
            </div>
          </div>
        </section>

        <section v-else-if="activeTab === 'trades'" class="merchant-section">
          <div class="compact-panel__head">
            <div>
              <h2>商人交易记录</h2>
              <span class="text-label">最近 {{ trades.length }} 条系统商人交易。</span>
            </div>
          </div>
          <CompactLog title="交易记录" :messages="tradeMessages" empty-text="暂无商人交易记录。" :limit="12" open />
        </section>
      </template>
    </template>
  </SplitLayout>

  <ItemDetailModal :show="Boolean(selectedItemDetail)" :item="selectedItemDetail" @update:show="selectedItemDetail = null" />
</template>

<style scoped>
.merchant-note {
  display: grid;
  gap: 6px;
  padding: 10px 0;
  border-top: 1px solid var(--color-border);
  border-bottom: 1px solid var(--color-border);
}

.merchant-note strong {
  color: var(--color-primary-strong);
  font-size: 14px;
}

.merchant-note span {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
}

.merchant-stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.merchant-stats > div {
  display: grid;
  gap: 4px;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.merchant-stats strong {
  color: var(--color-text);
  font-size: 18px;
}

.merchant-command-bar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.merchant-command-bar > div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.merchant-command-bar strong,
.merchant-command-bar small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.merchant-command-bar strong {
  color: var(--color-text);
  font-size: 15px;
}

.merchant-command-bar small {
  color: var(--color-muted);
  font-size: 12px;
}

.merchant-tabs-bar {
  padding: 4px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.merchant-section {
  display: grid;
  gap: 10px;
}

.merchant-section h2 {
  font-size: 16px;
}

.merchant-list {
  display: grid;
  gap: 10px;
}

.merchant-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(148px, auto) 86px auto;
  align-items: center;
  gap: 12px;
  min-width: 0;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.merchant-row--special {
  border-color: color-mix(in srgb, var(--color-warning) 35%, var(--color-border));
}

.merchant-row__main {
  display: grid;
  min-width: 0;
  gap: 6px;
}

.merchant-price-box {
  display: grid;
  justify-items: end;
  gap: 4px;
  min-width: 0;
  text-align: right;
}

.merchant-price-box strong {
  color: var(--color-warning);
  font-size: 14px;
}

.merchant-price-box--sell strong {
  color: var(--color-primary-strong);
}

.merchant-price-box span,
.merchant-actions small {
  color: var(--color-muted);
  font-size: 12px;
  white-space: nowrap;
}

.merchant-quantity {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.merchant-quantity .form-control {
  width: 100%;
  min-width: 0;
}

.merchant-actions {
  display: grid;
  justify-items: end;
  gap: 4px;
  min-width: 0;
}

@media (max-width: 760px) {
  .merchant-command-bar,
  .merchant-row {
    grid-template-columns: 1fr;
    align-items: flex-start;
  }

  .merchant-price-box,
  .merchant-actions {
    justify-items: start;
    text-align: left;
  }
}
</style>
