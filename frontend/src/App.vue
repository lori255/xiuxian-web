<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import MainLayout from './layouts/MainLayout.vue'
import { api, authStore, type PlayerProfile } from './services/api'

type ThemeName = 'work' | 'game'

const theme = ref<ThemeName>('work')
const route = useRoute()
const player = ref<PlayerProfile | null>(null)
const isLoginRoute = computed(() => route.name === 'login')

const applyTheme = (nextTheme: ThemeName) => {
  theme.value = nextTheme
  document.documentElement.dataset.theme = nextTheme
}

const toggleTheme = () => {
  applyTheme(theme.value === 'work' ? 'game' : 'work')
}

const logout = () => {
  authStore.clear()
  player.value = null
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
  if (authStore.token) {
    api.me().then((profile) => {
      player.value = profile
    }).catch(() => {
      authStore.clear()
      player.value = null
    })
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleShortcut)
})
</script>

<template>
  <RouterView v-if="isLoginRoute" @authenticated="player = $event" />
  <MainLayout v-else :theme="theme" :player="player" @toggle-theme="toggleTheme" @logout="logout">
    <RouterView @profile-updated="player = $event" />
  </MainLayout>
</template>
