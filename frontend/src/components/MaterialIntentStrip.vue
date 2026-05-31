<script setup lang="ts">
defineProps<{
  originLabel: string
  materialName: string
  description: string
}>()
</script>

<template>
  <div class="material-intent-strip">
    <div class="material-intent-strip__body">
      <span class="text-label">{{ originLabel }}</span>
      <strong>{{ materialName }}</strong>
      <small>{{ description }}</small>
    </div>
    <div class="material-intent-strip__actions">
      <slot />
    </div>
  </div>
</template>

<style scoped>
.material-intent-strip {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  padding: 10px 12px;
  border: 1px solid var(--color-primary-soft);
  border-radius: 8px;
  background: color-mix(in srgb, var(--color-primary) 7%, var(--color-surface));
}

.material-intent-strip__body {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.material-intent-strip strong,
.material-intent-strip small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.material-intent-strip strong {
  color: var(--color-text);
  font-size: 14px;
  font-weight: 650;
}

.material-intent-strip small {
  color: var(--color-muted);
  font-size: 12px;
}

.material-intent-strip__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}

@media (max-width: 760px) {
  .material-intent-strip {
    grid-template-columns: 1fr;
  }

  .material-intent-strip__actions {
    justify-content: flex-start;
  }

  .material-intent-strip strong,
  .material-intent-strip small {
    white-space: normal;
  }
}
</style>
