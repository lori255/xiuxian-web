<script setup lang="ts">
import { X } from '@lucide/vue'

withDefaults(defineProps<{
  show: boolean
  title: string
  eyebrow?: string
}>(), {
  eyebrow: ''
})

const emit = defineEmits<{
  close: []
}>()
</script>

<template>
  <Teleport to="body">
    <div v-if="show" class="side-drawer-layer" @click.self="emit('close')">
      <aside class="side-drawer" role="dialog" aria-modal="true" :aria-label="title">
        <header class="side-drawer__head">
          <div>
            <span v-if="eyebrow" class="text-label">{{ eyebrow }}</span>
            <h2>{{ title }}</h2>
          </div>
          <button class="icon-button" type="button" title="关闭" @click="emit('close')">
            <X :size="18" />
          </button>
        </header>

        <div class="side-drawer__body">
          <slot />
        </div>

        <footer v-if="$slots.footer" class="side-drawer__footer">
          <slot name="footer" />
        </footer>
      </aside>
    </div>
  </Teleport>
</template>

<style scoped>
.side-drawer-layer {
  position: fixed;
  inset: 0;
  z-index: 1200;
  display: flex;
  justify-content: flex-end;
  background: color-mix(in srgb, var(--color-bg) 42%, transparent);
}

.side-drawer {
  display: flex;
  width: min(560px, calc(100vw - 20px));
  height: 100dvh;
  min-width: 0;
  flex-direction: column;
  border-left: 1px solid var(--color-border);
  background: var(--color-surface);
  box-sizing: border-box;
  box-shadow: -18px 0 42px rgba(15, 23, 42, 0.16);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
}

.side-drawer__head,
.side-drawer__footer {
  flex: 0 0 auto;
  padding: 14px 16px;
  border-bottom: 1px solid var(--color-border);
}

.side-drawer__head {
  position: sticky;
  top: 0;
  z-index: 1;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding-top: max(14px, env(safe-area-inset-top));
  background: var(--color-surface);
}

.side-drawer__head h2 {
  margin-top: 3px;
  font-size: 18px;
  font-weight: 650;
}

.side-drawer__body {
  flex: 1;
  min-height: 0;
  overscroll-behavior: contain;
  overflow-y: auto;
  padding: 14px 16px 18px;
}

.side-drawer__footer {
  border-top: 1px solid var(--color-border);
  border-bottom: 0;
}
</style>
