<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { Gift, Send } from '@lucide/vue'
import Modal from './Modal.vue'
import { api, type InventoryItem } from '../services/api'
import {
  addXiuxianEventListener,
  emitXiuxianEvent,
  removeXiuxianEventListener,
  xiuxianEvents,
  type XiuxianCustomEvent
} from '../utils/events'

const show = ref(false)
const loading = ref(false)
const sending = ref(false)
const error = ref('')
const inventory = ref<InventoryItem[]>([])
const target = ref<{ playerId: string; nickname: string } | null>(null)
const selectedTemplateId = ref('')
const quantity = ref(1)

const giftItems = computed(() => inventory.value.filter(item => item.quantity > 0))
const selectedItem = computed(() => giftItems.value.find(item => String(item.templateId) === selectedTemplateId.value) || null)
const canSend = computed(() => Boolean(target.value && selectedItem.value && quantity.value > 0 && !sending.value))

const loadInventory = async () => {
  loading.value = true
  error.value = ''
  try {
    inventory.value = await api.inventory()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '背包加载失败'
  } finally {
    loading.value = false
  }
}

const openGiftModal = (event: XiuxianCustomEvent<typeof xiuxianEvents.playerGiftRequested>) => {
  target.value = event.detail
  selectedTemplateId.value = ''
  quantity.value = 1
  error.value = ''
  show.value = true
  void loadInventory()
}

const close = () => {
  show.value = false
}

const sendGift = async () => {
  if (!canSend.value || !target.value || !selectedItem.value) return
  sending.value = true
  error.value = ''
  try {
    const sent = await api.sendPrivateChat(target.value.playerId, '', selectedItem.value.templateId, quantity.value)
    emitXiuxianEvent(xiuxianEvents.chatGiftSent, sent)
    emitXiuxianEvent(xiuxianEvents.inventoryUpdated, undefined)
    show.value = false
  } catch (err) {
    error.value = err instanceof Error ? err.message : '赠送失败'
  } finally {
    sending.value = false
  }
}

watch(selectedItem, (item) => {
  if (!item) {
    quantity.value = 1
    return
  }
  quantity.value = Math.min(Math.max(1, quantity.value), item.quantity)
})

addXiuxianEventListener(xiuxianEvents.playerGiftRequested, openGiftModal)

onBeforeUnmount(() => {
  removeXiuxianEventListener(xiuxianEvents.playerGiftRequested, openGiftModal)
})
</script>

<template>
  <Modal v-model:show="show" title="赠送物品" :tag="target?.nickname">
    <form class="gift-modal-form" @submit.prevent="sendGift">
      <div v-if="error" class="global-toast">{{ error }}</div>

      <label>
        <span class="text-label">物品</span>
        <select v-model="selectedTemplateId" :disabled="loading || giftItems.length === 0">
          <option value="">{{ loading ? '载入中' : '选择物品' }}</option>
          <option v-for="item in giftItems" :key="item.templateId" :value="String(item.templateId)">
            {{ item.name }} x{{ item.quantity }}
          </option>
        </select>
      </label>

      <label>
        <span class="text-label">数量</span>
        <input v-model.number="quantity" type="number" min="1" :max="selectedItem?.quantity || 1" :disabled="!selectedItem" />
      </label>

      <div class="gift-modal-preview">
        <Gift :size="18" />
        <span>{{ selectedItem ? `${selectedItem.name} x${quantity}` : '未选择物品' }}</span>
      </div>
    </form>

    <template #footer>
      <button class="btn btn-ghost" type="button" :disabled="sending" @click="close">取消</button>
      <button class="btn btn-primary" type="button" :disabled="!canSend" @click="sendGift">
        <Send :size="16" />
        赠送
      </button>
    </template>
  </Modal>
</template>

<style scoped>
.gift-modal-form {
  display: grid;
  gap: 12px;
}

.gift-modal-form label {
  display: grid;
  gap: 5px;
}

.gift-modal-form select,
.gift-modal-form input {
  width: 100%;
}

.gift-modal-preview {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  border: 1px solid color-mix(in srgb, var(--color-warning) 32%, var(--color-border));
  border-radius: 8px;
  color: var(--color-warning);
  background: color-mix(in srgb, var(--color-warning) 9%, transparent);
  font-size: 13px;
}
</style>
