<script setup lang="ts">
withDefaults(defineProps<{
  title: string
  messages: string[]
  emptyText?: string
  limit?: number
  open?: boolean
}>(), {
  emptyText: '暂无记录。',
  limit: 5,
  open: false
})
</script>

<template>
  <section class="compact-log" :class="{ 'compact-log--open': open }">
    <header class="compact-log__head">
      <span class="text-label">{{ title }}</span>
      <span class="tag">最近 {{ Math.min(messages.length, limit) }}</span>
    </header>
    <div v-if="messages.length" class="compact-log__list">
      <div v-for="(message, index) in messages.slice(0, limit)" :key="`${index}:${message}`" class="text-row">
        <span class="text-label">·</span>
        <span>{{ message }}</span>
      </div>
    </div>
    <span v-else class="text-label">{{ emptyText }}</span>
  </section>
</template>
