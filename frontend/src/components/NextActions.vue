<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import type { GameResultCard } from '../services/api'
import { defaultResultFallbackRoutes, resultActionKey, resultNextActions, resultRouteLabel, type ResultNextAction } from '../utils/resultRoute'

const props = withDefaults(defineProps<{
  card?: GameResultCard | null
  actions?: ResultNextAction[]
  fallbackRoutes?: string[]
  max?: number
  compact?: boolean
}>(), {
  max: 4,
  compact: false
})

const router = useRouter()

const visibleActions = computed(() => {
  return resultNextActions(props.card, props.actions, props.fallbackRoutes || defaultResultFallbackRoutes, props.max)
})

const actionClass = (action: ResultNextAction, index: number) => {
  if (index === 0) return 'btn-primary'
  return action.confirmRequired ? 'btn-warning' : 'btn-ghost'
}

const open = (action: ResultNextAction) => {
  void router.push(action.routeTarget)
}
</script>

<template>
  <div v-if="visibleActions.length" class="next-actions" :class="{ compact }">
    <button
      v-for="(action, index) in visibleActions"
      :key="resultActionKey(action)"
      class="btn btn-small"
      :class="actionClass(action, index)"
      type="button"
      @click="open(action)">
      {{ index === 0 && !compact ? `推荐：${action.label || resultRouteLabel(action.routeTarget)}` : action.label || resultRouteLabel(action.routeTarget) }}
    </button>
  </div>
</template>
