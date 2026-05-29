<script setup lang="ts">


const props = defineProps<{
  label: string
  value?: string | number
  valueColor?: string
}>()
</script>

<template>
  <div class="text-row justify-between">
    <span class="text-label">
      <slot name="label">{{ label }}</slot>
    </span>
    <span class="text-value" :style="valueColor ? `color: ${valueColor};` : ''">
      <slot>{{ value }}</slot>
    </span>
  </div>
</template>
