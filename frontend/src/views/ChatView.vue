<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { Gift, Inbox, MessageSquare, RefreshCcw, Search, Send, Users } from '@lucide/vue'
import { useRoute, useRouter } from 'vue-router'
import PlayerActionName from '../components/PlayerActionName.vue'
import { api, type ChatContact, type ChatMessage } from '../services/api'
import { subscribeChat } from '../services/battleSocket'
import { addXiuxianEventListener, emitXiuxianEvent, removeXiuxianEventListener, xiuxianEvents, type XiuxianCustomEvent } from '../utils/events'
import { usePlayerStore } from '../stores/player'
import { formatRealmWithLevel } from '../utils/format'

type ChatMode = 'HALL' | 'PRIVATE'

const activeMode = ref<ChatMode>('HALL')
const hallMessages = ref<ChatMessage[]>([])
const privateMessages = ref<ChatMessage[]>([])
const hallUsers = ref<ChatContact[]>([])
const privateContacts = ref<ChatContact[]>([])
const selectedContact = ref<ChatContact | null>(null)
const hallDraft = ref('')
const privateDraft = ref('')
const contactQuery = ref('')
const loading = ref(false)
const sending = ref(false)
const error = ref('')
const messageFeed = ref<HTMLElement | null>(null)
const playerStore = usePlayerStore()
const route = useRoute()
const router = useRouter()
let unsubscribeChat: (() => void) | undefined

const activeMessages = computed(() => activeMode.value === 'HALL' ? hallMessages.value : privateMessages.value)
const sidebarContacts = computed(() => {
  const source = activeMode.value === 'HALL' ? hallUsers.value : privateContacts.value
  const keyword = contactQuery.value.trim().toLowerCase()
  if (activeMode.value !== 'HALL' || !keyword) return source
  return source.filter(contact => contact.nickname.toLowerCase().includes(keyword) || contact.username.toLowerCase().includes(keyword))
})
const canSendHall = computed(() => hallDraft.value.trim().length > 0 && !sending.value)
const canSendPrivate = computed(() => Boolean(selectedContact.value) && !sending.value && privateDraft.value.trim().length > 0)

const scrollToBottom = async () => {
  await nextTick()
  if (messageFeed.value) {
    messageFeed.value.scrollTop = messageFeed.value.scrollHeight
  }
}

const sortMessages = (messages: ChatMessage[]) => messages.sort((left, right) => new Date(left.createdAt).getTime() - new Date(right.createdAt).getTime())

const pushMessage = (target: ChatMessage[], message: ChatMessage) => {
  if (target.some(item => String(item.id) === String(message.id))) return
  target.push(message)
  sortMessages(target)
  void scrollToBottom()
}

const loadHall = async () => {
  hallMessages.value = await api.chatHall()
  void scrollToBottom()
}

const loadHallUsers = async () => {
  hallUsers.value = await api.chatHallUsers()
}

const loadPrivateContacts = async () => {
  privateContacts.value = await api.chatConversations(contactQuery.value)
  if (selectedContact.value) {
    const refreshed = privateContacts.value.find(contact => String(contact.playerId) === String(selectedContact.value?.playerId))
    if (refreshed) selectedContact.value = refreshed
  }
}

const loadPrivate = async () => {
  if (!selectedContact.value) {
    privateMessages.value = []
    return
  }
  privateMessages.value = await api.chatPrivate(selectedContact.value.playerId)
  void scrollToBottom()
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    await Promise.all([loadHall(), loadHallUsers(), loadPrivateContacts()])
  } catch (err) {
    error.value = err instanceof Error ? err.message : '聊天加载失败'
  } finally {
    loading.value = false
  }
}

const selectContact = async (contact: ChatContact) => {
  selectedContact.value = contact
  activeMode.value = 'PRIVATE'
  error.value = ''
  try {
    await loadPrivate()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '私聊加载失败'
  }
}

const searchContacts = async () => {
  error.value = ''
  try {
    if (activeMode.value === 'PRIVATE') {
      await loadPrivateContacts()
    } else {
      await loadHallUsers()
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '联系人加载失败'
  }
}

const refreshActiveMessages = async () => {
  loading.value = true
  error.value = ''
  try {
    if (activeMode.value === 'HALL') {
      await loadHall()
    } else {
      await loadPrivate()
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '聊天刷新失败'
  } finally {
    loading.value = false
  }
}

const sendHall = async () => {
  if (!canSendHall.value) return
  sending.value = true
  error.value = ''
  try {
    const sent = await api.sendHallChat(hallDraft.value.trim())
    hallDraft.value = ''
    pushMessage(hallMessages.value, sent)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '大厅发言失败'
  } finally {
    sending.value = false
  }
}

const sendPrivate = async () => {
  if (!canSendPrivate.value || !selectedContact.value) return
  sending.value = true
  error.value = ''
  try {
    const sent = await api.sendPrivateChat(selectedContact.value.playerId, privateDraft.value.trim())
    privateDraft.value = ''
    pushMessage(privateMessages.value, sent)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '私聊发送失败'
  } finally {
    sending.value = false
  }
}

const queryString = (value: unknown) => {
  if (Array.isArray(value)) return value[0] ? String(value[0]) : ''
  return value ? String(value) : ''
}

const applyRouteTarget = async () => {
  const playerId = queryString(route.query.playerId)
  if (!playerId || String(playerStore.player.value?.id || '') === playerId) return
  const nickname = queryString(route.query.nickname) || '未知修士'
  selectedContact.value = {
    playerId,
    username: '',
    nickname,
    realm: '',
    realmLevel: 0,
    online: false,
    lastMessage: '',
    lastMessageAt: null,
    unread: false
  }
  activeMode.value = 'PRIVATE'
  contactQuery.value = ''
  const intent = queryString(route.query.intent)
  try {
    await Promise.all([loadPrivate(), loadPrivateContacts()])
    if (intent === 'gift') {
      emitXiuxianEvent(xiuxianEvents.playerGiftRequested, { playerId, nickname })
      await router.replace({ path: '/chat', query: { playerId, nickname, intent: 'chat' } })
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '私聊加载失败'
  }
}

const handleHallSocket = (message: ChatMessage) => {
  pushMessage(hallMessages.value, message)
}

const involvesSelectedContact = (message: ChatMessage) => {
  if (!selectedContact.value) return false
  const id = String(selectedContact.value.playerId)
  return String(message.senderPlayerId) === id || String(message.receiverPlayerId) === id
}

const handlePrivateSocket = (message: ChatMessage) => {
  if (involvesSelectedContact(message)) {
    pushMessage(privateMessages.value, message)
  }
  void loadPrivateContacts()
}

const handleChatGiftSent = (event: XiuxianCustomEvent<typeof xiuxianEvents.chatGiftSent>) => {
  const message = event.detail
  if (involvesSelectedContact(message)) {
    pushMessage(privateMessages.value, message)
  }
  void loadPrivateContacts()
}

const handleChatPresence = (_event?: XiuxianCustomEvent<typeof xiuxianEvents.chatPresenceUpdated>) => {
  void loadHallUsers()
  void loadPrivateContacts()
}

const formatTime = (value: string) => new Intl.DateTimeFormat('zh-CN', {
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit'
}).format(new Date(value))

const isMine = (message: ChatMessage) => String(message.senderPlayerId) === String(playerStore.player.value?.id || '')

const formatLastTime = (value: string | null) => {
  if (!value) return ''
  return new Intl.DateTimeFormat('zh-CN', { hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const sidebarTitle = computed(() => activeMode.value === 'HALL' ? `大厅人员 · ${sidebarContacts.value.length}` : `私聊 · ${sidebarContacts.value.length}`)

const handleComposerKeydown = (event: KeyboardEvent, send: () => Promise<void>) => {
  if (event.key !== 'Enter') return
  if (event.altKey || event.ctrlKey) return
  event.preventDefault()
  void send()
}

watch(activeMode, () => {
  contactQuery.value = ''
  if (activeMode.value === 'HALL') {
    void loadHallUsers()
  } else {
    void loadPrivateContacts()
  }
  void scrollToBottom()
})

watch(() => [route.query.playerId, route.query.nickname, route.query.intent], () => {
  void applyRouteTarget()
})

onMounted(() => {
  void load().then(() => applyRouteTarget())
  unsubscribeChat = subscribeChat(handleHallSocket, handlePrivateSocket)
  addXiuxianEventListener(xiuxianEvents.chatPresenceUpdated, handleChatPresence)
  addXiuxianEventListener(xiuxianEvents.chatGiftSent, handleChatGiftSent)
})

onBeforeUnmount(() => {
  if (unsubscribeChat) {
    unsubscribeChat()
  }
  removeXiuxianEventListener(xiuxianEvents.chatPresenceUpdated, handleChatPresence)
  removeXiuxianEventListener(xiuxianEvents.chatGiftSent, handleChatGiftSent)
})
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <section class="chat-page">
      <aside class="chat-sidebar">
        <div class="chat-mode-tabs" role="tablist" aria-label="聊天频道">
          <button class="chat-mode" :class="{ active: activeMode === 'HALL' }" type="button" @click="activeMode = 'HALL'">
            <MessageSquare :size="17" />
            <span>大厅</span>
          </button>
          <button class="chat-mode" :class="{ active: activeMode === 'PRIVATE' }" type="button" @click="activeMode = 'PRIVATE'">
            <Inbox :size="17" />
            <span>私聊</span>
          </button>
        </div>

        <div class="chat-search">
          <Search :size="16" />
          <input v-model="contactQuery" type="search" :placeholder="activeMode === 'HALL' ? '筛选大厅人员' : '搜索修士或会话'" @keydown.enter.prevent="searchContacts" />
          <button class="icon-button" type="button" title="搜索" @click="searchContacts">
            <RefreshCcw :size="15" />
          </button>
        </div>

        <div class="chat-sidebar-title">
          <strong>{{ sidebarTitle }}</strong>
        </div>

        <div class="chat-contact-list scroll-area">
          <button
            v-for="contact in sidebarContacts"
            :key="contact.playerId"
            class="chat-contact"
            :class="{ active: String(selectedContact?.playerId) === String(contact.playerId) }"
            type="button"
            @click="activeMode === 'PRIVATE' ? selectContact(contact) : undefined"
          >
            <PlayerActionName :player-id="contact.playerId" :nickname="contact.nickname" block>
              <span class="chat-avatar" :class="{ online: contact.online }">{{ contact.nickname.slice(0, 1) }}</span>
              <span class="chat-contact__text">
                <span class="chat-contact__line">
                  <strong>{{ contact.nickname }}</strong>
                  <small v-if="contact.online" class="chat-online">在线</small>
                  <small v-else>离线</small>
                </span>
                <small v-if="activeMode === 'HALL'">{{ formatRealmWithLevel(contact.realm, contact.realmLevel) }}</small>
                <small v-else class="chat-last">{{ contact.lastMessage || formatRealmWithLevel(contact.realm, contact.realmLevel) }}</small>
              </span>
              <span v-if="activeMode === 'PRIVATE'" class="chat-contact__time">
                {{ formatLastTime(contact.lastMessageAt) }}
              </span>
            </PlayerActionName>
          </button>

          <div v-if="sidebarContacts.length === 0" class="chat-empty chat-empty--compact">
            <Users :size="18" />
            <span>{{ loading ? '载入中' : (activeMode === 'HALL' ? '大厅暂无人员' : '暂无私聊') }}</span>
          </div>
        </div>
      </aside>

      <main class="chat-main">
        <header class="chat-header">
          <div>
            <span class="text-label">{{ activeMode === 'HALL' ? '公共频道' : '私密传音' }}</span>
            <strong v-if="activeMode === 'HALL'">大厅聊天</strong>
            <strong v-else-if="selectedContact">
              <PlayerActionName :player-id="selectedContact.playerId" :nickname="selectedContact.nickname" />
            </strong>
            <strong v-else>选择修士</strong>
          </div>
          <button class="icon-button" type="button" title="刷新" :disabled="loading" @click="refreshActiveMessages">
            <RefreshCcw :size="18" />
          </button>
        </header>

        <div ref="messageFeed" class="chat-feed scroll-area">
          <article
            v-for="message in activeMessages"
            :key="message.id"
            class="chat-message"
            :class="{ mine: isMine(message), gift: message.giftQuantity > 0 }"
          >
            <div class="chat-message__meta">
              <strong>
                <template v-if="message.channelType === 'PRIVATE'">
                  <span v-if="isMine(message)">你</span>
                  <PlayerActionName v-else :player-id="message.senderPlayerId" :nickname="message.senderName" />
                </template>
                <PlayerActionName v-else :player-id="message.senderPlayerId" :nickname="message.senderName" />
              </strong>
              <span>{{ formatTime(message.createdAt) }}</span>
            </div>
            <p v-if="message.content">{{ message.content }}</p>
            <div v-if="message.giftQuantity > 0" class="chat-gift">
              <Gift :size="16" />
              <span>{{ message.giftItemName }} x{{ message.giftQuantity }}</span>
            </div>
          </article>

          <div v-if="activeMessages.length === 0" class="chat-empty">
            <MessageSquare :size="22" />
            <strong>{{ loading ? '载入消息中' : '还没有消息' }}</strong>
          </div>
        </div>

        <footer v-if="activeMode === 'HALL'" class="chat-composer">
          <textarea v-model="hallDraft" rows="2" maxlength="500" placeholder="输入大厅消息" @keydown="handleComposerKeydown($event, sendHall)"></textarea>
          <button class="btn btn-primary" type="button" :disabled="!canSendHall" @click="sendHall">
            <Send :size="16" />
            发送
          </button>
        </footer>

        <footer v-else class="chat-composer">
          <textarea v-model="privateDraft" rows="2" maxlength="500" :placeholder="selectedContact ? '输入私聊消息' : '先选择私聊对象'" :disabled="!selectedContact" @keydown="handleComposerKeydown($event, sendPrivate)"></textarea>
          <button class="btn btn-primary" type="button" :disabled="!canSendPrivate" @click="sendPrivate">
            <Send :size="16" />
            发送
          </button>
        </footer>
      </main>
    </section>
  </div>
</template>

<style scoped>
.chat-page {
  display: grid;
  grid-template-columns: minmax(240px, 280px) minmax(0, 1fr);
  gap: 12px;
  height: 100%;
  min-height: 0;
}

.chat-sidebar,
.chat-main {
  min-height: 0;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.chat-sidebar {
  display: grid;
  grid-template-rows: auto auto auto minmax(0, 1fr);
  gap: 10px;
  min-width: 0;
  padding: 10px;
  overflow: hidden;
}

.chat-sidebar > * {
  width: 100%;
  max-width: 100%;
  min-width: 0;
  justify-self: stretch;
}

.chat-mode-tabs,
.chat-search,
.chat-header,
.chat-composer {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chat-mode-tabs {
  padding: 3px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.chat-mode {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-width: 0;
  flex: 1;
  height: 34px;
  border: 0;
  border-radius: 6px;
  color: var(--color-muted);
  background: transparent;
  cursor: pointer;
}

.chat-mode span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-mode.active {
  color: var(--color-primary);
  background: var(--color-surface);
  box-shadow: var(--shadow-soft);
}

.chat-search {
  height: 38px;
  padding: 0 6px 0 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.chat-search input {
  min-width: 0;
  flex: 1;
  border: 0;
  background: transparent;
}

.chat-sidebar-title {
  display: flex;
  min-width: 0;
  align-items: center;
  justify-content: space-between;
  color: var(--color-text);
  font-size: 13px;
}

.chat-sidebar-title strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-contact-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-height: 0;
  overflow-x: hidden;
  padding-right: 0;
}

.chat-contact {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 48px;
  padding: 8px;
  border: 1px solid transparent;
  border-radius: 8px;
  color: var(--color-text);
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.chat-contact:hover,
.chat-contact.active {
  border-color: var(--color-border);
  background: var(--color-surface-muted);
}

.chat-avatar {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 8px;
  color: var(--color-primary);
  background: var(--color-primary-soft);
  flex: 0 0 auto;
  font-weight: 700;
}

.chat-avatar.online::after {
  position: absolute;
  right: -1px;
  bottom: -1px;
  width: 9px;
  height: 9px;
  border: 2px solid var(--color-surface);
  border-radius: 999px;
  background: var(--color-success);
  content: "";
}

.chat-contact__text {
  display: grid;
  min-width: 0;
  gap: 2px;
  flex: 1;
}

.chat-contact__line {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 6px;
}

.chat-contact strong,
.chat-contact small,
.chat-contact__time {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-contact small,
.chat-contact__time {
  color: var(--color-muted);
  font-size: 12px;
}

.chat-contact__line strong {
  flex: 1;
}

.chat-online {
  color: var(--color-success) !important;
}

.chat-last {
  max-width: 100%;
}

.chat-contact__time {
  flex: 0 0 auto;
  max-width: 44px;
  text-align: right;
}

.chat-main {
  display: grid;
  grid-template-rows: auto minmax(0, 1fr) auto;
}

.chat-header {
  justify-content: space-between;
  padding: 12px;
  border-bottom: 1px solid var(--color-border);
}

.chat-header > div {
  display: grid;
  gap: 2px;
  min-width: 0;
}

.chat-header strong {
  overflow: hidden;
  color: var(--color-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-feed {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 0;
  padding: 12px;
}

.chat-message {
  width: fit-content;
  max-width: min(680px, 82%);
  padding: 9px 11px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.chat-message.mine {
  align-self: flex-end;
  border-color: color-mix(in srgb, var(--color-primary) 36%, var(--color-border));
  background: var(--color-primary-soft);
}

.chat-message__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  color: var(--color-muted);
  font-size: 12px;
}

.chat-message__meta strong {
  min-width: 0;
  overflow: hidden;
  color: var(--color-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-message p {
  margin: 6px 0 0;
  overflow-wrap: anywhere;
  line-height: 1.55;
}

.chat-gift {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 7px;
  padding: 5px 8px;
  border: 1px solid color-mix(in srgb, var(--color-warning) 42%, var(--color-border));
  border-radius: 6px;
  color: var(--color-warning);
  background: color-mix(in srgb, var(--color-warning) 10%, transparent);
  font-size: 12px;
}

.chat-composer {
  align-items: stretch;
  padding: 10px;
  border-top: 1px solid var(--color-border);
  background: var(--color-surface-muted);
}

.chat-composer textarea {
  min-width: 0;
  min-height: 44px;
  flex: 1;
  resize: none;
}

.chat-composer .btn {
  flex: 0 0 auto;
}

.chat-empty {
  display: flex;
  min-height: 180px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--color-muted);
  text-align: center;
}

.chat-empty strong {
  color: var(--color-text);
}

.chat-empty--compact {
  min-height: 110px;
  font-size: 12px;
}

@media (max-width: 900px) {
  .chat-page {
    grid-template-columns: 1fr;
    grid-template-rows: auto minmax(0, 1fr);
  }

  .chat-sidebar {
    max-height: 250px;
  }

  .chat-composer {
    grid-template-columns: 1fr;
  }
}
</style>
