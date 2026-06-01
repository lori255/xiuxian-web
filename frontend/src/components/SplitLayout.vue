<script setup lang="ts">
defineProps<{
  error?: string
  narrowTitle?: string
}>()
</script>

<template>
  <div class="page">
    <div v-if="error" class="page-error">{{ error }}</div>
    <aside class="page-aside">
      <div v-if="narrowTitle" class="aside-title">{{ narrowTitle }}</div>
      <slot name="aside" />
    </aside>
    <main class="page-main">
      <slot />
    </main>
  </div>
</template>

<style scoped>
.page {
  display: grid;
  grid-template-columns: 240px 1fr;
  height: 100%;
  overflow: hidden;
}

.page-error {
  position: fixed;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  background: var(--color-danger);
  color: #fff;
  padding: 8px 18px;
  border-radius: 6px;
  font-size: 13px;
  z-index: 200;
  pointer-events: none;
}

.page-aside {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 20px 16px;
  border-right: 1px solid var(--color-border);
  overflow-y: auto;
  background: var(--color-bg-accent);
}

.aside-title {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-muted);
  letter-spacing: 0.8px;
  text-transform: uppercase;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--color-border);
}

.page-main {
  min-width: 0;
  overflow-y: auto;
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

@media (max-width: 700px) {
  .page {
    grid-template-columns: 1fr;
    height: auto;
    overflow: visible;
  }
  .page-aside {
    border-right: none;
    border-bottom: 1px solid var(--color-border);
    overflow-y: visible;
  }
  .page-main {
    overflow-y: visible;
  }
}
</style>
