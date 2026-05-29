<script setup lang="ts">


const props = defineProps<{
  clickable?: boolean
  selected?: boolean
  showArrow?: boolean
  disabled?: boolean
}>()

const emit = defineEmits<{
  (e: 'click'): void
}>()

const onClick = () => {
  if (!props.disabled && props.clickable) {
    emit('click')
  }
}

const onKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    onClick()
  }
}
</script>

<template>
  <div
    class="list-item-wrapper"
    :class="{ 'is-clickable': clickable, 'is-selected': selected, 'is-disabled': disabled }"
    :role="clickable ? 'button' : undefined"
    :tabindex="clickable && !disabled ? 0 : undefined"
    @click="onClick"
    @keydown="onKeydown"
  >
    <div class="list-item-content">
      <slot></slot>
    </div>
    <div v-if="showArrow && clickable" class="list-item-arrow">&rarr;</div>
  </div>
</template>

<style scoped>
.list-item-wrapper {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  border: 1px solid var(--color-border);
  padding: 16px 20px;
  background: var(--color-surface);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border-radius: var(--radius-panel);
  transition: all var(--motion-fast);
}
.list-item-content {
  flex: 1;
}
.is-clickable {
  cursor: pointer;
}
.is-clickable:hover:not(.is-disabled) {
  border-color: var(--color-primary-soft);
  background: var(--color-surface-muted);
  transform: translateY(-2px);
  box-shadow: var(--shadow-hover);
}
.is-selected {
  background: linear-gradient(to right, color-mix(in srgb, var(--color-primary) 10%, transparent), transparent);
  border-color: var(--color-primary);
  box-shadow: 0 0 0 1px var(--color-primary);
}
.is-disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.list-item-arrow {
  font-size: 13px;
  color: var(--color-primary);
  opacity: 0;
  transition: all var(--motion-fast);
  transform: translateX(-8px);
  margin-left: 12px;
}
.is-clickable:hover:not(.is-disabled) .list-item-arrow {
  opacity: 1;
  transform: translateX(0);
}
</style>
