<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, provide, ref, watch } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import MainLayout from './layouts/MainLayout.vue'
import PlayerGiftModal from './components/PlayerGiftModal.vue'
import PlayerInspectModal from './components/PlayerInspectModal.vue'
import Modal from './components/Modal.vue'
import { api, authStore, type PlayerChallengeInvite, type PlayerLongTask, type PlayerProfile } from './services/api'
import { subscribeRealtime, type RealtimeEvent } from './services/battleSocket'
import { usePlayerStore } from './stores/player'
import {
  addXiuxianEventListener,
  emitXiuxianEvent,
  removeXiuxianEventListener,
  xiuxianEvents,
  type XiuxianCustomEvent,
  type XiuxianEventName
} from './utils/events'
import { setRuntimeCodeLabels } from './utils/format'

type ThemeName = 'work' | 'game' | 'office'
type RealtimeEventType =
  | 'PLAYER_UPDATED'
  | 'INVENTORY_UPDATED'
  | 'LONG_TASK_UPDATED'
  | 'GOALS_UPDATED'
  | 'ACHIEVEMENTS_UPDATED'
  | 'SECT_UPDATED'
  | 'EXPLORE_UPDATED'
  | 'FACILITY_UPDATED'
  | 'MARKET_UPDATED'
  | 'RANKING_UPDATED'
  | 'WORLD_BOSS_UPDATED'
  | 'CHAT_PRIVATE_UPDATED'
  | 'CHAT_PRESENCE_UPDATED'

const LONG_TASK_POLL_INTERVAL_MS = 60000
const THEME_STORAGE_KEY = 'xiuxian.theme'
const themeOrder: ThemeName[] = ['work', 'game', 'office']

const theme = ref<ThemeName>('work')
const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()
const player = playerStore.player
const globalMessage = ref('')
const readyLongTasks = ref<PlayerLongTask[]>([])
const unreadChat = ref(false)
const pendingChallenge = ref<PlayerChallengeInvite | null>(null)
const respondingChallenge = ref(false)
const challengingPlayerId = ref('')
const readyLongTaskCount = computed(() => readyLongTasks.value.length)
const isLoginRoute = computed(() => route.name === 'login')
let messageTimer: number | undefined
let longTaskTimer: number | undefined
let unsubscribeRealtime: (() => void) | undefined
let playerRefreshInFlight = false
let codeLabelsInFlight = false

provide('currentPlayer', player)

const isThemeName = (value: string | null): value is ThemeName => {
  return Boolean(value && themeOrder.includes(value as ThemeName))
}

const readStoredTheme = () => {
  const stored = window.localStorage.getItem(THEME_STORAGE_KEY)
  return isThemeName(stored) ? stored : 'work'
}

const applyTheme = (nextTheme: ThemeName, persist = true) => {
  theme.value = nextTheme
  document.documentElement.dataset.theme = nextTheme
  if (persist) {
    window.localStorage.setItem(THEME_STORAGE_KEY, nextTheme)
  }
}

const logout = () => {
  authStore.clear()
  playerStore.clearPlayer()
  readyLongTasks.value = []
  unreadChat.value = false
  setRuntimeCodeLabels({})
  disconnectRealtime()
}

const updatePlayer = (nextPlayer: PlayerProfile) => {
  playerStore.setPlayer(nextPlayer)
  void refreshCodeLabels()
  void refreshClientConfig()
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

const refreshClientConfig = async () => {
  if (!authStore.token) return
  try {
    const config = await api.clientConfig()
    playerStore.setRecoveryRates(config.naturalHpRecoveryRatioPerHour, config.naturalMpRecoveryRatioPerHour)
  } catch {
    // 拉取失败时沿用 store 中的兜底默认速率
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

const handleAuthExpired = async (event: XiuxianCustomEvent<typeof xiuxianEvents.authExpired>) => {
  const message = event.detail?.message || '登录已失效'
  authStore.clear()
  playerStore.clearPlayer()
  readyLongTasks.value = []
  setRuntimeCodeLabels({})
  disconnectRealtime()
  showGlobalMessage(message)
  if (route.name !== 'login') {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
  }
}

const handleApiError = (event: XiuxianCustomEvent<typeof xiuxianEvents.apiError>) => {
  const message = event.detail?.message
  if (message) {
    showGlobalMessage(message)
  }
}

const handleLongTaskChanged = () => {
  refreshLongTaskReminder(false)
}

const localEventName = (event: RealtimeEvent): XiuxianEventName | '' => {
  const names: Record<RealtimeEventType, XiuxianEventName> = {
    PLAYER_UPDATED: xiuxianEvents.playerUpdated,
    INVENTORY_UPDATED: xiuxianEvents.inventoryUpdated,
    LONG_TASK_UPDATED: xiuxianEvents.longTaskChanged,
    GOALS_UPDATED: xiuxianEvents.goalsUpdated,
    ACHIEVEMENTS_UPDATED: xiuxianEvents.achievementsUpdated,
    SECT_UPDATED: xiuxianEvents.sectUpdated,
    EXPLORE_UPDATED: xiuxianEvents.exploreUpdated,
    FACILITY_UPDATED: xiuxianEvents.facilityUpdated,
    MARKET_UPDATED: xiuxianEvents.marketUpdated,
    RANKING_UPDATED: xiuxianEvents.rankingUpdated,
    WORLD_BOSS_UPDATED: xiuxianEvents.worldBossUpdated,
    CHAT_PRIVATE_UPDATED: xiuxianEvents.chatPrivateUpdated,
    CHAT_PRESENCE_UPDATED: xiuxianEvents.chatPresenceUpdated
  }
  return names[event.type as RealtimeEventType] || ''
}

const handleRealtimeEvent = async (event: RealtimeEvent) => {
  if (event.type === 'BATTLE_CHALLENGE_INVITE') {
    try {
      pendingChallenge.value = JSON.parse(event.message) as PlayerChallengeInvite
      showGlobalMessage(`${pendingChallenge.value.challengerName} 发起切磋邀请`)
    } catch {
      showGlobalMessage('收到一条切磋邀请')
    }
  }
  if (event.type === 'BATTLE_CHALLENGE_UPDATED') {
    if (event.resource && event.message === '切磋已开始') {
      await router.push({ path: '/battle', query: { room: event.resource } })
    } else if (event.message) {
      showGlobalMessage(event.message)
    }
  }
  if (event.type === 'PLAYER_UPDATED') {
    await refreshPlayerState()
  }
  const name = localEventName(event)
  if (name) {
    emitXiuxianEvent(name, event)
  }
  if (event.type === 'LONG_TASK_UPDATED') {
    void refreshLongTaskReminder(true)
  }
  if (event.type === 'CHAT_PRIVATE_UPDATED' && route.path !== '/chat') {
    unreadChat.value = true
  }
}

const respondChallenge = async (accepted: boolean) => {
  if (!pendingChallenge.value || respondingChallenge.value) return
  respondingChallenge.value = true
  const challengeId = pendingChallenge.value.challengeId
  try {
    const result = await api.respondPlayerChallenge(challengeId, accepted)
    pendingChallenge.value = null
    showGlobalMessage(result.message)
    if (accepted && result.room) {
      await router.push({ path: '/battle', query: { room: result.room.roomId } })
    }
  } catch (err) {
    showGlobalMessage(err instanceof Error ? err.message : '处理切磋邀请失败')
  } finally {
    respondingChallenge.value = false
  }
}

const closeChallengeModal = (show: boolean) => {
  if (show) return
  void respondChallenge(false)
}

const handlePlayerChallengeRequested = async (event: XiuxianCustomEvent<typeof xiuxianEvents.playerChallengeRequested>) => {
  const target = event.detail
  if (!target?.playerId || challengingPlayerId.value) return
  challengingPlayerId.value = target.playerId
  try {
    const result = await api.challengePlayer(target.playerId)
    showGlobalMessage(result.message)
    if (result.room) {
      await router.push({ path: '/battle', query: { room: result.room.roomId } })
    }
  } catch (err) {
    showGlobalMessage(err instanceof Error ? err.message : `向${target.nickname || '对方'}发起切磋失败`)
  } finally {
    challengingPlayerId.value = ''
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
  if (!event.ctrlKey || !event.shiftKey) return
  const key = event.key.toLowerCase()
  if (key === 'o') {
    event.preventDefault()
    applyTheme('office')
  }
  if (key === 'g') {
    event.preventDefault()
    applyTheme('game')
  }
  if (key === 'w') {
    event.preventDefault()
    applyTheme('work')
  }
}

const handleVisibilityChange = () => {
  if (document.visibilityState !== 'visible') return
  void refreshLongTaskReminder(true)
  void refreshPlayerState()
}

watch(() => route.path, (path) => {
  if (path === '/chat') {
    unreadChat.value = false
  }
})

onMounted(() => {
  applyTheme(readStoredTheme(), false)
  window.addEventListener('keydown', handleShortcut)
  document.addEventListener('visibilitychange', handleVisibilityChange)
  addXiuxianEventListener(xiuxianEvents.authExpired, handleAuthExpired)
  addXiuxianEventListener(xiuxianEvents.apiError, handleApiError)
  addXiuxianEventListener(xiuxianEvents.longTaskChanged, handleLongTaskChanged)
  addXiuxianEventListener(xiuxianEvents.playerChallengeRequested, handlePlayerChallengeRequested)
  if (authStore.token) {
    connectRealtime()
    refreshCodeLabels()
    void refreshClientConfig()
    playerStore.refreshPlayer().catch(() => {
      authStore.clear()
      playerStore.clearPlayer()
      readyLongTasks.value = []
      unreadChat.value = false
      disconnectRealtime()
    })
    refreshLongTaskReminder(false)
  }
  longTaskTimer = window.setInterval(() => {
    if (document.visibilityState === 'visible') {
      refreshLongTaskReminder(true)
    }
  }, LONG_TASK_POLL_INTERVAL_MS)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleShortcut)
  document.removeEventListener('visibilitychange', handleVisibilityChange)
  removeXiuxianEventListener(xiuxianEvents.authExpired, handleAuthExpired)
  removeXiuxianEventListener(xiuxianEvents.apiError, handleApiError)
  removeXiuxianEventListener(xiuxianEvents.longTaskChanged, handleLongTaskChanged)
  removeXiuxianEventListener(xiuxianEvents.playerChallengeRequested, handlePlayerChallengeRequested)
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
  <MainLayout v-else :theme="theme" :player="player" :ready-long-tasks="readyLongTasks" :unread-chat="unreadChat" @select-theme="applyTheme" @logout="logout">
    <RouterView v-slot="{ Component }">
      <Suspense>
        <component :is="Component" @profile-updated="updatePlayer" />
        <template #fallback>
          <div class="route-loading route-loading--panel" role="status">载入中...</div>
        </template>
      </Suspense>
    </RouterView>
    <PlayerGiftModal />
    <PlayerInspectModal />
    <Modal
      v-if="pendingChallenge"
      :show="true"
      title="切磋邀请"
      tag="斗法"
      @update:show="closeChallengeModal">
      <div class="flex-col gap-3">
        <div class="surface-note">
          <span class="text-label">挑战者</span>
          <strong class="text-value">{{ pendingChallenge.challengerName }}</strong>
          <span class="text-label">接受后双方进入同一斗法房间，未及时出招会按回合超时处理。</span>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" :disabled="respondingChallenge" @click="respondChallenge(false)">拒绝</button>
        <button class="btn btn-danger" type="button" :disabled="respondingChallenge" @click="respondChallenge(true)">
          {{ respondingChallenge ? '处理中' : '接受切磋' }}
        </button>
      </template>
    </Modal>
  </MainLayout>
</template>
