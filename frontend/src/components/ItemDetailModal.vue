<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import type { ItemDetail } from '../types/item'
import { formatItemCode, formatItemType, formatRarity, formatRealm, formatSources } from '../utils/format'
import { itemEffectChips } from '../utils/itemEffects'
import Modal from './Modal.vue'

const props = defineProps<{
  show: boolean
  item: ItemDetail | null
}>()

const emit = defineEmits<{
  (e: 'update:show', value: boolean): void
}>()

const chips = computed(() => props.item
  ? itemEffectChips(props.item.effectJson, props.item.itemType, props.item.pillToxinPerUse || 0, props.item.code)
  : [])

const visibleSources = computed(() => (props.item?.sources || []).slice(0, 5))
const extraSourceCount = computed(() => Math.max(0, (props.item?.sources?.length || 0) - visibleSources.value.length))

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
</script>

<template>
  <Modal :show="show && Boolean(item)" @update:show="emit('update:show', $event)" :title="item?.name || '物品详情'" :tag="item ? formatRarity(item.rarity) : undefined">
    <template v-if="item">
      <div class="item-detail-head">
        <span class="tag">{{ formatItemType(item.itemType) }}</span>
        <span class="tag">{{ formatRealm(item.realmRequired) }}</span>
        <span v-if="item.quantity != null" class="tag">数量 {{ item.quantity }}</span>
        <span v-if="item.code" class="tag">{{ formatItemCode(item.code) }}</span>
      </div>

      <p class="item-detail-description">{{ item.description || '暂无描述' }}</p>

      <section class="item-detail-section">
        <span class="text-label">属性</span>
        <div class="item-detail-effects">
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
        <div v-if="visibleSources.length" class="item-detail-sources">
          <RouterLink
            v-for="source in visibleSources"
            :key="`${source.sourceType}-${source.label}-${source.detail}`"
            class="item-detail-source"
            :to="source.routeTarget || '/codex'"
            @click="emit('update:show', false)"
          >
            <strong>{{ source.label }}</strong>
            <span>{{ source.detail }}</span>
          </RouterLink>
          <span v-if="extraSourceCount > 0" class="text-label">另有 {{ extraSourceCount }} 条来源</span>
        </div>
        <span v-else class="text-label">{{ sourceText }}</span>
      </section>
    </template>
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
</style>
