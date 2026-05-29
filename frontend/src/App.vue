<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, provide, ref } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import MainLayout from './layouts/MainLayout.vue'
import { api, authStore, type PlayerProfile } from './services/api'
import { usePlayerStore } from './stores/player'

type ThemeName = 'work' | 'game'

const theme = ref<ThemeName>('work')
const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()
const player = playerStore.player
const globalMessage = ref('')
const readyLongTaskCount = ref(0)
const isLoginRoute = computed(() => route.name === 'login')
const routedViewUpdatesProfile = computed(() => route.meta.updatesProfile === true)
let messageTimer: number | undefined
let longTaskTimer: number | undefined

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
  readyLongTaskCount.value = 0
}

const updatePlayer = (nextPlayer: PlayerProfile) => {
  playerStore.setPlayer(nextPlayer)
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
    readyLongTaskCount.value = 0
    return
  }
  try {
    const result = await api.longTasks()
    const count = result.tasks.filter((task) => {
      if (task.status === 'READY') {
        return true
      }
      return task.status === 'RUNNING' && new Date(task.finishAt).getTime() <= Date.now()
    }).length
    if (notify && readyLongTaskCount.value === 0 && count > 0) {
      showGlobalMessage(`有 ${count} 个派遣任务可领取`)
    }
    readyLongTaskCount.value = count
  } catch {
    readyLongTaskCount.value = 0
  }
}

const handleAuthExpired = async (event: Event) => {
  const message = (event as CustomEvent<{ message?: string }>).detail?.message || '登录已失效'
  authStore.clear()
  playerStore.clearPlayer()
  readyLongTaskCount.value = 0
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
    playerStore.refreshPlayer().catch(() => {
      authStore.clear()
      playerStore.clearPlayer()
      readyLongTaskCount.value = 0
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
})
</script>

<template>
  <div v-if="globalMessage" class="global-toast" role="status">{{ globalMessage }}</div>
  <RouterView v-if="isLoginRoute" @authenticated="updatePlayer" />
  <MainLayout v-else :theme="theme" :player="player" :ready-long-task-count="readyLongTaskCount" @toggle-theme="toggleTheme" @logout="logout">
    <RouterView v-if="routedViewUpdatesProfile" @profile-updated="updatePlayer" />
    <RouterView v-else />
  </MainLayout>
</template>
