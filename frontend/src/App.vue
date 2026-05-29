<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterView } from 'vue-router'
import MainLayout from './layouts/MainLayout.vue'

type ThemeName = 'work' | 'game'

const theme = ref<ThemeName>('work')

const applyTheme = (nextTheme: ThemeName) => {
  theme.value = nextTheme
  document.documentElement.dataset.theme = nextTheme
}

const toggleTheme = () => {
  applyTheme(theme.value === 'work' ? 'game' : 'work')
}

const handleShortcut = (event: KeyboardEvent) => {
  if (event.ctrlKey && event.shiftKey && event.key.toLowerCase() === 'g') {
    event.preventDefault()
    toggleTheme()
  }
}

onMounted(() => {
  applyTheme('work')
  window.addEventListener('keydown', handleShortcut)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleShortcut)
})
</script>

<template>
  <MainLayout :theme="theme" @toggle-theme="toggleTheme">
    <RouterView />
  </MainLayout>
</template>
