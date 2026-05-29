<script setup lang="ts">


const props = defineProps<{
  show: boolean
  title?: string
  tag?: string
}>()

const emit = defineEmits<{
  (e: 'update:show', value: boolean): void
}>()

const close = () => emit('update:show', false)
</script>

<template>
  <div v-if="show" class="modal-backdrop" @click.self="close">
    <div class="modal-panel text-flow">
      <div v-if="title" class="flex-row items-center justify-between" style="margin-bottom: 16px;">
        <h2>{{ title }}</h2>
        <span v-if="tag" class="tag tag-primary">{{ tag }}</span>
      </div>
      <hr v-if="title" style="margin-top: 0;" />

      <slot></slot>

      <div v-if="$slots.footer" class="flex-row gap-2 justify-end" style="margin-top: 24px;">
        <slot name="footer"></slot>
      </div>
    </div>
  </div>
</template>
