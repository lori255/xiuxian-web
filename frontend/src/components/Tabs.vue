<script setup lang="ts">


const props = defineProps<{
  tabs: { key: string; label: string }[]
  modelValue: string
  border?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()
</script>

<template>
  <div class="tabs" :style="border === false ? 'border: none;' : ''">
    <div v-for="tab in tabs" :key="tab.key"
         class="tab" :class="{ active: modelValue === tab.key }"
         @click="emit('update:modelValue', tab.key)">
      {{ tab.label }}
    </div>
  </div>
</template>
