<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref } from 'vue'
import { Gift, MessageCircle, ShieldCheck, Swords } from '@lucide/vue'
import { useRouter } from 'vue-router'
import type { ApiId } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { emitXiuxianEvent, xiuxianEvents } from '../utils/events'

const props = defineProps<{
  playerId: ApiId | number | null | undefined
  nickname: string
  block?: boolean
}>()

const router = useRouter()
const playerStore = usePlayerStore()
const open = ref(false)
const menuRef = ref<HTMLElement | null>(null)
const position = ref({ left: 0, top: 0 })
const targetName = computed(() => props.nickname || '未知修士')
const isSelf = computed(() => String(props.playerId || '') === String(playerStore.player.value?.id || ''))

const removeGlobalListeners = () => {
  window.removeEventListener('click', closeMenu)
  window.removeEventListener('contextmenu', closeMenu)
  window.removeEventListener('resize', closeMenu)
  window.removeEventListener('scroll', closeMenu, true)
  window.removeEventListener('keydown', handleKeydown)
}

const addGlobalListeners = () => {
  window.addEventListener('click', closeMenu)
  window.addEventListener('contextmenu', closeMenu)
  window.addEventListener('resize', closeMenu)
  window.addEventListener('scroll', closeMenu, true)
  window.addEventListener('keydown', handleKeydown)
}

function closeMenu() {
  open.value = false
  removeGlobalListeners()
}

const handleKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Escape') closeMenu()
}

const openMenu = async (event: MouseEvent) => {
  event.preventDefault()
  event.stopPropagation()
  if (!props.playerId || isSelf.value) {
    closeMenu()
    return
  }
  position.value = { left: event.clientX, top: event.clientY }
  open.value = true
  removeGlobalListeners()
  await nextTick()
  const rect = menuRef.value?.getBoundingClientRect()
  if (rect) {
    position.value = {
      left: Math.min(event.clientX, window.innerWidth - rect.width - 8),
      top: Math.min(event.clientY, window.innerHeight - rect.height - 8)
    }
  }
  addGlobalListeners()
}

const goChat = async (intent: 'chat' | 'gift') => {
  if (!props.playerId) return
  closeMenu()
  await router.push({
    path: '/chat',
    query: {
      playerId: String(props.playerId),
      nickname: targetName.value,
      intent
    }
  })
}

const challengePlayer = () => {
  if (!props.playerId) return
  closeMenu()
  emitXiuxianEvent(xiuxianEvents.playerChallengeRequested, {
    playerId: String(props.playerId),
    nickname: targetName.value
  })
}

const inspectPlayer = () => {
  if (!props.playerId) return
  closeMenu()
  emitXiuxianEvent(xiuxianEvents.playerInspectRequested, {
    playerId: String(props.playerId),
    nickname: targetName.value
  })
}

onBeforeUnmount(removeGlobalListeners)
</script>

<template>
  <span
    class="player-action-name"
    :class="{ 'player-action-name--self': isSelf, 'player-action-name--block': props.block }"
    :title="isSelf ? targetName : `${targetName} · 右键互动`"
    @contextmenu="openMenu"
  >
    <slot>{{ targetName }}</slot>
  </span>

  <Teleport to="body">
    <div
      v-if="open"
      ref="menuRef"
      class="player-context-menu"
      role="menu"
      :style="{ left: `${position.left}px`, top: `${position.top}px` }"
      @click.stop
      @contextmenu.prevent.stop
    >
      <div class="player-context-menu__head">
        <span class="text-label">互动</span>
        <strong>{{ targetName }}</strong>
      </div>
      <button type="button" role="menuitem" @click="inspectPlayer">
        <ShieldCheck :size="15" />
        <span>查看面板</span>
      </button>
      <button type="button" role="menuitem" @click="goChat('chat')">
        <MessageCircle :size="15" />
        <span>私聊</span>
      </button>
      <button type="button" role="menuitem" @click="goChat('gift')">
        <Gift :size="15" />
        <span>赠送物品</span>
      </button>
      <button type="button" role="menuitem" @click="challengePlayer">
        <Swords :size="15" />
        <span>切磋</span>
      </button>
    </div>
  </Teleport>
</template>

<style scoped>
.player-action-name {
  display: inline;
  color: inherit;
  cursor: context-menu;
  text-decoration: underline;
  text-decoration-color: transparent;
  text-decoration-thickness: 1px;
  text-underline-offset: 3px;
  transition: color var(--motion-fast), text-decoration-color var(--motion-fast);
}

.player-action-name:hover {
  color: var(--color-primary);
  text-decoration-color: color-mix(in srgb, var(--color-primary) 42%, transparent);
}

.player-action-name--self {
  cursor: default;
  text-decoration: none;
}

.player-action-name--block {
  display: contents;
}

.player-context-menu {
  position: fixed;
  z-index: 900;
  width: 168px;
  padding: 6px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
  box-shadow: var(--shadow-panel);
}

.player-context-menu__head {
  display: grid;
  gap: 2px;
  min-width: 0;
  padding: 7px 8px 8px;
  border-bottom: 1px solid var(--color-border);
}

.player-context-menu__head strong {
  overflow: hidden;
  color: var(--color-text);
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.player-context-menu button {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 8px;
  padding: 8px;
  border: 0;
  border-radius: 6px;
  color: var(--color-text);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-size: 13px;
  text-align: left;
}

.player-context-menu button:hover {
  color: var(--color-primary);
  background: var(--color-surface-muted);
}
</style>
