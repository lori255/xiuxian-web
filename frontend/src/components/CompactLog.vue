<script setup lang="ts">
withDefaults(defineProps<{
  title: string
  messages: string[]
  emptyText?: string
  limit?: number
}>(), {
  emptyText: '暂无记录。',
  limit: 5
})
</script>

<template>
  <details class="compact-log">
    <summary class="compact-log__head">
      <span class="text-label">{{ title }}</span>
      <span class="tag">最近 {{ Math.min(messages.length, limit) }}</span>
    </summary>
    <div v-if="messages.length" class="compact-log__list">
      <div v-for="(message, index) in messages.slice(0, limit)" :key="`${index}:${message}`" class="text-row">
        <span class="text-label">·</span>
        <span>{{ message }}</span>
      </div>
    </div>
    <span v-else class="text-label">{{ emptyText }}</span>
  </details>
</template>
