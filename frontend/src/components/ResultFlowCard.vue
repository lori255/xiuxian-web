<script setup lang="ts">
import { computed } from 'vue'
import type { GameResultCard } from '../services/api'
import { formatSystemLabel } from '../utils/format'
import { defaultResultFallbackRoutes, resultActionLabel } from '../utils/resultRoute'
import NextActions from './NextActions.vue'

const props = withDefaults(defineProps<{
  card: GameResultCard
  fallbackRoutes?: string[]
  compact?: boolean
  tone?: 'default' | 'success' | 'danger' | 'warning'
  eyebrow?: string
}>(), {
  compact: false,
  tone: 'default',
  eyebrow: '后续去向'
})

const toneClass = computed(() => {
  if (props.tone !== 'default') return props.tone
  if (props.card.severity === 'RISK') return 'warning'
  if (props.card.severity === 'IMPORTANT') return 'success'
  return 'default'
})

const flowSystems = computed(() => {
  if (props.card.linkedSystems.length) return props.card.linkedSystems.slice(0, 2).map(formatSystemLabel).join(' / ')
  return '洞府 / 背包'
})

const nextActionLabel = computed(() => {
  return resultActionLabel(props.card, props.fallbackRoutes || defaultResultFallbackRoutes)
})
</script>

<template>
  <article class="result-card result-flow-card" :class="[`result-flow-card--${toneClass}`, { compact }]">
    <header class="result-flow-card__header">
      <div>
        <span class="text-label">{{ eyebrow }}</span>
        <div class="result-card__head">
          <span class="tag" :class="toneClass === 'danger' ? 'tag-danger' : toneClass === 'success' ? 'tag-success' : 'tag-primary'">
            {{ card.resultTypeName }}
          </span>
          <strong>{{ card.title }}</strong>
        </div>
      </div>
    </header>

    <p class="text-label result-flow-card__summary">{{ card.summary }}</p>

    <div class="result-flow-card__path" aria-label="后续去向">
      <span>
        <small>来源</small>
        <strong>{{ card.sourceName || card.resultTypeName }}</strong>
      </span>
      <span>
        <small>去向</small>
        <strong>{{ flowSystems }}</strong>
      </span>
      <span>
        <small>下一步</small>
        <strong>{{ nextActionLabel }}</strong>
      </span>
    </div>

    <div v-if="card.linkedSystems.length" class="result-card__chips">
      <span class="result-card__chips-label">关联到</span>
      <span v-for="system in card.linkedSystems.slice(0, 4)" :key="system" class="tag">{{ formatSystemLabel(system) }}</span>
    </div>

    <footer class="result-flow-card__footer">
      <span class="text-label">下一步</span>
      <NextActions :card="card" :fallback-routes="fallbackRoutes" :compact="compact" />
    </footer>
  </article>
</template>
