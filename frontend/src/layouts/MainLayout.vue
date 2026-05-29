<script setup lang="ts">
import { computed } from 'vue'
import { Backpack, Bell, History, IdCard, LayoutDashboard, LogOut, Map, MoonStar, RefreshCcw, ShieldCheck, Sparkles, Swords } from '@lucide/vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import type { PlayerProfile } from '../services/api'

const props = defineProps<{
  theme: 'work' | 'game'
  player: PlayerProfile | null
}>()

const emit = defineEmits<{
  'toggle-theme': []
  logout: []
}>()

const route = useRoute()
const router = useRouter()
const title = computed(() => (typeof route.meta.title === 'string' ? route.meta.title : '数据看板'))

const logout = async () => {
  emit('logout')
  await router.push('/login')
}
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <Sparkles :size="20" />
        <span>修仙纪事</span>
      </div>

      <nav class="nav-list" aria-label="主导航">
        <RouterLink class="nav-item" to="/">
          <LayoutDashboard :size="18" />
          <span>洞府</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/character">
          <IdCard :size="18" />
          <span>角色</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/explore">
          <Map :size="18" />
          <span>探索</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/inventory">
          <Backpack :size="18" />
          <span>背包</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/battle">
          <Swords :size="18" />
          <span>战斗</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/records">
          <History :size="18" />
          <span>记录</span>
        </RouterLink>
      </nav>

      <div class="sidebar-footer">
        <ShieldCheck :size="16" />
        <div class="login-state">
          <strong>{{ props.player?.nickname || '未登录' }}</strong>
          <span>{{ props.player ? `${props.player.realm} ${props.player.realmLevel} 层` : '请先登录' }}</span>
        </div>
        <button v-if="props.player" class="icon-button" type="button" title="退出登录" @click="logout">
          <LogOut :size="16" />
        </button>
      </div>
    </aside>

    <div class="main-column">
      <header class="topbar">
        <div>
          <p class="eyebrow">Xiuxian World</p>
          <h1>{{ title }}</h1>
        </div>

        <div class="topbar-actions">
          <div class="runtime-pill">
            <span />
            <strong>实时联通</strong>
          </div>
          <button class="icon-button" type="button" title="刷新">
            <RefreshCcw :size="18" />
          </button>
          <button class="icon-button" type="button" title="通知">
            <Bell :size="18" />
          </button>
          <button class="theme-toggle" type="button" title="切换主题" @click="emit('toggle-theme')">
            <MoonStar :size="17" />
            <span>{{ props.theme === 'work' ? '摸鱼' : '华丽' }}</span>
          </button>
        </div>
      </header>

      <main class="content">
        <slot />
      </main>
    </div>
  </div>
</template>
