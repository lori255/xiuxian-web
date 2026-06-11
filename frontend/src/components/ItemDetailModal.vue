<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import type { ItemDetail } from '../types/item'
import { api, type ItemDetailResponse, type ItemSource, type ItemUsage } from '../services/api'
import { formatItemCode, formatItemType, formatRarity, formatRealm, formatSources, formatSpiritRoot } from '../utils/format'
import { itemEffectChips } from '../utils/itemEffects'
import Modal from './Modal.vue'

const props = defineProps<{
  show: boolean
  item: ItemDetail | null
}>()

const emit = defineEmits<{
  (e: 'update:show', value: boolean): void
}>()

const detail = ref<ItemDetailResponse | null>(null)
const detailLoading = ref(false)
const detailError = ref('')
const showSourcesModal = ref(false)
const showUsagesModal = ref(false)

const activeItem = computed(() => detail.value || props.item)
const activeType = computed(() => detail.value?.type || props.item?.itemType || '')
const activeRarityName = computed(() => detail.value?.rarityName || (props.item ? formatRarity(props.item.rarity) : ''))
const activeRealmName = computed(() => detail.value?.realmName || (props.item ? formatRealm(props.item.realmRequired) : ''))
const activeEffectText = computed(() => detail.value?.effectText || '')

const chips = computed(() => props.item && !activeEffectText.value
  ? itemEffectChips(props.item.effectPreview, props.item.itemType, props.item.pillToxinPerUse || 0, props.item.code)
  : [])

const detailSources = computed<ItemSource[]>(() => detail.value?.sources || props.item?.detailSources || [])
const detailUsages = computed<ItemUsage[]>(() => detail.value?.usages || props.item?.usages || [])

const priceRows = computed(() => {
  const item = props.item
  if (!item) return []
  return [
    ['估值', item.estimateUnitPrice],
    ['熔断上限', item.maxUnitPrice],
    ['购买价', item.buyPrice],
    ['出售价', item.sellPrice],
    ['单价', item.unitPrice],
    ['总价', item.totalPrice],
    ['贡献价', item.costContribution]
  ].filter(([, value]) => typeof value === 'number' && Number.isFinite(value as number)) as Array<[string, number]>
})

const sourceText = computed(() => formatSources(props.item?.sources, '来源未明'))

const legacySources = computed(() => detailSources.value.length ? [] : (props.item?.sources || []).slice(0, 5))

watch(
  () => [props.show, props.item?.code] as const,
  async ([show, code]) => {
    detail.value = null
    detailError.value = ''
    if (!show || !code) return
    detailLoading.value = true
    try {
      detail.value = await api.itemDetail(code)
    } catch (exception) {
      detailError.value = exception instanceof Error ? exception.message : '物品详情加载失败'
    } finally {
      detailLoading.value = false
    }
  },
  { immediate: true }
)
</script>

<template>
  <Modal :show="show && Boolean(activeItem)" @update:show="emit('update:show', $event)" :title="activeItem?.name || '物品详情'" :tag="activeRarityName">
    <template v-if="activeItem">
      <div class="item-detail-head">
        <span class="tag">{{ detail?.typeName || formatItemType(activeType) }}</span>
        <span class="tag">{{ activeRealmName }}</span>
        <span v-if="detail?.spiritRootRequired" class="tag">需{{ formatSpiritRoot(detail.spiritRootRequired) }}</span>
        <span v-if="props.item?.quantity != null" class="tag">数量 {{ props.item.quantity }}</span>
        <span v-if="activeItem.code" class="tag">{{ formatItemCode(activeItem.code) }}</span>
      </div>

      <p class="item-detail-description">{{ activeItem.description || '暂无描述' }}</p>
      <p v-if="detailLoading" class="text-label">详情加载中...</p>
      <p v-else-if="detailError" class="text-label">{{ detailError }}</p>

      <section v-if="activeEffectText || chips.length" class="item-detail-section">
        <span class="text-label">属性</span>
        <p v-if="activeEffectText" class="item-detail-description">{{ activeEffectText }}</p>
        <div v-else class="item-detail-effects">
          <span v-for="chip in chips" :key="chip.label" class="item-detail-effect" :class="`item-detail-effect--${chip.tone}`">{{ chip.label }}</span>
        </div>
      </section>

      <section v-if="priceRows.length" class="item-detail-section">
        <span class="text-label">价格</span>
        <div class="item-detail-metrics">
          <div v-for="[label, value] in priceRows" :key="label">
            <span>{{ label }}</span>
            <strong>{{ value }}</strong>
          </div>
        </div>
      </section>

      <section class="item-detail-section">
        <span class="text-label">来源</span>
        <button v-if="detailSources.length" class="item-detail-expand-btn" @click="showSourcesModal = true">
          查看全部来源（{{ detailSources.length }} 条）
        </button>
        <div v-else-if="legacySources.length" class="item-detail-sources">
          <RouterLink
            v-for="source in legacySources"
            :key="`${source.sourceType}-${source.label}-${source.detail}`"
            class="item-detail-source"
            :to="source.routeTarget || '/codex'"
            @click="emit('update:show', false)"
          >
            <strong>{{ source.label }}</strong>
            <span>{{ source.detail }}</span>
          </RouterLink>
        </div>
        <span v-else class="text-label">{{ sourceText }}</span>
      </section>

      <section class="item-detail-section">
        <span class="text-label">用途</span>
        <button v-if="detailUsages.length" class="item-detail-expand-btn" @click="showUsagesModal = true">
          查看全部用途（{{ detailUsages.length }} 条）
        </button>
        <span v-else class="text-label">暂无固定用途</span>
      </section>
    </template>
  </Modal>

  <!-- 来源列表弹窗 -->
  <Modal :show="showSourcesModal" @update:show="showSourcesModal = $event" title="物品来源" tag="完整列表">
    <div class="item-detail-list">
      <RouterLink
        v-for="(source, idx) in detailSources"
        :key="`${source.sourceType}-${source.sourceId}-${idx}`"
        class="item-detail-source"
        :to="source.route || '/codex'"
        @click="showSourcesModal = false; emit('update:show', false)"
      >
        <strong>{{ source.sourceTypeName }} · {{ source.label }}</strong>
        <span>{{ source.detail }}</span>
        <small v-if="source.actionText">{{ source.actionText }}</small>
      </RouterLink>
    </div>
  </Modal>

  <!-- 用途列表弹窗 -->
  <Modal :show="showUsagesModal" @update:show="showUsagesModal = $event" title="物品用途" tag="完整列表">
    <div class="item-detail-list">
      <RouterLink
        v-for="(usage, idx) in detailUsages"
        :key="`${usage.usageType}-${usage.targetId}-${idx}`"
        class="item-detail-source"
        :to="usage.route || '/inventory'"
        @click="showUsagesModal = false; emit('update:show', false)"
      >
        <strong>{{ usage.usageTypeName }} · {{ usage.label }}</strong>
        <span>{{ usage.quantityText ? `${usage.detail} ${usage.quantityText}` : usage.detail }}</span>
        <small v-if="usage.actionText">{{ usage.actionText }}</small>
      </RouterLink>
    </div>
  </Modal>
</template>

<style scoped>
.item-detail-head {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.item-detail-description {
  color: var(--color-text);
  font-size: 13px;
  line-height: 1.7;
}

.item-detail-section {
  display: grid;
  gap: 8px;
}

.item-detail-effects {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.item-detail-effect {
  display: inline-flex;
  align-items: center;
  max-width: 100%;
  padding: 4px 7px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  background: var(--color-surface-muted);
  color: var(--color-text);
  font-size: 12px;
  line-height: 1.2;
}

.item-detail-effect--good {
  border-color: color-mix(in srgb, var(--color-success) 32%, var(--color-border));
  color: var(--color-success);
}

.item-detail-effect--warning {
  border-color: color-mix(in srgb, var(--color-warning) 36%, var(--color-border));
  color: var(--color-warning);
}

.item-detail-effect--power {
  border-color: color-mix(in srgb, var(--color-primary) 36%, var(--color-border));
  color: var(--color-primary);
}

.item-detail-metrics {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(92px, 1fr));
  gap: 8px;
}

.item-detail-metrics > div,
.item-detail-source {
  display: grid;
  min-width: 0;
  gap: 3px;
  padding: 9px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.item-detail-metrics span,
.item-detail-source span {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.45;
}

.item-detail-metrics strong {
  color: var(--color-warning);
  font-size: 14px;
}

.item-detail-sources {
  display: grid;
  gap: 7px;
}

.item-detail-source {
  color: inherit;
  text-decoration: none;
}

.item-detail-source:hover {
  border-color: color-mix(in srgb, var(--color-primary) 28%, var(--color-border));
}

.item-detail-source strong {
  min-width: 0;
  overflow: hidden;
  color: var(--color-primary-strong);
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-detail-expand-btn {
  display: block;
  width: 100%;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
  color: var(--color-primary);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.15s ease;
}

.item-detail-expand-btn:hover {
  border-color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 6%, var(--color-surface-muted));
}

.item-detail-list {
  display: grid;
  gap: 7px;
  max-height: 60vh;
  overflow-y: auto;
}
</style>
