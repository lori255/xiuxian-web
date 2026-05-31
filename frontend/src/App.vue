<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, provide, ref } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import MainLayout from './layouts/MainLayout.vue'
import { api, authStore, type PlayerLongTask, type PlayerProfile } from './services/api'
import { subscribeRealtime, type RealtimeEvent } from './services/battleSocket'
import { usePlayerStore } from './stores/player'
import { setRuntimeCodeLabels } from './utils/format'

type ThemeName = 'work' | 'game'

const theme = ref<ThemeName>('work')
const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()
const player = playerStore.player
const globalMessage = ref('')
const readyLongTasks = ref<PlayerLongTask[]>([])
const readyLongTaskCount = computed(() => readyLongTasks.value.length)
const isLoginRoute = computed(() => route.name === 'login')
const routedViewUpdatesProfile = computed(() => route.meta.updatesProfile === true)
let messageTimer: number | undefined
let longTaskTimer: number | undefined
let unsubscribeRealtime: (() => void) | undefined
let playerRefreshInFlight = false
let codeLabelsInFlight = false

provide('currentPlayer', player)

const applyTheme = (nextTheme: ThemeName) => {
  theme.value = nextTheme
  document.documentElement.dataset.theme = nextTheme
}

const toggleTheme = () => {
  applyTheme(theme.value === 'work' ? 'game' : 'work')
}

const logout = () => {
  authStore.clear()
  playerStore.clearPlayer()
  readyLongTasks.value = []
  setRuntimeCodeLabels({})
  disconnectRealtime()
}

const updatePlayer = (nextPlayer: PlayerProfile) => {
  playerStore.setPlayer(nextPlayer)
  void refreshCodeLabels()
  connectRealtime()
  void refreshLongTaskReminder(false)
}

const refreshCodeLabels = async () => {
  if (codeLabelsInFlight || !authStore.token) return
  codeLabelsInFlight = true
  try {
    const result = await api.codeLabels()
    setRuntimeCodeLabels(result.labels)
  } catch {
    setRuntimeCodeLabels({})
  } finally {
    codeLabelsInFlight = false
  }
}

const showGlobalMessage = (message: string) => {
  globalMessage.value = message
  if (messageTimer) {
    window.clearTimeout(messageTimer)
  }
  messageTimer = window.setTimeout(() => {
    globalMessage.value = ''
  }, 3600)
}

const refreshLongTaskReminder = async (notify = false) => {
  if (!authStore.token || isLoginRoute.value) {
    readyLongTasks.value = []
    return
  }
  try {
    const result = await api.longTasks()
    const tasks = result.tasks.filter((task) => task.status === 'READY')
    if (notify && readyLongTasks.value.length === 0 && tasks.length > 0) {
      showGlobalMessage(`有 ${tasks.length} 个派遣任务可领取`)
    }
    readyLongTasks.value = tasks
  } catch {
    readyLongTasks.value = []
  }
}

const refreshPlayerState = async () => {
  if (playerRefreshInFlight || !authStore.token || isLoginRoute.value) return
  playerRefreshInFlight = true
  try {
    await playerStore.refreshPlayer(true)
  } catch {
    // Auth expiry is handled by the API layer.
  } finally {
    playerRefreshInFlight = false
  }
}

const handleAuthExpired = async (event: Event) => {
  const message = (event as CustomEvent<{ message?: string }>).detail?.message || '登录已失效'
  authStore.clear()
  playerStore.clearPlayer()
  readyLongTasks.value = []
  setRuntimeCodeLabels({})
  showGlobalMessage(message)
  if (route.name !== 'login') {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
  }
}

const handleApiError = (event: Event) => {
  const message = (event as CustomEvent<{ message?: string }>).detail?.message
  if (message) {
    showGlobalMessage(message)
  }
}

const handleLongTaskChanged = () => {
  refreshLongTaskReminder(false)
}

const localEventName = (event: RealtimeEvent) => {
  const names: Record<string, string> = {
    PLAYER_UPDATED: 'xiuxian:player-updated',
    INVENTORY_UPDATED: 'xiuxian:inventory-updated',
    LONG_TASK_UPDATED: 'xiuxian:long-task-changed',
    GOALS_UPDATED: 'xiuxian:goals-updated',
    ACHIEVEMENTS_UPDATED: 'xiuxian:achievements-updated',
    SECT_UPDATED: 'xiuxian:sect-updated',
    EXPLORE_UPDATED: 'xiuxian:explore-updated',
    FACILITY_UPDATED: 'xiuxian:facility-updated',
    MARKET_UPDATED: 'xiuxian:market-updated',
    RANKING_UPDATED: 'xiuxian:ranking-updated'
  }
  return names[event.type] || ''
}

const handleRealtimeEvent = async (event: RealtimeEvent) => {
  if (event.type === 'PLAYER_UPDATED') {
    await refreshPlayerState()
  }
  const name = localEventName(event)
  if (name) {
    window.dispatchEvent(new CustomEvent(name, { detail: event }))
  }
  if (event.type === 'LONG_TASK_UPDATED') {
    void refreshLongTaskReminder(true)
  }
}

const connectRealtime = () => {
  if (unsubscribeRealtime || !authStore.token) return
  unsubscribeRealtime = subscribeRealtime(handleRealtimeEvent)
}

const disconnectRealtime = () => {
  if (unsubscribeRealtime) {
    unsubscribeRealtime()
    unsubscribeRealtime = undefined
  }
}

const handleShortcut = (event: KeyboardEvent) => {
  if (event.ctrlKey && event.shiftKey && event.key.toLowerCase() === 'g') {
    event.preventDefault()
    toggleTheme()
  }
}

onMounted(() => {
  applyTheme('work')
  window.addEventListener('keydown', handleShortcut)
  window.addEventListener('xiuxian:auth-expired', handleAuthExpired)
  window.addEventListener('xiuxian:api-error', handleApiError)
  window.addEventListener('xiuxian:long-task-changed', handleLongTaskChanged)
  if (authStore.token) {
    connectRealtime()
    refreshCodeLabels()
    playerStore.refreshPlayer().catch(() => {
      authStore.clear()
      playerStore.clearPlayer()
      readyLongTasks.value = []
      disconnectRealtime()
    })
    refreshLongTaskReminder(false)
  }
  longTaskTimer = window.setInterval(() => {
    refreshLongTaskReminder(true)
  }, 30000)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleShortcut)
  window.removeEventListener('xiuxian:auth-expired', handleAuthExpired)
  window.removeEventListener('xiuxian:api-error', handleApiError)
  window.removeEventListener('xiuxian:long-task-changed', handleLongTaskChanged)
  if (messageTimer) {
    window.clearTimeout(messageTimer)
  }
  if (longTaskTimer) {
    window.clearInterval(longTaskTimer)
  }
  disconnectRealtime()
})
</script>

<template>
  <div v-if="globalMessage" class="global-toast" role="status">{{ globalMessage }}</div>
  <RouterView v-if="isLoginRoute" v-slot="{ Component }">
    <Suspense>
      <component :is="Component" @authenticated="updatePlayer" />
      <template #fallback>
        <div class="route-loading" role="status">载入中...</div>
      </template>
    </Suspense>
  </RouterView>
  <MainLayout v-else :theme="theme" :player="player" :ready-long-tasks="readyLongTasks" @toggle-theme="toggleTheme" @logout="logout">
    <RouterView v-slot="{ Component }">
      <Suspense>
        <component v-if="routedViewUpdatesProfile" :is="Component" @profile-updated="updatePlayer" />
        <component v-else :is="Component" />
        <template #fallback>
          <div class="route-loading route-loading--panel" role="status">载入中...</div>
        </template>
      </Suspense>
    </RouterView>
  </MainLayout>
</template>
