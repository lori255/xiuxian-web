<script setup lang="ts">


const props = defineProps<{
  error?: string
  narrowTitle?: string
}>()
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="split-view">
      <!-- 左侧 -->
      <aside class="split-pane-narrow text-flow">
        <template v-if="narrowTitle">
          <h2>{{ narrowTitle }}</h2>
          <hr />
        </template>
        <slot name="aside"></slot>
      </aside>

      <!-- 右侧 -->
      <main class="split-pane">
        <slot></slot>
      </main>
    </div>
  </div>
</template>
