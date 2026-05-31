<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { resultRouteBase, resultRouteLabel } from '../utils/resultRoute'

const props = withDefaults(defineProps<{
  routes?: string[]
  primaryRoute?: string
  labels?: Record<string, string>
  small?: boolean
}>(), {
  routes: () => ['/world', '/inventory', '/records'],
  primaryRoute: '',
  labels: () => ({}),
  small: false
})

const visibleRoutes = computed(() => {
  const seen = new Set<string>()
  return props.routes.filter((route) => {
    if (!route) return false
    const base = resultRouteBase(route)
    if (seen.has(base)) return false
    seen.add(base)
    return true
  })
})

const labelFor = (route: string) => props.labels[route] || props.labels[resultRouteBase(route)] || resultRouteLabel(route)
</script>

<template>
  <div class="mainline-quick-links" :class="{ small }">
    <RouterLink
      v-for="route in visibleRoutes"
      :key="route"
      class="btn"
      :class="[small ? 'btn-small' : '', resultRouteBase(route) === resultRouteBase(primaryRoute) ? 'btn-primary' : 'btn-ghost']"
      :to="route">
      {{ labelFor(route) }}
    </RouterLink>
  </div>
</template>
