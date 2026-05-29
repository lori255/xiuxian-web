<script setup lang="ts">
import { computed } from 'vue'
import { Award, Backpack, Bell, BookOpenText, Clock3, History, Home, IdCard, LayoutDashboard, LogOut, Map, MoonStar, Newspaper, RefreshCcw, ShieldCheck, Sparkles, Store, Swords, Trophy, UsersRound } from '@lucide/vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import type { PlayerProfile } from '../services/api'
import { formatRealmWithLevel } from '../utils/format'

const props = defineProps<{
  theme: 'work' | 'game'
  player: PlayerProfile | null
  readyLongTaskCount: number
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

const openNotifications = async () => {
  if (props.readyLongTaskCount > 0) {
    await router.push('/long-tasks')
  }
}

const refreshPage = () => {
  window.location.reload()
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
        <RouterLink class="nav-item" to="/skills">
          <BookOpenText :size="18" />
          <span>功法</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/battle">
          <Swords :size="18" />
          <span>战斗</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/records">
          <History :size="18" />
          <span>记录</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/achievements">
          <Award :size="18" />
          <span>成就</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/chronicle">
          <Newspaper :size="18" />
          <span>纪事</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/rankings">
          <Trophy :size="18" />
          <span>排行</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/sect">
          <UsersRound :size="18" />
          <span>宗门</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/long-tasks">
          <Clock3 :size="18" />
          <span>派遣</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/facilities">
          <Home :size="18" />
          <span>设施</span>
        </RouterLink>
        <RouterLink class="nav-item" to="/market">
          <Store :size="18" />
          <span>坊市</span>
        </RouterLink>
      </nav>

      <div class="sidebar-footer">
        <ShieldCheck :size="16" />
        <div class="login-state">
          <strong>{{ props.player?.nickname || '未登录' }}</strong>
          <span>{{ props.player ? formatRealmWithLevel(props.player.realm, props.player.realmLevel) : '请先登录' }}</span>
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
          <button class="icon-button" type="button" title="刷新" @click="refreshPage">
            <RefreshCcw :size="18" />
          </button>
          <button class="icon-button notification-button" type="button" :title="props.readyLongTaskCount > 0 ? `${props.readyLongTaskCount} 个派遣可领取` : '暂无通知'" @click="openNotifications">
            <Bell :size="18" />
            <span v-if="props.readyLongTaskCount > 0" class="notification-badge">{{ props.readyLongTaskCount }}</span>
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
