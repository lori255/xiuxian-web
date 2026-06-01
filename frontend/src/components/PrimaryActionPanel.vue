<script setup lang="ts">
const props = withDefaults(defineProps<{
  eyebrow: string
  title: string
  description: string
  chips?: string[]
  primaryAction: string
  busy?: boolean
  disabled?: boolean
}>(), {
  chips: () => [],
  busy: false,
  disabled: false
})

const emit = defineEmits<{
  primary: []
}>()
</script>

<template>
  <section class="primary-action-panel">
    <div class="primary-action-panel__head">
      <div class="primary-action-panel__meta">
        <span class="primary-action-panel__eyebrow">{{ eyebrow }}</span>
        <h2 class="primary-action-panel__title">{{ title }}</h2>
      </div>
      <div class="primary-action-panel__actions">
        <button
          class="btn btn-primary btn-small"
          type="button"
          :disabled="disabled || busy"
          @click="emit('primary')"
        >{{ busy ? '处理中…' : primaryAction }}</button>
        <slot name="actions" />
      </div>
    </div>

    <p v-if="description" class="primary-action-panel__desc">{{ description }}</p>

    <div v-if="chips.length" class="primary-action-panel__chips">
      <span
        v-for="(chip, i) in chips.slice(0, 3)"
        :key="i"
        class="tag"
        :class="i === 0 ? 'tag-primary' : ''"
      >{{ chip }}</span>
    </div>

    <slot name="after" />
  </section>
</template>

<style scoped>
.primary-action-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px 16px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-left: 3px solid var(--color-primary);
  border-radius: 8px;
  margin-bottom: 4px;
}

.primary-action-panel__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.primary-action-panel__meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.primary-action-panel__eyebrow {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-primary);
  letter-spacing: 0.5px;
}

.primary-action-panel__title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
  margin: 0;
  line-height: 1.3;
}

.primary-action-panel__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.primary-action-panel__desc {
  font-size: 13px;
  font-weight: 500;
  color: var(--ink-muted);
  line-height: 1.65;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  margin: 0;
}

.primary-action-panel__chips {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

</style>
